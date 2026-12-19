"""Rebuild the offline TV atlas from Natural Earth land, country and river shapefile archives."""
from hashlib import sha256
from math import asinh, degrees, radians, tan
from pathlib import Path
from struct import unpack_from
import sys
from textwrap import wrap
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
LAND = "0b8e670cf80dce9cbebe2a193bc44ba5602758c22e1fa603980553646d7ff162"
COUNTRIES = "5fed433373581fa648920435f937d95f2d3c0200e067409c6478dcdf1b853139"


RIVERS = "c607d9d7e7702827a7996fff6dc17b87a338c5ed3b52d12c402e0c9669cc7b56"


def parts(path, digest):
    """Read the polygon or polyline parts. Only the five domestic overlays need an administrative ID."""
    if sha256(Path(path).read_bytes()).hexdigest() != digest:
        raise ValueError(f"Unexpected Natural Earth archive: {path}")
    with ZipFile(path) as source:
        name = next(n[:-4] for n in source.namelist() if n.endswith(".shp"))
        shp, dbf = source.read(name + ".shp"), source.read(name + ".dbf")
    row, step = unpack_from("<HH", dbf, 8)
    column = 1
    for offset in range(32, row - 1, 32):
        if dbf[offset:offset + 8] == b"ADM0_A3\0":
            break
        column += dbf[offset + 16]
    pos = 100
    while pos < len(shp):
        code = dbf[row + column:row + column + 3].decode("ascii") if digest == COUNTRIES else ""
        row += step
        end = pos + 8 + unpack_from(">I", shp, pos + 4)[0] * 2
        pos += 8
        if unpack_from("<I", shp, pos)[0] == 0:
            pos = end  # Empty feature.
            continue
        if unpack_from("<I", shp, pos)[0] != (3 if digest == RIVERS else 5):
            raise ValueError("Unexpected geometry")
        count, size = unpack_from("<II", shp, pos + 36)
        indices = unpack_from(f"<{count}I", shp, pos + 44) + (size,)
        start = pos + 44 + 4 * count
        for a, b in zip(indices, indices[1:]):
            yield code, [unpack_from("<dd", shp, start + 16 * i) for i in range(a, b)]
        pos = end


def clip(points, axis, limit, direction):
    output = []
    for b, a in zip(points[-1:] + points[:-1], points):
        inside = (a[axis] - limit) * direction >= 0
        if inside != ((b[axis] - limit) * direction >= 0):
            t = (limit - a[axis]) / (b[axis] - a[axis])
            output.append(tuple(x + t * (y - x) for x, y in zip(a, b)))
        if inside:
            output.append(a)
    return output


def simplify(points, tolerance):
    x, y = points[0]
    dx, dy = points[-1][0] - x, points[-1][1] - y
    length = dx * dx + dy * dy
    best, split = tolerance * tolerance, 0
    for i, (a, b) in enumerate(points[1:-1], 1):
        t = min(1, max(0, ((a - x) * dx + (b - y) * dy) / length)) if length else 0
        distance = (a - x - t * dx)**2 + (b - y - t * dy)**2
        if distance > best:
            best, split = distance, i
    if not split:
        return [points[0], points[-1]]
    return simplify(points[:split + 1], tolerance)[:-1] + simplify(points[split:], tolerance)


def contour(polys, limits, tolerance):
    result = []
    for points in polys:
        for axis, edge, sign in [(0, limits[0], 1), (0, limits[1], -1),
                                 (1, limits[2], 1), (1, limits[3], -1)]:
            points = clip(points, axis, edge, sign)
            if len(points) < 3:
                break
        if len(points) < 3:
            continue
        mercator = [(lon, -degrees(asinh(tan(radians(lat))))) for lon, lat in points]
        chain = simplify(mercator + [mercator[0]], tolerance)[:-1]
        if len(chain) >= 3:
            result.append("M" + " ".join(f"{round(x*40)} {round(y*40)}" for x, y in chain) + "Z")
    return "".join(result)


def waterways(rivers, limits):
    result = []
    west, east, south, north = limits
    for _, points in rivers:
        run = []
        # Keep each open river segment separate. Closing a line draws a fictitious chord.
        for x, y in points + [(999, 999)]:
            if west <= x <= east and south <= y <= north:
                run.append((x, -degrees(asinh(tan(radians(y))))))
            else:
                if len(run) > 1:
                    path = simplify(run, .052)
                    result.append("M" + " ".join(f"{round(a*40)} {round(b*40)}" for a, b in path))
                run = []
    return "".join(result)


def main(land, countries, rivers):
    coast = [p for _, p in parts(land, LAND)]
    europe = (-32, 45, 17, 73)
    paths = {"WORLD": contour(coast, (-180, 180, -64, 78), .52),
             "EUROPE": contour(coast, europe, .087)}
    lines = list(parts(rivers, RIVERS))
    paths["EU_RIVERS"] = waterways(lines, (-15, 29, 32, 63))
    paths["NA_RIVERS"] = waterways(lines, (-130, -60, 23, 53))
    paths["NORTH"] = contour(coast, (-145, -49, 11, 65), .12)
    borders = list(parts(countries, COUNTRIES))
    for country in ["GBR", "ESP", "DEU", "ITA", "FRA"]:
        paths[country] = contour([p for key, p in borders if key == country], europe, .067)
    lines = ["package tv.sportdeck;", "", "// Natural Earth. Generated by tools/atlas.py.",
             "final class Land {", "  private Land() {}", ""]
    for key, path in paths.items():
        if not 20 < len(path) < 60000:
            raise ValueError(f"{key} path length {len(path)}")
        chunks = wrap(path, 76, break_on_hyphens=False)
        lines += [f"  static final VectorPath {key} =", "      new VectorPath(",
                  '          "' + '"\n              + " '.join(chunks) + '");']
    lines += ["}", ""]
    (ROOT / "core/src/main/java/tv/sportdeck/Land.java").write_text("\n".join(lines))


if __name__ == "__main__":
    main(*sys.argv[1:])
