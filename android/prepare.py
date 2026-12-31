"""Rebuild Android assets using only the local Mistral feed."""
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
def feature(kind,coords,**props):
    return dict(type='Feature',geometry=dict(type=kind,coordinates=coords),properties=props)
def save(name,features):
    (assets/name).write_text(json.dumps(dict(type='FeatureCollection',features=features),separators=(',',':')))
save('lines.json',[feature('LineString',[[x,y] for _,x,y in sorted(paths[k])],
    mode=int(r['route_type']),color='#'+(r['route_color'] or '18588a'),line=r['route_short_name']) for k,r in shapes.items()])
save('stops.json',[feature('Point',[float(s['stop_lon']),float(s['stop_lat'])],sid=s['stop_id']) for s in rows('stops')])
