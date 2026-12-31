"""Extraction préparatoire uniquement, pyosmium 4.4."""
import osmium as osm
import json

def inside(p):
    return p.valid() and 5.75 < p.lon < 6.25 and 43.03 < p.lat < 43.21

with open('.build/ways','w') as out:
    source = osm.FileProcessor('data/paca.pbf', osm.osm.NODE | osm.osm.WAY).with_locations()
    for obj in source.with_filter(osm.filter.KeyFilter('highway','name','access','foot','barrier','locked','entrance','opening_hours','hazard','ford')):
        if obj.is_node():
            if not inside(obj.location):
                continue
            points = [[obj.id,obj.lon,obj.lat]]
        else:
            if not obj.nodes or not inside(obj.nodes[0].location):
                continue
            points = [[n.ref,n.lon,n.lat] for n in obj.nodes]
        print(json.dumps([obj.id,dict(obj.tags),points],ensure_ascii=False),file=out)
