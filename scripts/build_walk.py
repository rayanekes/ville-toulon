"""Construit le graphe piéton local à partir de la sortie d'extract_walk."""
import gzip
import json
import heapq
import math
from collections import defaultdict


def forbidden(t):
    return (t.get('access','yes') not in ('yes','public','permissive','designated')
            or t.get('foot','yes') not in ('yes','designated','permissive','official')
            or t.get('barrier','no') not in ('no','bollard','kerb','cycle_barrier','block')
            or t.get('locked') == 'yes' or t.get('crossing') == 'no'
            or any(k in t for k in ('construction','hazard','ford','access:conditional',
                                    'foot:conditional','opening_hours','sac_scale'))
            or t.get('indoor') == 'yes' or t.get('oneway:foot','no') != 'no')


def allowed(t):
    h = t.get('highway')
    if t.get('motorroad') == 'yes' or t.get('junction') in ('roundabout','circular') or t.get('maxspeed') in ('70','80','90','110'):
        return False
    if forbidden(t) or t.get('area') == 'yes' or t.get('service') in ('driveway','drive-through','emergency_access'):
        return False
    if h == 'tertiary' and t.get('name') in ('Quai Jean Jaurès','Place des Résistants'):
        return True
    if h in ('cycleway','tertiary','secondary','primary'):
        return (t.get('foot') in ('yes','designated') or t.get('sidewalk') in ('left','right','both','yes')
                or any(t.get('sidewalk:'+side)=='yes' for side in ('left','right','both'))
                or (h=='tertiary' and t.get('tpm:check_sidewalk')=='yes'))
    return h in ('path','footway','steps','pedestrian','living_street','residential','service','unclassified')


def av83(x,y):
    return 6.00465 <= x <= 6.00806 and 43.13576 <= y <= 43.13902


def street_candidate(t):
    # Axes de rues urbaines, jamais de bretelle, giratoire ou voie rapide.
    return (t.get('highway')=='tertiary' and t.get('name')
            and not t['name'].lower().startswith(('giratoire','rond-point'))
            and not any(k in t for k in ('bridge','tunnel','junction','foot','motorroad'))
            and not any(k.startswith('sidewalk') for k in t)
            and t.get('lanes','2') in ('1','2')
            and t.get('maxspeed','50') in ('20','30','40','50','FR:urban')
            and allowed(dict(t, **{'tpm:check_sidewalk':'yes'})))


def sections(points,blocked):
    run = []
    for n,x,y in points:
        if n in blocked or not (5.75<x<6.25 and 43.03<y<43.21) or av83(x,y):
            if len(run)>1:
                yield run
            run = []
            continue
        if run:
            _,u,v = run[-1]
            # Même sans sommet dans AV83, un segment peut le traverser.
            if (min(x,u)<=6.00806 and max(x,u)>=6.00465 and
                    min(y,v)<=43.13902 and max(y,v)>=43.13576):
                if len(run)>1:
                    yield run
                run = []
        run.append((n,x,y))
    if len(run)>1:
        yield run


def nearby_nodes(graph,start,limit):
    """Jonctions déjà accessibles à pied sans utiliser les axes incertains."""
    queue = [(0,start)]
    seen = set()
    while queue:
        cost,n = heapq.heappop(queue)
        if n in seen:
            continue
        seen.add(n)
        for v,d in graph.get(n,()):
            if v not in seen and cost+d<=limit:
                heapq.heappush(queue,(cost+d,v))
    return seen


def street_links(streets,anchors,crossings,graph):
    """Retenir uniquement des chaînes OSM courtes entre deux jonctions existantes.

    Un passage marqué doit figurer sur la chaîne, ou sur le même tronçon
    continu si elle reste dans une seule rue. Aucun lien par proximité.
    """
    adj = defaultdict(list)
    marked = set()
    for i,(_,_,points) in enumerate(streets):
        if any(n in crossings for n,x,y in points):
            marked.add(i)
        for j,((a,x,y),(b,u,v)) in enumerate(zip(points,points[1:])):
            d = math.hypot((x-u)*81300,(y-v)*111100)
            adj[a].append((b,d,i,j))
            adj[b].append((a,d,i,j))
    keep = set()
    for start in anchors.intersection(adj):
        # Conserver les chemins existants, même si suivre l'axe est plus court.
        connected = nearby_nodes(graph,start,240)
        queue = [(0,start,(),start in crossings)]
        seen = set()
        while queue:
            cost,n,path,crossed = heapq.heappop(queue)
            if n in seen:
                continue
            seen.add(n)
            if path and n in anchors:
                section = path[0][0]
                if n not in connected and (crossed or (section in marked and all(i==section for i,j in path))):
                    keep.update(path)
                continue
            for v,d,i,j in adj[n]:
                if v not in seen and cost+d<=120:
                    heapq.heappush(queue,(cost+d,v,path+((i,j),),crossed or v in crossings))
    for i,j in sorted(keep):
        wid,t,points = streets[i]
        yield wid,{**t,'tpm:check_sidewalk':'yes'},points[j:j+2]


def build():
    blocked, crossings, roundabouts, anchors = set(),set(),set(),set()
    streets = []
    graph = defaultdict(list)
    with gzip.open('data/walk.json.gz','wt',compresslevel=5) as out, open('.build/ways') as source:
        def save(row):
            print(json.dumps(row,ensure_ascii=False,separators=(',',':')),file=out)

        for line in source:
            ident,t,points = json.loads(line)
            t.pop('tpm:check_sidewalk',None)  # annotation interne, jamais importée
            if len(points)==1:
                if (ident,t.get('barrier')) in ((1041649055,'gate'),(4405510558,'full-height_turnstile')):
                    del t['barrier']
                if forbidden(t):
                    blocked.add(ident)
                elif t.get('highway')=='mini_roundabout':
                    roundabouts.add(ident)
                elif (t.get('crossing') in ('marked','traffic_signals','zebra')
                      or t.get('crossing:markings') in ('yes','zebra')):
                    crossings.add(ident)
                continue
            if 'Avenue 83' in t.get('name',''):
                continue
            if allowed(t):
                for run in sections(points,blocked):
                    save((ident,t,run))
                    for (a,x,y),(b,u,v) in zip(run,run[1:]):
                        d = math.hypot((x-u)*81300,(y-v)*111100)
                        graph[a].append((b,d))
                        graph[b].append((a,d))
                    if t['highway'] in ('residential','unclassified','footway','path','pedestrian','living_street'):
                        anchors.update(n for n,x,y in run)
            elif street_candidate(t):
                for run in sections(points,blocked):
                    if not any(n in roundabouts for n,x,y in run):
                        streets.append((ident,t,run))
        for row in street_links(streets,anchors,crossings,graph):
            save(row)


if __name__ == '__main__':
    build()
