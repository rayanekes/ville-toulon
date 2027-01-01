"""Directed car and bicycle graphs from scripts/extract_roads.py (OSM, ODbL)."""
import json
import math
import struct
import sys
from collections import defaultdict
from pathlib import Path

root = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(root/'scripts'))
from build_walk import sections

# Typical moving averages, km/h. Slow further for junctions, legal limits and surfaces.
SPEED = dict(motorway=86, trunk=65, primary=38, secondary=32, tertiary=28,
             residential=21, unclassified=23, living_street=12, service=11)
PUBLIC = {'yes', 'permissive', 'designated', 'official', 'public'}
FORWARD = {'yes', 'true', '1'}
REVERSE = {'-1', 'reverse'}


def access(t, bike, direction=''):
    keys = ('bicycle', 'vehicle', 'access') if bike else ('motorcar', 'motor_vehicle', 'vehicle', 'access')
    if any(k+':conditional' in t for k in keys):
        return False
    if t.get('locked') == 'yes' or t.get('indoor') == 'yes' or any(
            k in t for k in ('construction', 'opening_hours', 'hazard', 'ford')):
        return False
    if t.get('barrier', 'no') not in (('no', 'bollard', 'cycle_barrier') if bike else ('no',)):
        return False
    for key in keys:
        value = t.get(key+direction, t.get(key))
        if value is not None:
            return value in PUBLIC
    return True


def directions(t, bike):
    h = t.get('highway', '')
    implicit = h in ('motorway', 'motorway_link') or t.get('junction') in ('roundabout', 'circular')
    rule = t.get('oneway', 'yes' if implicit else 'no')
    if bike:
        if any(t.get(k, '').startswith('opposite') for k in ('cycleway','cycleway:left','cycleway:right')):
            rule = 'no'
        rule = t.get('oneway:bicycle', rule)
    else:
        rule = t.get('oneway:motorcar', t.get('oneway:motor_vehicle', rule))
    if rule not in FORWARD | REVERSE | {'no','false','0'} or 'oneway:conditional' in t:
        return ()
    return tuple(d for d, prohibited, key in [(1, REVERSE, ':forward'), (-1, FORWARD, ':backward')]
                 if rule not in prohibited and access(t, bike, key))


def profile(t, bike):
    h = t.get('highway', '')
    kind = h.removesuffix('_link')
    if t.get('area') == 'yes' or t.get('service') in ('driveway','drive-through','emergency_access'):
        return None
    if not bike:
        if kind not in SPEED:
            return None
        speed = SPEED[kind]
        if h.endswith('_link'):
            speed = min(speed, 33)
        if t.get('junction') == 'roundabout':
            speed = min(speed, 18)
        return speed, 100
    if kind in ('motorway','trunk') or t.get('motorroad') == 'yes':
        return None
    explicit = t.get('bicycle') in PUBLIC
    if kind not in SPEED and h not in ('cycleway','track','path') and not (
            explicit and h in ('pedestrian','footway')):
        return None
    if t.get('sac_scale') or t.get('mtb:scale','0') not in ('0','0+'):
        return None
    improved = h == 'cycleway' or any(t.get(k) in ('lane','track','shared_lane')
                                      for k in ('cycleway','cycleway:left','cycleway:right','cycleway:both'))
    if t.get('maxspeed','').isdigit() and int(t['maxspeed']) >= 70 and not improved:
        return None
    if h in ('path','track','footway','pedestrian') or t.get('surface') in ('gravel','ground','unpaved','dirt','cobblestone'):
        return (12 if explicit else 9), 115
    if improved:
        return 17, 100
    return (12 if h in ('service','living_street') else 15), (170 if kind in ('primary','secondary') else 110)


def largest_component(nodes, adj, reverse):
    # Kosaraju, iterative to avoid recursion depth limits on long streets.
    order, seen = [], set()
    for start in nodes:
        stack = [(start, False)]
        while stack:
            n, done = stack.pop()
            if done:
                order.append(n)
            elif n not in seen:
                seen.add(n)
                stack.append((n, True))
                stack.extend((v, False) for v in adj[n] if v not in seen)
    main = []
    for n in reversed(order):
        if n not in seen:
            continue
        seen.remove(n)
        group = [n]
        for u in group:
            for v in reverse[u]:
                if v in seen:
                    seen.remove(v)
                    group.append(v)
        if len(group) > len(main):
            main = group
    return set(main)


def build(filename, bike):
    blocked, signals, local = set(), set(), set()
    xy = {}
    adj = defaultdict(dict)
    reverse = defaultdict(list)
    with open(filename) as source:
        for line in source:
            ident,t,points = json.loads(line)
            if len(points) == 1:
                if not access(t,bike):
                    blocked.add(ident)
                if t.get('highway') == 'traffic_signals':
                    signals.add(ident)
                continue
            params = profile(t,bike)
            if not params:
                continue
            speed, penalty = params
            for sign in directions(t,bike):
                limit = t.get('maxspeed:forward' if sign == 1 else 'maxspeed:backward',t.get('maxspeed',''))
                kph = min(speed,max(1,int(limit))) if limit.isdigit() else speed
                for run in sections(points,blocked):
                    path = run[::sign]
                    for (a,x,y),(b,u,v) in zip(path,path[1:]):
                        dist = math.hypot((x-u)*81300,(y-v)*111100)
                        if dist == 0:
                            continue
                        xy[a],xy[b] = (x,y),(u,v)
                        if t['highway'] not in ('motorway','trunk') and not t['highway'].endswith('_link'):
                            local.update((a,b))
                        seconds = dist*3.6/kph + ((6 if bike else 10) if b in signals else 0)
                        adj[a][b] = (seconds,penalty)
                        reverse[b].append(a)
    # Only attach endpoints on the main returnable component, never an isolated
    # parking aisle, a motorway or a directed dead end.
    main = largest_component(xy,adj,reverse)
    if len(main) < len(xy)//2:
        raise ValueError(f'Check central component: {len(main)} / {len(xy)}')
    index = {n:i for i,n in enumerate(sorted(main))}
    name = 'bike' if bike else 'car'
    count = sum(v in main for n in index for v in adj[n])
    with open(root/'android/app/src/main/assets'/f'{name}.bin','wb') as out:
        out.write(struct.pack('>ii',len(index),count))
        for n in index:
            x,y = xy[n]
            links = [(index[v],s,p) for v,(s,p) in adj[n].items() if v in main]
            out.write(struct.pack('>iiBB',round(y*1e7),round(x*1e7),int(n in local),len(links)))
            for link in links:
                out.write(struct.pack('>ifB',*link))
    print(name,len(index),count)


if __name__ == '__main__':
    for bike in (False,True):
        build(sys.argv[1],bike)
