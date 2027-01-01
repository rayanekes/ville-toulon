"""Pack the prototype's routable components as indexed adjacency lists."""
import sys,struct,json
from collections import defaultdict
from pathlib import Path
root=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'prototype'))
import walk
sys.path.insert(0,str(root/'scripts'))
from build_walk import forbidden, sections, allowed


def urban_links(filename):
    """Second pass for disconnected walks. No geometric joins or new snap targets."""
    blocked=set()
    with open(filename) as source:
        for line in source:
            ident,t,points=json.loads(line)
            if len(points)==1:
                if forbidden(t): blocked.add(ident)
                continue
            if (t.get('highway') not in ('primary','secondary','tertiary')
                    or allowed(t) or forbidden(t) or t.get('motorroad')=='yes'
                    or t.get('area')=='yes' or t.get('tunnel')=='yes'
                    or t.get('lanes','2') not in ('1','2')
                    or t.get('maxspeed','50') not in ('10','20','30','40','50','FR:urban','walk')
                    or any(t.get(k) in ('no','none','separate') for k in ('sidewalk','sidewalk:both'))
                    or 'Avenue 83' in t.get('name','')):
                continue
            # Canniers / Lagoubran: retain only the 5 m corner between the two
            # adjoining arms with marked crossings 8232704825 and 8232704826.
            # This is an uncertain junction, never draw a route on the ring.
            corner=ident==26763437 and [p[0] for p in points[:3]]==[293547216,2790472304,293547215]
            if not corner and (not t.get('name') or t.get('junction')): continue
            flags=16|32|(0 if t['highway']=='tertiary' else 64)|(128 if corner else 0)
            for run in sections(points[:3] if corner else points,blocked):
                for (a,x,y),(b,u,v) in zip(run,run[1:]):
                    walk.xy[a]=(x,y)
                    walk.xy[b]=(u,v)
                    d=walk.distance((x,y),(u,v))
                    yield a,b,d,flags

# La Pauline: the station forecourt and both Mistral platforms share
# a small OSM component. Index it without joining it to any other road.
forecourt={12529608936}
pending=list(forecourt)
for u in pending:
    for v,*_ in walk.edges[u]:
        if v not in forecourt:
            forecourt.add(v)
            pending.append(v)
if len(forecourt)<100 and {1157248164,2417585536} <= forecourt:
    for u in sorted(forecourt):
        x,y=walk.xy[u]
        walk.grid[int(x*1000),int(y*1000)].append(u)

nodes={n:i for i,n in enumerate(n for cell in walk.grid.values() for n in cell)}
snap_count=len(nodes)
links=defaultdict(list)
for a,b,d,bits in urban_links(sys.argv[1]):
    links[a].append((b,d,bits))
    links[b].append((a,d,bits))
for n in walk.xy: nodes.setdefault(n,len(nodes))
with open(root/'android/app/src/main/assets/walk.bin','wb') as out:
    def write(fmt,*args):
        out.write(struct.pack('>'+fmt,*args))
    write('iii',len(nodes),sum(len(walk.edges[n])+len(links[n]) for n in nodes),snap_count)
    for n in nodes:
        x,y=walk.xy[n]
        write('iii',round(y*1e7),round(x*1e7),len(walk.edges[n])+len(links[n]))
        for v,d,flags in links[n]:
            write('ifB',nodes[v],d,flags)
        for v,d,w,_ in walk.edges[n]:
            flags={'Pont':2,'Passage piéton':4}.get(walk.kinds.get(w),0)
            if walk.ways[w]['highway']=='steps': flags|=1
            if n in (1041649055,4405510558) or v in (1041649055,4405510558): flags|=8
            if walk.ways[w].get('tpm:check_sidewalk')=='yes': flags|=16
            write('ifB',nodes[v],d,flags)

# Keep even isolated OSM features on the map. Guidance still requires an
# actual surveyed edge on the computed walk, never a nearby point alone.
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
