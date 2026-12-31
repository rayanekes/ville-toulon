#!/usr/bin/env python3
"""Convertit le GTFS Mistral officiel en JSON léger pour le prototype.
Idée et projet de Rayane KESSOULI. Données ouvertes transport.data.gouv.fr.
"""
import zipfile, csv, io, json, os, collections, struct, urllib.request, datetime

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ZIP = os.path.join(BASE, "data/mistral-gtfs.zip")
OUT = os.path.join(BASE, "prototype/data.json")

FEEDS = {
    "gtfs": "https://www.data.gouv.fr/api/1/datasets/r/b0789d9e-5077-4124-b6b2-773353ada8cf",
    "vehicle_positions": "https://www.data.gouv.fr/api/1/datasets/r/9fe8291c-2fb2-4f89-b578-282ba05dd999",
    "alerts": "https://www.data.gouv.fr/api/1/datasets/r/f30614b3-a35b-4c9f-98c9-7450585d3941",
    "trip_updates": "https://www.data.gouv.fr/api/1/datasets/r/10f2e5d4-6a1b-45e2-897a-5b9044ebb6b3",
    "dataset_page": "https://transport.data.gouv.fr/datasets/reseau-de-transport-urbain-de-la-metropole-toulon-provence-mediterranee/",
}

def rows(z, name):
    with z.open(name) as f:
        return list(csv.DictReader(io.TextIOWrapper(f, encoding="utf-8-sig")))

# --- mini parseur protobuf (GTFS-RT VehiclePosition) ---
def varint(b, i):
    shift = result = 0
    while True:
        x = b[i]; i += 1
        result |= (x & 0x7F) << shift
        if not (x & 0x80):
            return result, i
        shift += 7

def fields(b):
    i = 0
    while i < len(b):
        try:
            key, i = varint(b, i)
        except IndexError:
            break
        num, wire = key >> 3, key & 7
        if wire == 0:
            v, i = varint(b, i); yield num, wire, v
        elif wire == 2:
            ln, i = varint(b, i); yield num, wire, b[i:i+ln]; i += ln
        elif wire == 5:
            yield num, wire, b[i:i+4]; i += 4
        elif wire == 1:
            yield num, wire, b[i:i+8]; i += 8
        else:
            break

def parse_vehicles(raw):
    vehicles = []
    for num, wire, ent in fields(raw):
        if num != 2:
            continue
        veh = {}
        for n2, w2, v2 in fields(ent):
            if n2 == 4:  # vehicle
                for n3, w3, v3 in fields(v2):
                    if n3 == 1:  # trip descriptor
                        for n4, w4, v4 in fields(v3):
                            if n4 == 1: veh["trip_id"] = v4.decode(errors="replace")
                            if n4 == 5: veh["route_id"] = v4.decode(errors="replace")
                    elif n3 == 2:  # position
                        for n4, w4, v4 in fields(v3):
                            if w4 == 5:
                                val = struct.unpack("<f", v4)[0]
                                if n4 == 1: veh["lat"] = round(val, 6)
                                if n4 == 2: veh["lon"] = round(val, 6)
                                if n4 == 3: veh["bearing"] = round(val, 1)
                                if n4 == 5: veh["speed"] = round(val, 2)
                    elif n3 == 5:
                        veh["timestamp"] = v3
                    elif n3 == 7:
                        veh["stop_id"] = v3.decode(errors="replace")
        if "lat" in veh:
            vehicles.append(veh)
    return vehicles

def main():
    z = zipfile.ZipFile(ZIP)
    routes = rows(z, "routes.txt")
    stops = rows(z, "stops.txt")
    trips = rows(z, "trips.txt")
    stop_times = rows(z, "stop_times.txt")
    shapes = rows(z, "shapes.txt")

    route_by_id = {r["route_id"]: r for r in routes}
    # formes simplifiées : 1 point sur 3, par shape
    shape_pts = collections.defaultdict(list)
    for s in shapes:
        shape_pts[s["shape_id"]].append(
            (int(s["shape_pt_sequence"]), float(s["shape_pt_lat"]), float(s["shape_pt_lon"])))
    # une forme représentative par ligne+direction
    rep_shape = {}
    for t in trips:
        key = (t["route_id"], t["direction_id"])
        if key not in rep_shape and t.get("shape_id"):
            rep_shape[key] = t["shape_id"]
    route_shapes = {}
    for (rid, direction), sid in rep_shape.items():
        pts = sorted(shape_pts.get(sid, []))
        route_shapes[f"{rid}|{direction}"] = [[round(lat, 5), round(lon, 5)]
                                              for _, lat, lon in pts[::3]]

    # départs bateau 28M / 18M / 8M (tous services, triés)
    by_trip = collections.defaultdict(list)
    for st in stop_times:
        by_trip[st["trip_id"]].append(st)
    ferry_trips = []
    for t in trips:
        if route_by_id[t["route_id"]]["route_type"] == "4":
            seq = sorted(by_trip[t["trip_id"]], key=lambda x: int(x["stop_sequence"]))
            ferry_trips.append({
                "route": t["route_id"], "direction": t["direction_id"],
                "service": t["service_id"],
                "stops": [{"stop_id": s["stop_id"], "dep": s["departure_time"][:5],
                           "arr": s["arrival_time"][:5]} for s in seq],
            })

    vehicles = []
    try:
        req = urllib.request.Request(FEEDS["vehicle_positions"],
                                     headers={"User-Agent": "app-tpm-mistral-prototype/0.1"})
        raw = urllib.request.urlopen(req, timeout=30).read()
        vehicles = parse_vehicles(raw)
    except Exception as e:
        print("vehicle feed error:", e)

    data = {
        "generated_at": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "feeds": FEEDS,
        "counts": {"routes": len(routes), "stops": len(stops), "trips": len(trips),
                   "vehicles_snapshot": len(vehicles)},
        "routes": [{"id": r["route_id"], "short": r["route_short_name"],
                    "long": r["route_long_name"], "type": int(r["route_type"]),
                    "color": "#" + (r["route_color"] or "888888")} for r in routes],
        "stops": [{"id": s["stop_id"], "name": s["stop_name"],
                   "lat": float(s["stop_lat"]), "lon": float(s["stop_lon"])} for s in stops],
        "route_shapes": route_shapes,
        "ferry_trips": ferry_trips,
        "vehicles_snapshot": vehicles,
    }
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False)
    print("written", OUT, os.path.getsize(OUT), "bytes")
    print(data["counts"])
    print("ferry routes:", [r["short"] for r in data["routes"] if r["type"] == 4],
          "cable:", [r["short"] for r in data["routes"] if r["type"] == 6])

if __name__ == "__main__":
    main()
