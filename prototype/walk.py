"""Chemins OSM hors ligne. Les extrémités sont des nœuds, sans liaison fictive."""
import gzip
import heapq
import json
import math
from collections import defaultdict
from functools import lru_cache
from pathlib import Path


def distance(a,b):
    return math.hypot((a[0]-b[0])*81300,(a[1]-b[1])*111100)


xy = {}
edges = defaultdict(list)
ways = {}
with gzip.open(Path(__file__).resolve().parents[1]/'data/walk.json.gz','rt') as source:
    for line in source:
        wid,t,points = json.loads(line)
        ways[wid] = t
        for n,x,y in points:
            xy[n] = (x,y)
        for (a,*_), (b,*_) in zip(points,points[1:]):
            length = distance(xy[a],xy[b])
            edges[a].append((b,length,wid,1))
            edges[b].append((a,length,wid,-1))

# Écarter les îlots isolés pour le rattachement des arrêts.
grid = defaultdict(list)
seen = set()
for n in xy:
    if n in seen:
        continue
    group = [n]
    seen.add(n)
    for u in group:
        for v,*_ in edges[u]:
            if v not in seen:
                seen.add(v)
                group.append(v)
    if len(group)>=100:
        for u in group:
            x,y = xy[u]
            grid[int(x*1000),int(y*1000)].append(u)
del seen


@lru_cache(None)
def snap(point):
    i,j = (int(z*1000) for z in point)
    candidates = (n for x in range(i-1,i+2) for y in range(j-1,j+2) for n in grid[x,y])
    n = min(candidates,key=lambda n:distance(point,xy[n]),default=None)
    if n and distance(point,xy[n])<=75:
        return n


def landmark(t):
    if (t.get('bridge') == 'yes' and
            (t['highway'] in ('footway','steps','path','pedestrian')
             or t.get('foot') in ('yes','designated','official','permissive')
             or t.get('sidewalk') in ('left','right','both','yes'))):
        return 'Pont'
    if (t.get('crossing') not in ('no','unmarked') and t.get('crossing:markings') != 'no'
            and (t.get('footway') == 'crossing' or 'crossing' in t or t['highway']=='crossing')):
        return 'Passage piéton'


# Une composante par type, même si OSM découpe la traversée en plusieurs voies.
def index_landmarks():
    kinds = {w:k for w,t in ways.items() if (k:=landmark(t))}
    links = defaultdict(set)
    for u,adj in edges.items():
        for v,_,w,_ in adj:
            if w in kinds:
                links[u,kinds[w]].add(v)
    groups = {}
    for u,k in links:
        if (u,k) in groups:
            continue
        queue = [u]
        groups[u,k] = u
        for n in queue:
            for v in links[n,k]:
                if (v,k) not in groups:
                    groups[v,k] = u
                    queue.append(v)
    return kinds,groups


kinds,groups = index_landmarks()


def arrow(a,b,p):
    # Position du repère par rapport au sens de marche, pas un ordre de tourner.
    x,y = (b[0]-a[0])*81300,(b[1]-a[1])*111100
    dx,dy = (p[0]-b[0])*81300,(p[1]-b[1])*111100
    if not (x or y) or not (dx or dy):
        return ''
    cross = x*dy-y*dx
    if abs(cross) <= .25*math.hypot(x,y)*math.hypot(dx,dy):
        return '↑' if x*dx+y*dy>0 else '↓'
    return '←' if cross>0 else '→'


def nearest(nodes, excluded, types=('Passage piéton','Pont')):
    # Dijkstra en mètres depuis chaque point du tracé. En cas d'égalité,
    # préférer le premier point rencontré en marchant.
    best = {n:(0,i) for i,n in enumerate(nodes)}
    queue = [(d,i,n) for n,(d,i) in best.items()]
    heapq.heapify(queue)
    while queue:
        d,i,u = heapq.heappop(queue)
        if best[u] != (d,i):
            continue
        for k in types:
            group = groups.get((u,k))
            if group is not None and (k,group) not in excluded:
                return i,u,d,k
        for v,length,_,_ in edges[u]:
            candidate = d+length,i
            if candidate[0]<=300 and candidate<best.get(v,(math.inf,0)):
                best[v] = candidate
                heapq.heappush(queue,(*candidate,v))


