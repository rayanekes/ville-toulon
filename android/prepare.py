"""Rebuild Android assets using Mistral and the regional station index."""
import csv, io, json, zipfile, shutil
from pathlib import Path
from collections import defaultdict

assets = Path('app/src/main/assets')
shutil.copy('../data/mistral-gtfs.zip', assets)
z = zipfile.ZipFile(assets/'mistral-gtfs.zip')
def rows(name):
    return csv.DictReader(io.TextIOWrapper(z.open(name+'.txt'), encoding='utf-8-sig'))

routes = {r['route_id']:r for r in rows('routes')}
shapes = {t['shape_id']:routes[t['route_id']] for t in rows('trips')}
paths = defaultdict(list)
for p in rows('shapes'):
    paths[p['shape_id']].append((int(p['shape_pt_sequence']),float(p['shape_pt_lon']),float(p['shape_pt_lat'])))
def feature(geometry,coords,**props):
    return dict(type='Feature',geometry=dict(type=geometry,coordinates=coords),properties=props)
def save(name,features):
    (assets/name).write_text(json.dumps(dict(type='FeatureCollection',features=features),separators=(',',':')))
save('lines.json',[feature('LineString',[[x,y] for _,x,y in sorted(paths[k])],
    mode=int(r['route_type']),color='#'+(r['route_color'] or '18588a'),line=r['route_short_name']) for k,r in shapes.items()])
stations=json.loads((assets/'stations.json').read_text())
save('stops.json',[feature('Point',[float(s['stop_lon']),float(s['stop_lat'])],sid=s['stop_id']) for s in rows('stops')]+
    [feature('Point',[s['lon'],s['lat']],sid=s['sid']) for s in stations])

# Rank interchanges by distinct routes, independently of timetable frequency.
trip_routes = {t['trip_id']:t['route_id'] for t in rows('trips')}
served = defaultdict(set)
for call in rows('stop_times'):
    served[call['stop_id']].add(trip_routes[call['trip_id']])
labels = [feature('Point',[s['lon'],s['lat']],sid=s['sid'],name='Gare TER · '+s['name'],
                  icon='train',rank=11) for s in stations]
boats = []
seen = set()
for s in sorted(rows('stops'),key=lambda s:-len(served[s['stop_id']])):
    sid = s['stop_id']
    boat = any(routes[r]['route_type']=='4' for r in served[sid])
    if boat: boats.append(sid)
    name = s['stop_name']
    if (name,boat) in seen: continue
    seen.add((name,boat))
    count = len(served[sid])
    labels.append(feature('Point',[float(s['stop_lon']),float(s['stop_lat'])],
        name=name,sid=sid,icon='boat' if boat else 'bus',rank=11 if boat else 13 if count>=5 else 15 if count>=3 else 17))
(assets/'boats.txt').write_text('\n'.join(boats))
icons = dict(Supermarché='market',Magasin='shop',Campus='campus',Restaurant='food',
             Café='coffee',Boulangerie='bread',Parking='parking',Hôtel='hotel')
for line in (assets/'places.tsv').read_text().splitlines():
    name,kind,lat,lon,key = line.split('\t')
    if kind=='Gare' and any(abs(s['lat']-float(lat))<.001 and abs(s['lon']-float(lon))<.001 for s in stations):
        continue
    if kind in ('Rue','Chemin','Localité','Eau','Quartier'): continue
    if kind in ('Campus','Gare','Hôpital') or key in ('ikea','grandvar','grandvarest','centrecommercialgrandvar'):
        rank = 12
    elif kind in ('Supermarché','Port','Musée','Mairie','Plage'): rank = 14
    elif kind in ('Hôtel','Parking','Magasin','Pharmacie','Parc'): rank = 15
    elif kind=='Lieu': rank = 17
    else: rank = 16
    icon=icons.get(kind, 'health' if kind in ('Hôpital','Pharmacie') else
        'nature' if kind in ('Sommet','Parc','Plage') else 'place')
    labels.append(feature('Point',[float(lon),float(lat)],name=name,kind=kind,icon=icon,rank=rank))
save('labels.json',labels)
