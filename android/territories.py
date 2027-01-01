"""Generate and validate local download candidates. No server or remote install."""
import hashlib
import json
from pathlib import Path
import clip_map

OUT = Path(__file__).resolve().parents[1]/'.build/t19/territories'
ZONES = {
    'tpm': clip_map.BOXES,
    'dracenie': [(6.26,43.38,6.65,43.66)],
    'esterel': [(6.62,43.33,6.91,43.60)],
    'brignoles': [(5.87,43.29,6.24,43.54)],
}


def main():
    OUT.mkdir(exist_ok=True, parents=True)
    catalog = []
    for key, boxes in ZONES.items():
        name = key+'.pmtiles'
        path = OUT/name
        clip_map.main(boxes, path)
        catalog.append(dict(id=key, boxes=boxes, file=name, bytes=path.stat().st_size,
                            sha256=hashlib.sha256(path.read_bytes()).hexdigest(),
                            networks=['mistral','sncf','prox','express'] if key=='tpm' else [],
                            graphs=['walk','bike','car'] if key=='tpm' else []))
    (OUT/'catalog.json').write_text(json.dumps(dict(schema=1, mapDate='2026-12-30',
        attribution='© OpenStreetMap contributors · Protomaps', territories=catalog), indent=2)+'\n')


if __name__ == '__main__':
    main()