def landmarks(nodes,ids):
    result = []
    shown = set()
    used = set()
    offsets = [0]
    for u,v,w in zip(nodes,nodes[1:],ids):
        if w in kinds:
            k = kinds[w]
            if not any(r['kind']==k for r in result):
                shown.add((k,groups[u,k]))
                result.append(dict(kind=k,point=xy[u],at=round(offsets[-1]),meters=0,arrow=''))
            used.add((k,groups[u,k]))
        offsets.append(offsets[-1]+distance(xy[u],xy[v]))
    if not ids:
        return result
    for types in [('Passage piéton',), ('Pont',), None]:
        hit = nearest(nodes,used,types) if types else nearest([nodes[-1]],set())
        if not hit:
            continue
        i,u,d,k = hit
        if not types:
            i = len(nodes)-1
        if (k,groups[u,k]) in shown and (types or d<1):
            continue
        shown.add((k,groups[u,k]))
        a,b = (nodes[i-1],nodes[i]) if i else (nodes[0],nodes[1])
        result.append(dict(kind=k,point=xy[u],at=round(offsets[i]),meters=round(d),
                           arrow=arrow(xy[a],xy[b],xy[u]) if d else '',
                           arrival=i==len(nodes)-1))
    return sorted(result,key=lambda r:r["at"])


def route(start,end,limit=5000,avoid=frozenset()):
    if not start or not end:
        return None
    costs = {start:0}
    prev = {}
    queue = [(0,start)]
    while queue:
        cost,u = heapq.heappop(queue)
        if costs[u]!=cost:
            continue
        if u==end:
            break
        for v,d,w,direction in edges[u]:
            if w in avoid:
                continue
            c = cost+d*(2 if ways[w]['highway']=='steps' else 1)
            if c<=limit and c<costs.get(v,math.inf):
                costs[v] = c
                prev[v] = u,d,w,direction
                heapq.heappush(queue,(c,v))
    else:
        return None
    nodes = [end]
    ids = []
    slopes = []
    meters = 0
    while nodes[-1]!=start:
        u,d,w,direction = prev[nodes[-1]]
        incline = ways[w].get('incline')
        if incline in ('up','down'):
            slopes.append('montée' if (incline=='up')==(direction==1) else 'descente')
        elif incline:
            slopes.append('pente OSM '+incline+(' (sens inverse)' if direction<0 else ''))
        nodes.append(u)
        meters += d
        ids.append(w)
    tags = [ways[w] for w in reversed(ids)]
    gates = {1041649055:'portail nord UTLN',4405510558:'tourniquet UTLN'}
    return dict(landmarks=landmarks(nodes[::-1],ids[::-1]),path=[xy[n] for n in reversed(nodes)],meters=round(meters),
                seconds=math.ceil(cost/1.3),ways=ids[::-1],
                streets=list(dict.fromkeys(t['name'] for t in tags if t.get('name'))),
                gates=[gates[n] for n in nodes if n in gates],
                parking=any(t.get('service')=='parking_aisle' for t in tags),
                permissive=any('permissive' in (t.get('access'),t.get('foot')) for t in tags),
                steps=any(t['highway']=='steps' for t in tags),
                slopes=list(dict.fromkeys(reversed(slopes))))


@lru_cache(4096)
def between(a,b,limit=5000):
    result = route(snap(a),snap(b),limit)
    return endpoints(result,a,b)


def endpoints(result,a,b):
    if result:
        result['gaps'] = [round(distance(a,result['path'][0])),round(distance(b,result['path'][-1]))]
    return result


def alternatives(a,b):
    first = between(a,b)
    if not first or not first['ways']:
        return []
    ids = list(dict.fromkeys(first['ways']))
    candidates = [i for i in ids if ways[i].get('service')=='parking_aisle' or i==524778121]
    candidates += [ids[len(ids)*j//4] for j in (2,1,3)]
    for w in dict.fromkeys(candidates):
        alt = route(snap(a),snap(b),min(5000,first['meters']*1.6+100),{w})
        if alt and len(set(alt['path'])-set(first['path']))>=3:
            endpoints(alt,a,b)
            if first['parking'] and not alt['parking'] and alt['meters']<=first['meters']*1.1:
                return [alt,first]
            return [first,alt]
    return [first]
