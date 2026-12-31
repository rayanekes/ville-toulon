"""Construit le graphe piéton local à partir de la sortie d'extract_walk."""
import gzip
import json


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
        return t.get('foot') in ('yes','designated') or t.get('sidewalk') in ('left','right','both','yes')
    return h in ('path','footway','steps','pedestrian','living_street','residential','service','unclassified')


def av83(x,y):
    return 6.00465 <= x <= 6.00806 and 43.13576 <= y <= 43.13902


def build():
    blocked = set()
    with gzip.open('data/walk.json.gz','wt',compresslevel=5) as out, open('.build/ways') as source:
        for line in source:
            ident,t,points = json.loads(line)
            if len(points)==1:
                # Deux entrées campus signalées en clair au voyageur.
                if (ident,t.get('barrier')) in ((1041649055,'gate'),(4405510558,'full-height_turnstile')):
                    del t['barrier']
                if forbidden(t):
                    blocked.add(ident)
                continue
            if not allowed(t) or 'Avenue 83' in t.get('name',''):
                continue
            run = []
            for n,x,y in points+[(-1,0,0)]:
                # Même un segment sans sommet dans le centre peut le traverser.
                if run:
                    _,u,v = run[-1]
                    if (min(x,u)<=6.00806 and max(x,u)>=6.00465 and
                            min(y,v)<=43.13902 and max(y,v)>=43.13576):
                        if len(run)>1:
                            print(json.dumps([ident,t,run],ensure_ascii=False,separators=(',',':')),file=out)
                        run = []
                if n not in blocked and 5.75<x<6.25 and 43.03<y<43.21 and not av83(x,y):
                    run.append((n,x,y))
                else:
                    if len(run)>1:
                        print(json.dumps([ident,t,run],ensure_ascii=False,separators=(',',':')),file=out)
                    run = []


if __name__ == '__main__':
    build()
