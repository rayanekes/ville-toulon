"""Serveur local Mistral. Toutes les recherches restent sur cette machine."""
import bisect
import datetime as dt
import functools
import json
import walk as pedestrian
import os
import re
import sys
import time
import urllib.request
import zipfile
from collections import defaultdict
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlsplit, parse_qsl
from zoneinfo import ZoneInfo

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT.parent / 'scripts'))
from build_data import ZIP, FEEDS, fields, parse_vehicles, rows

PARIS = ZoneInfo('Europe/Paris')


def seconds(value):
    h, m, s = map(int, value.split(':'))
    return h*3600 + m*60 + s


with zipfile.ZipFile(ZIP) as z:
    calendar = rows(z, 'calendar.txt')
    exceptions = rows(z, 'calendar_dates.txt')
    info = rows(z, 'feed_info.txt')[0]
    routes = {r['route_id']: dict(line=r['route_short_name'], mode=int(r['route_type']),
              color='#'+r['route_color'], name=r['route_long_name']) for r in rows(z,'routes.txt')}
    stops = {r['stop_id']: dict(name=r['stop_name'], xy=[float(r['stop_lon']),float(r['stop_lat'])],
              lines=[]) for r in rows(z,'stops.txt')}
    trips = {t['trip_id']: t for t in rows(z,'trips.txt')}
    shapes = defaultdict(list)
    for p in rows(z,'shapes.txt'):
        shapes[p['shape_id']].append((int(p['shape_pt_sequence']),[float(p['shape_pt_lon']),float(p['shape_pt_lat'])]))
    paths = {k:[xy for _,xy in sorted(v)] for k,v in shapes.items()}
    del shapes
    times = defaultdict(list)
    for r in rows(z,'stop_times.txt'):
        tid, sid = r['trip_id'], r['stop_id']
        rid = trips[tid]['route_id']
        if rid not in stops[sid]['lines']:
            stops[sid]['lines'].append(rid)
        times[tid].append((int(r['stop_sequence']),sid,seconds(r['arrival_time']),
                           seconds(r['departure_time']),r['pickup_type']!='1',r['drop_off_type']!='1'))
    for seq in times.values():
        seq.sort()

places = {
    'COUDON': ('Le Coudon · allée est',4405500085),
    'INTER': ('Intermarché La Garde · rue Revelli',9370256795),
    'VALSUD': ('Valgora · parking sud',8040020111),
    'UTLN': ('Campus · pied de la passerelle côté université',4405510557),
    'PLAGE': ('Les Sablettes · accès plage',14502630662),
}
for sid,(name,node) in places.items():
    stops[sid] = dict(name=name,xy=pedestrian.xy[node],lines=[],place=True)

info["last_added"] = max(r["date"] for r in exceptions if r["exception_type"]=="1")
network = json.dumps(dict(routes=routes, stops=stops, info=info,
    shapes={t['shape_id']:[t['route_id'],paths[t['shape_id']]] for t in trips.values()}),
    separators=(',',':')).encode()


def services(day):
    date = day.strftime('%Y%m%d')
    weekday = 'monday tuesday wednesday thursday friday saturday sunday'.split()[day.weekday()]
    active = {r['service_id'] for r in calendar if r['start_date']<=date<=r['end_date'] and r[weekday]=='1'}
    for r in exceptions:
        if r['date']==date:
            (active.add if r['exception_type']=='1' else active.discard)(r['service_id'])
    return active


def point(sid):
    return tuple(stops[sid]['xy'])


def walking(a,b):
    return pedestrian.between(point(a),point(b))


@functools.lru_cache(maxsize=1024)
def nearby(sid, radius):
    result = {}
    for other in stops:
        if other in places:
            continue
        if sid == other:
            result[other] = 0
        elif pedestrian.distance(point(sid),point(other)) <= radius+150:
            path = pedestrian.between(point(sid),point(other),radius*2)
            if path and path['meters']<=radius and (path['meters'] or stops[sid]['name']==stops[other]['name']):
                result[other] = path['seconds'] or 60
    return result


def values(data,key):
    return [v for n,_,v in fields(data) if n==key]


def first(data,key,default=b''):
    return next(iter(values(data,key)),default)


def string(data,key):
    return first(data,key).decode(errors='replace')


