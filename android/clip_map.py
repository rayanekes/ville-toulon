"""Rebuild and verify the Android basemap locally with pmtiles==3.8.2."""
import math
from pathlib import Path

from pmtiles.reader import MemorySource, Reader, all_tiles
from pmtiles.tile import zxy_to_tileid
from pmtiles.writer import write

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT.parent / "data/var.pmtiles"
TARGET = ROOT / "app/src/main/assets/tpm.pmtiles"
# West, south, east, north. Cover the walking graph, north of La Crau
# and a separate strip for Porquerolles, Port-Cros and Le Levant.
BOXES = [(5.75, 43.01, 6.25, 43.24), (6.14, 42.97, 6.55, 43.07)]


def tile(lon, lat, zoom):
    scale = 1 << zoom
    return (int((lon + 180) / 360 * scale),
            int((1 - math.asinh(math.tan(math.radians(lat))) / math.pi) * scale / 2))


def coverage(boxes=BOXES):
    for z in range(8, 16):
        for west, south, east, north in boxes:
            left, top = tile(west, north, z)
            right, bottom = tile(east, south, z)
            for x in range(left, right + 1):
                for y in range(top, bottom + 1):
                    yield z, x, y


def main(boxes=BOXES, target=TARGET):
    source = MemorySource(SOURCE.read_bytes())
    reader = Reader(source)
    header = reader.header()
    west, south, east, north = zip(*boxes)
    header.update(min_lon_e7=round(min(west)*1e7), min_lat_e7=round(min(south)*1e7),
                  max_lon_e7=round(max(east)*1e7), max_lat_e7=round(max(north)*1e7),
                  center_lon_e7=59300000 if boxes==BOXES else round((min(west)+max(east))*5e6),
                  center_lat_e7=431200000 if boxes==BOXES else round((min(south)+max(north))*5e6), center_zoom=11)
    wanted = set(coverage(boxes))
    tiles = {key: data for key, data in all_tiles(source) if key in wanted}
    if tiles.keys() != wanted:
        raise ValueError(f"Missing tiles in source: {len(wanted - tiles.keys())}")
    tmp = target.with_suffix(".tmp")
    with write(tmp) as archive:
        for key in sorted(tiles, key=lambda k: zxy_to_tileid(*k)):
            archive.write_tile(zxy_to_tileid(*key), tiles[key])
        archive.finalize(header, reader.metadata())
    result = MemorySource(tmp.read_bytes())
    if dict(all_tiles(result)) != tiles or Reader(result).metadata() != reader.metadata():
        raise ValueError("PMTiles round trip failed")
    tmp.replace(target)
    print(f"{len(tiles)} tiles, {target.stat().st_size} bytes")


if __name__ == "__main__":
    main()
