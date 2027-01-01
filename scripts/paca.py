"""Small offline network packs from PAN GTFS. Run from the repository root."""
import csv
import gzip
import io
import json
import sys
import zipfile
from collections import defaultdict
from pathlib import Path
from subprocess import check_output

SOURCES = {
    'sncf': ('9ae758ec-cd7a-40cd-a890-bb3963224942', None),
    'prox': ('9c8116cb-2f1a-4045-b149-c5bf6cae6bef', 'd4fa9ce6-5566-4529-a82e-74236a9c102e'),
    'express': ('1164d75b-4a9f-4c5a-b765-31d861b34fda', 'b8052ca8-271a-4145-a949-2e038a764a64'),
}
BASE = 'https://www.data.gouv.fr/api/1/datasets/r/'
CACHE = Path('.build/t19')
ASSETS = Path('android/app/src/main/assets')


def local(lat, lon):
    return 43.03 <= float(lat) <= 43.21 and 5.75 <= float(lon) <= 6.25


def seconds(t):
    h, m, s = map(int, t.split(':'))
    return 3600*h + 60*m + s


def pack(name, z, out):
    train = name == 'sncf'

    def rows(table):
        with io.TextIOWrapper(z.open(table+'.txt'), encoding='utf-8-sig', newline='') as f:
            yield from csv.DictReader(f)

    stops = {s['stop_id']: s for s in rows('stops')}
    inside = {k for k, s in stops.items() if s['stop_lat'] and s['stop_lon']
              and local(s['stop_lat'], s['stop_lon'])
              and (not train or k.startswith('StopPoint:OCETrain TER-'))}
    routes = {r['route_id']: r for r in rows('routes') if r['route_type'] == ('2' if train else '3')}
    trips = {t['trip_id']: t for t in rows('trips') if t['route_id'] in routes}
    calls = defaultdict(list)
    terminal = {}
    for c in rows('stop_times'):
        k, sid, seq = c['trip_id'], c['stop_id'], int(c['stop_sequence'])
        if k not in trips:
            continue
        if seq > terminal.get(k, (-1,))[0]:
            terminal[k] = (seq, stops[sid]['stop_name'])
        if sid in inside:
            calls[k].append((seq, sid, seconds(c['arrival_time']), seconds(c['departure_time']),
                             int(c['pickup_type'] in ('', '0')), int(c['drop_off_type'] in ('', '0'))))
    # Two local stops may both be drop-off only (e.g. Express 59).
    # Retain only trips which permit at least one local journey.
    def usable(seq):
        boarded = False
        for _, _, _, _, board, alight in seq:
            if boarded and alight:
                return True
            boarded |= board
        return False

    candidates = {k: sorted(v) for k, v in calls.items() if len(v) >= 2}
    calls = {k: v for k, v in candidates.items() if usable(v)}
    print(name, 'excluded without local pickup/drop-off pair', len(candidates)-len(calls))
    places = sorted({c[1] for v in calls.values() for c in v})
    lines = sorted({trips[k]['route_id'] for k in calls})
    services = {trips[k]['service_id'] for k in calls}
    body = io.StringIO()

    def emit(*values):
        fields = list(map(str, values))
        assert not any(set('\r\n\t') & set(s) for s in fields)
        body.write('\t'.join(fields)+'\n')

    emit('PACA1', name)
    for k in places:
        s = stops[k]
        emit('S', k, s['stop_name'], s['stop_lat'], s['stop_lon'])
    for k in lines:
        r = routes[k]
        emit('R', k, ('TER ' if train else 'ZOU ')+r['route_short_name'], r['route_color'] or '246592')
    for table, tag in [('calendar', 'W'), ('calendar_dates', 'D')]:
        if table+'.txt' in z.namelist():
            for r in rows(table):
                if r['service_id'] in services:
                    cols = ('monday tuesday wednesday thursday friday saturday sunday start_date end_date'
                            if tag == 'W' else 'date exception_type')
                    emit(tag, r['service_id'], *(r[x] for x in cols.split()))
    for k, v in calls.items():
        t = trips[k]
        emit('T', k, t['route_id'], t['service_id'], terminal[k][1])
        for c in v:
            emit('C', *c)
    compressed = gzip.compress(body.getvalue().encode(), mtime=0)
    out.write_bytes(compressed)
    print(name, 'stops', len(places), 'lines', len(lines), 'trips', len(calls),
          'calls', sum(map(len, calls.values())), 'bytes', len(compressed),
          'routes', [routes[k]['route_short_name'] for k in lines])
    if train:
        geo = [dict(sid='sncf:'+k, name=stops[k]['stop_name'], lat=float(stops[k]['stop_lat']),
                    lon=float(stops[k]['stop_lon'])) for k in places]
        (out.parent/'stations.json').write_text(json.dumps(geo, ensure_ascii=False))
    return set(calls)


def profile():
    from build_data import parse_vehicles, fields
    import time
    for name, (_, resource) in SOURCES.items():
        if not resource:
            continue
        with zipfile.ZipFile(CACHE/(name+'.zip')) as z:
            local_trips = pack(name, z, CACHE/(name+'.paca'))
            with io.TextIOWrapper(z.open('trips.txt'), encoding='utf-8-sig') as f:
                trips = {t['trip_id'] for t in csv.DictReader(f)}
        for i in range(4):
            start = time.monotonic()
            raw = check_output(["curl", "-fsSL", "--max-time", "15", BASE+resource])
            now = int(time.time())
            header = next(v for k, _, v in fields(raw) if k == 1)
            stamp = next(v for k, _, v in fields(header) if k == 3)
            vehicles = parse_vehicles(raw)
            valid = [v for v in vehicles if -5 <= now-v.get('timestamp', 0) <= 60]
            zone = [v for v in valid if local(v['lat'], v['lon'])]
            print(name, now, 'stamp', stamp, 'bytes', len(raw), 'vehicles', len(vehicles),
                  'fresh', len(valid), 'matched', sum(v.get('trip_id') in trips for v in valid),
                  'local', len(zone), 'usable', sum(v.get('trip_id') in local_trips for v in zone), flush=True)
            if i < 3:
                time.sleep(max(0, 4-(time.monotonic()-start)))


if __name__ == '__main__':
    CACHE.mkdir(parents=True, exist_ok=True)
    if '--positions' in sys.argv:
        profile()
    else:
        for name, (resource, _) in SOURCES.items():
            src = CACHE/(name+'.zip')
            if not src.exists():
                data = check_output(["curl", "-fsSL", "--max-time", "90", BASE+resource])
                src.write_bytes(data)
            print(name, 'source bytes', src.stat().st_size)
            with zipfile.ZipFile(src) as z:
                pack(name, z, ASSETS/(name+'.paca'))
