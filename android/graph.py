"""Pack the prototype's routable components as indexed adjacency lists."""
import sys,struct
from pathlib import Path
root=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'prototype'))
import walk
nodes={n:i for i,n in enumerate(n for cell in walk.grid.values() for n in cell)}
with open(root/'android/app/src/main/assets/walk.bin','wb') as out:
    def write(fmt,*args):
        out.write(struct.pack('>'+fmt,*args))
    write('ii',len(nodes),sum(len(walk.edges[n]) for n in nodes))
    for n in nodes:
        x,y=walk.xy[n]
        write('iii',round(y*1e7),round(x*1e7),len(walk.edges[n]))
        for v,d,w,_ in walk.edges[n]:
            flags={'Pont':2,'Passage piéton':4}.get(walk.kinds.get(w),0)
            if walk.ways[w]['highway']=='steps': flags|=1
            if n in (1041649055,4405510558) or v in (1041649055,4405510558): flags|=8
            if walk.ways[w].get('tpm:check_sidewalk')=='yes': flags|=16
            write('ifB',nodes[v],d,flags)

# Keep even isolated OSM features on the map. Guidance still requires an
# actual surveyed edge on the computed walk, never a nearby point alone.
import json
from collections import defaultdict
groups=defaultdict(list)
for (node,kind),group in walk.groups.items():
    groups[kind,group].append(walk.xy[node])
features=[]
for (kind,group),points in groups.items():
    center=tuple(sum(axis)/len(points) for axis in zip(*points))
    point=min(points,key=lambda p:walk.distance(p,center))
    features.append(dict(type='Feature',geometry=dict(type='Point',coordinates=point),
        properties=dict(icon='bridge' if kind=='Pont' else 'crossing')))
(root/'android/app/src/main/assets/landmarks.json').write_text(json.dumps(
    dict(type='FeatureCollection',features=features),separators=(',',':')))
