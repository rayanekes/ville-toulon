"""Extract named points and street vertices from the local Protomaps PMTiles v3 archive."""
import gzip, math, struct, sys
from pathlib import Path
from collections import Counter
root = Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'scripts'))
from build_data import fields, varint

data = (root/'data/var.pmtiles').read_bytes()
assert data[:8]==b'PMTiles\x03' and data[97:99]==b'\x02\x02'
directory,size,_,_,leaves,_,tiles = struct.unpack_from('<7Q',data,8)

def ints(buf):
    i=0
    while i<len(buf):
        n,i=varint(buf,i)
        yield n

def entries(offset,length):
    stream=ints(gzip.decompress(data[offset:offset+length]))
    count=next(stream)
    ids,runs,sizes,positions=([next(stream) for i in range(count)] for j in range(4))
    tid=end=0
    for delta,run,n,p in zip(ids,runs,sizes,positions):
        tid+=delta
        pos=p-1 if p else end
        end=pos+n
        if not run:
            yield from entries(leaves+pos,n)
        elif tid+run>(4**15-1)//3:
            for i in range(max(tid,(4**15-1)//3),tid+run):
                yield i-(4**15-1)//3,tiles+pos,n

def hilbert(d):
    x=y=0
    for i in range(15):
        a=(d>>1)&1
        b=(d^a)&1
        s=1<<i
        if not b:
            if a: x,y=s-1-x,s-1-y
            x,y=y,x
        x+=s*a
        y+=s*b
        d>>=2
    return x,y

def vertex(buf):
    stream=ints(buf)
    x=y=0
    points=[]
    for cmd in stream:
        if cmd&7==7: continue
        for i in range(cmd>>3):
            a,b=next(stream),next(stream)
            x+=(a>>1)^-(a&1)
            y+=(b>>1)^-(b&1)
            points.append((x,y))
    return points[len(points)//2]

rows={}
for d,o,n in entries(directory,size):
    tx,ty=hilbert(d)
    for num,_,layer in fields(gzip.decompress(data[o:o+n])):
        if num!=3: continue
        parts=list(fields(layer))
        name=next(v for k,_,v in parts if k==1).decode()
        if name not in ('pois','places','roads','earth','water'): continue
        extent=next((v for k,_,v in parts if k==5),4096)
        keys=[v for k,_,v in parts if k==3]
        if b'name' not in keys: continue
        values=[next((s.decode() for t,_,s in fields(v) if t==1),'') for k,_,v in parts if k==4]
        for k,_,feat in parts:
            if k!=2: continue
            f={i:v for i,_,v in fields(feat)}
            tags=ints(f.get(2,b''))
            props={keys[i]:values[j] for i,j in zip(tags,tags)}
            title=' '.join(props.get(b'name','').split())
            if not title or f[3]==3: continue
            x,y=vertex(f[4])
            if not (0<=x<extent and 0<=y<extent): continue
            lon=(tx+x/extent)*360/32768-180
            lat=math.degrees(math.atan(math.sinh(math.pi*(1-2*(ty+y/extent)/32768))))
            kind=props.get(b'kind','')
            rows.setdefault((title,name,round(lat,2 if name=='roads' else 4),round(lon,2 if name=='roads' else 4)),(title,name,kind,props.get(b'kind_detail',''),lat,lon))
types={}
for label,kinds in {
    'Magasin':'furniture convenience clothes electronics shoes sports gift hardware doityourself retail mall optician books department_store',
    'Supermarché':'supermarket','Station-service':'fuel','Campus':'university','École':'school college',
    'Plage':'beach','Musée':'museum','Gare':'station train_station','Restaurant':'restaurant fast_food',
    'Parc':'park','Hôtel':'hotel','Boulangerie':'bakery','Pharmacie':'pharmacy','Chemin':'path',
    'Parking':'parking','Quartier':'neighbourhood','Mairie':'townhall','Café':'cafe','Sommet':'peak',
    'Hôpital':'hospital','Bibliothèque':'library','Cinéma':'cinema','Port':'ferry_terminal marina'
}.items():
    for k in kinds.split(): types[k]=label
import unicodedata,re
with open(root/'android/app/src/main/assets/places.tsv','w') as out:
    for title,layer,kind,detail,lat,lon in rows.values():
        if kind in ('bus_stop','platform','rail','ferry'): continue
        label=types.get(kind,{'roads':'Rue','places':'Localité','water':'Eau'}.get(layer,'Lieu'))
        key=re.sub('[^a-z0-9]','',unicodedata.normalize('NFD',title.lower()).replace('saint','st'))
        if key: print(title,label,round(lat,6),round(lon,6),key,sep='\t',file=out)