def parse_alerts(raw):
    result = []
    for entity in values(raw,2):
        for a in values(entity,5):
            targets = []
            for sel in values(a,5):
                trip = first(sel,4)
                tid = string(trip,1)
                rid = string(sel,2) or string(trip,5) or trips.get(tid,{}).get('route_id')
                targets.append([rid,string(sel,5),first(sel,3,None),tid,string(sel,1)])
            result.append(dict(title=string(first(first(a,10),1),1),
                detail=string(first(first(a,11),1),1), effect=first(a,7,0),
                periods=[[first(p,1,0),first(p,2,9999999999)] for p in values(a,1)],
                targets=targets))
    return result


# Index des départs possibles, sans les terminus.
departures = defaultdict(list)
for tid, seq in times.items():
    for rank, sid, _, scheduled, pickup, _ in seq[:-1]:
        if pickup:
            departures[sid].append((tid, rank, scheduled))


def parse_updates(raw, now):
    header = first(raw, 1)
    stamp = first(header, 3, 0)
    if not -60 <= now-stamp <= 300 or first(header, 2, 0):
        raise ValueError('Flux ancien ou incomplet')
    today = dt.datetime.fromtimestamp(stamp, PARIS).strftime('%Y%m%d')
    updates = {}
    for entity in values(raw, 2):
        update = first(entity, 3)
        trip = first(update, 1)
        tid = string(trip, 1)
        if tid not in trips or first(entity, 2, 0):
            continue
        if not -60 <= now-first(update, 4, stamp) <= 300:
            continue
        route = string(trip, 5)
        if route and route != trips[tid]['route_id']:
            continue
        key = (string(trip, 3) or today, tid)
        relation = first(trip, 4, 0)
        if relation in (3, 7):
            updates[key] = None  # Course annulée ou supprimée
        elif relation == 0:
            updates[key] = values(update, 2)
    if not updates:
        raise ValueError('Aucune course exploitable')
    return updates


def prediction(events, tid, sid, rank, scheduled):
    if events is None:
        return 'cancelled'
    for event in events:
        number = first(event, 1, None)
        stop = string(event, 4)
        if stop and stop != sid:
            continue
        if number is None:
            if not stop or sum(row[1] == sid for row in times[tid]) != 1:
                continue
        elif number != rank:
            continue
        status = first(event, 5, 0)
        if status == 1:
            return 'skipped'
        if status != 0:
            return None
        departure = first(event, 3)
        absolute = first(departure, 2, None)
        if absolute is not None:
            return absolute
        delay = first(departure, 1, None)
        if delay is not None:
            # int32 signé encodé en varint protobuf
            return scheduled + (delay + 2**31) % 2**32 - 2**31
    return None


