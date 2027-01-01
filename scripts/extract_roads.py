"""Extract road geometry and access restrictions from the same local PACA PBF as walk."""
import json
import sys
import osmium as osm

keys = ('highway', 'barrier', 'access', 'foot', 'motor_vehicle', 'motorcar', 'vehicle',
        'bicycle', 'locked', 'construction', 'opening_hours', 'hazard', 'ford',
        'access:conditional', 'vehicle:conditional', 'motor_vehicle:conditional',
        'motorcar:conditional', 'bicycle:conditional', 'foot:conditional')


def inside(p):
    return p.valid() and 5.75 < p.lon < 6.25 and 43.03 < p.lat < 43.21


source = osm.FileProcessor(sys.argv[1], osm.osm.NODE | osm.osm.WAY).with_locations()
for obj in source.with_filter(osm.filter.KeyFilter(*keys)):
    if obj.is_node():
        if not inside(obj.location):
            continue
        points = [[obj.id, obj.lon, obj.lat]]
    else:
        if 'highway' not in obj.tags or not obj.nodes or not inside(obj.nodes[0].location):
            continue
        points = [[n.ref, n.lon, n.lat] for n in obj.nodes if n.location.valid()]
        if len(points) != len(obj.nodes) or len(points) < 2:
            continue
    print(json.dumps([obj.id, dict(obj.tags), points], ensure_ascii=False))