def passages(sid, now):
    try:
        updates = feed('trip_updates', now//30)
    except Exception:
        updates = {}
    today = dt.datetime.fromtimestamp(now, PARIS).date()
    result = []
    for offset in (-1, 0, 1):
        day = today + dt.timedelta(days=offset)
        active = services(day)
        date = day.strftime('%Y%m%d')
        # Origine GTFS : midi local moins douze heures.
        base = int(dt.datetime.combine(day, dt.time(12), PARIS).timestamp()) - 43200
        for tid, rank, seconds_ in departures[sid]:
            trip = trips[tid]
            if trip['service_id'] not in active:
                continue
            scheduled = base + seconds_
            estimate = prediction(updates.get((date, tid), ()), tid, sid, rank, scheduled)
            when = estimate if isinstance(estimate, int) else scheduled
            if now <= when < now + 6*3600:
                result.append(dict(route=trip['route_id'], scheduled=scheduled,
                    direction=trip['trip_headsign'] or stops[times[tid][-1][1]]['name'],
                    estimate=estimate, when=when))
    result.sort(key=lambda row: row['when'])
    return dict(available=bool(updates), rows=result[:10])


@functools.lru_cache(maxsize=8)
def feed(name,interval):
    if os.getenv("MISTRAL_OFFLINE"):
        raise OSError("Hors ligne")
    with urllib.request.urlopen(FEEDS[name],timeout=4 if name=="trip_updates" else 8) as response:
        raw = response.read()
    if name == "trip_updates":
        return parse_updates(raw, time.time())
    header = first(raw,1)
    if not header:
        raise ValueError('Flux invalide')
    stamp = first(header,3,0)
    if stamp and time.time()-stamp>600:
        raise ValueError('Flux trop ancien')
    if name=='alerts':
        return parse_alerts(raw)
    return [v for v in parse_vehicles(raw) if 'lon' in v and time.time()-v.get('timestamp',stamp)<300]


def affected(alert,leg,midnight):
    if alert['periods'] and not any(a<=midnight+leg['end'] and b>midnight+leg['start'] for a,b in alert['periods']):
        return False
    r = leg['route']
    for rid,sid,mode,tid,agency in alert['targets']:
        if rid and rid!=r or sid and sid not in leg['via'] or mode!=None and mode!=routes[r]['mode']:
            continue
        if tid and tid!=leg['trip'] or agency and agency!=('2' if r=='T' else '1'):
            continue
        return True
    return not alert['targets']


def plan(origin,destination,date,hour,alerts):
    day = dt.date.fromisoformat(date)
    midnight = dt.datetime.combine(day,dt.time(),PARIS).timestamp()
    start = seconds(hour+':00')
    access, exit_walk = nearby(origin,600), nearby(destination,600)
    boarding = defaultdict(list)
    ending = defaultdict(list)
    for shift in (-86400,0):
        active = services(day+dt.timedelta(days=shift//86400))
        for tid,t in trips.items():
            if t['service_id'] not in active:
                continue
            seq = times[tid]
            if seq[-1][2]+shift<start:
                continue
            last = [j for j,(_,s,_,_,_,off) in enumerate(seq) if off and s in exit_walk]
            for i,(_,s,_,dep,on,_) in enumerate(seq):
                dep += shift
                if not on or not start<=dep<86400:
                    continue
                if s in access and dep>=start+access[s]:
                    boarding[s].append((tid,i,shift))
                for j in last:
                    if i<j:
                        ending[s].append((dep,tid,i,j,shift))
    for options in ending.values():
        options.sort()

    def leg(tid,i,j,shift):
        seq = times[tid]
        return dict(shape=trips[tid]["shape_id"],route=trips[tid]['route_id'],trip=tid,start=seq[i][3]+shift,end=seq[j][2]+shift,
                    via=[p[1] for p in seq[i:j+1]],direction=stops[seq[-1][1]]['name'])

    best = {}
    def offer(legs,walk):
        last = legs[-1]
        after = exit_walk[last['via'][-1]]
        before = access[legs[0]['via'][0]]
        warnings = [a for a in alerts if any(affected(a,l,midnight) for l in legs)]
        # Les avis sur les horaires et les informations générales ne
        # suffisent pas à écarter un trajet prévu au calendrier.
        severity = max((3 if a['effect']==1 else 1 if a['effect'] in (5,7,10) else 2
                        for a in warnings),default=0)
        key = (tuple(l['route'] for l in legs),severity)
        arrival = last['end']+after
        rank = (arrival,walk+before+after,-legs[0]['start'])
        if key not in best or rank<best[key][0]:
            best[key] = rank,dict(legs=legs,before=before,after=after,walk=walk,
                                  arrival=arrival,warnings=warnings,severity=severity)

    for options in boarding.values():
        for tid,i,shift in options:
            for j in range(i+1,len(times[tid])):
                _,s,arr,_,_,off = times[tid][j]
                if not off or arr<=times[tid][i][3]:
                    continue
                if s in exit_walk:
                    offer([leg(tid,i,j,shift)],0)
                    continue
                for other,walk in nearby(s,160).items():
                    if other not in ending:
                        continue
                    ready = arr+shift+walk+120
                    choices = ending[other]
                    pos = bisect.bisect_left(choices,(ready,))
                    for k in range(pos,len(choices)):
                        dep,t2,u,v,offset = choices[k]
                        if dep>ready+3600:
                            break
                        if times[t2][v][2]+offset>dep and trips[t2]['route_id']!=trips[tid]['route_id']:
                            offer([leg(tid,i,j,shift),leg(t2,u,v,offset)],walk)
    for _,p in best.values():
        legs = p['legs']
        pairs = [(origin,legs[0]['via'][0])]
        if len(legs)==2:
            pairs.append((legs[0]['via'][-1],legs[1]['via'][0]))
        pairs.append((legs[-1]['via'][-1],destination))
        p['walks'] = [walking(a,b) if a!=b else None for a,b in pairs]
    return sorted((p for _,p in best.values()),key=lambda p:(p['severity']>=2,p['severity']==3,p['arrival']+300*(len(p['legs'])-1)))


def suggestions(a, b, date, hour, alerts):
    day = dt.date.fromisoformat(date)
    start = seconds(hour+':00')
    plans = plan(a, b, date, hour, alerts)
    def lines_on(d):
        active = services(d)
        return [t['route_id'] for t in trips.values() if t['service_id'] in active]
    lines = lines_on(day)
    note = ''
    if len(lines)*2 < len(lines_on(day+dt.timedelta(days=7))):
        note = 'Service Mistral très réduit. Prévoyez plus d’attente.'
        if (day.month,day.day)==(1,1):
            note = '1er janvier · service Mistral très réduit.'
            if not {'0191','U'}.intersection(lines):
                note += ' Pas de 191 ni de U au campus.'
    walk = walking(a,b)
    best = next((p for p in plans if not any(w['effect']==1 for w in p['warnings'])), None)
    if walk and walk['meters'] and best:
        elapsed = best['arrival']-start
        gain = elapsed-walk['seconds']
        if gain<120 or (gain<300 and gain*100<15*elapsed):
            walk = None
    return dict(plans=plans, direct=walk if walk and walk['meters'] else None, note=note, start=start)


class Handler(BaseHTTPRequestHandler):
    def log_request(self, *args):
        pass  # Ne pas conserver les recherches.

    def serve_map(self):
        path = ROOT.parent / 'data' / 'var.pmtiles'
        size = path.stat().st_size
        requested = self.headers.get('Range')
        start, end = 0, size - 1
        if requested:
            match = re.fullmatch(r'bytes=(\d{1,18})-(\d{0,18})', requested)
            if match:
                start = int(match[1])
                end = min(end, int(match[2] or end))
            if not match or start > end:
                self.send_response(416)
                self.send_header('Content-Range', f'bytes */{size}')
                self.end_headers()
                return
        with path.open('rb') as archive:
            self.send_response(206 if requested else 200)
            self.send_header('Accept-Ranges', 'bytes')
            if requested:
                self.send_header('Content-Range', f'bytes {start}-{end}/{size}')
            self.send_header('Content-Type', 'application/octet-stream')
            self.send_header('Content-Length', str(end-start+1))
            self.end_headers()
            archive.seek(start)
            remaining = end-start+1
            while remaining:
                chunk = archive.read(min(remaining, 65536))
                if not chunk:
                    break
                self.wfile.write(chunk)
                remaining -= len(chunk)

    def do_GET(self):
        url = urlsplit(self.path)
        q = dict(parse_qsl(url.query))
        mime = 'application/json'
        try:
            if url.path == '/var.pmtiles':
                return self.serve_map()
            if re.fullmatch(r'/fonts/\d+-\d+\.pbf', url.path):
                mime = 'application/x-protobuf'
                data = (ROOT/url.path[1:]).read_bytes()
            elif url.path in ("/pmtiles.js","/basemap.js","/maplibre-gl.js","/maplibre-gl.css","/maplibre-license.txt"):
                mime = {".js":"text/javascript",".css":"text/css",".txt":"text/plain"}[Path(url.path).suffix]
                data = (ROOT/url.path[1:]).read_bytes()
            elif url.path in ('/','/app.js','/style.css'):
                mime = {'/':'text/html','/app.js':'text/javascript','/style.css':'text/css'}[url.path]
                data = (ROOT/(url.path[1:] or 'index.html')).read_bytes()
            elif url.path=='/network':
                data = network
            elif url.path=='/passages':
                if q.get('stop') not in stops:
                    return self.send_error(400)
                data = json.dumps(passages(q['stop'], int(time.time()))).encode()
            elif url.path=='/vehicles':
                data = json.dumps(feed('vehicle_positions',int(time.time()/15))).encode()
            elif url.path=='/walk':
                paths = pedestrian.alternatives(point(q['a']),point(q['b']))
                data = json.dumps(dict(paths=paths)).encode()
            elif url.path in ('/plan','/alerts'):
                try:
                    alerts = feed('alerts',int(time.time()/60))
                except Exception:
                    alerts = None
                result = dict(alerts=alerts)
                if url.path=='/plan':
                    result.update(suggestions(q['a'],q['b'],q['date'],q['time'],alerts or []))
                data = json.dumps(result).encode()
            else:
                return self.send_error(404)
        except Exception as error:
            print(error)
            return self.send_error(503)
        self.send_response(200)
        self.send_header('Content-Type',mime+'; charset=utf-8')
        self.send_header('Content-Length',str(len(data)))
        self.end_headers()
        self.wfile.write(data)


if __name__=='__main__':
    ThreadingHTTPServer(('127.0.0.1',8765),Handler).serve_forever()
