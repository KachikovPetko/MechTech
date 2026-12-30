"""Прави каросериите за 3D страницата: src/main/resources/static/models/<вид>.glb

Видовете са описани в STYLES: седан, хечбек, комби, джип, бус и спортна кола.

Формата е описана с функция (отрицателна вътре в колата). От нея се вади мрежа, която после се реже на
панели - капак, врати, калници, стъкла, фарове. Механичните части (двигател, спирачки...) се правят в car3d.js.
Предницата е към +x, лявата страна на водача е +y, височината е z. Мерките са в метри.

Пускане: python tools/car-model/build_body.py [вид...]   (иска само numpy)
"""
import json
import pathlib
import struct
import sys

import numpy as np

sys.stdout.reconfigure(encoding='utf-8')

STEP = 0.036


# ------------------------------------------------------------------ форма

def curve(points):
    """Гладка крива през точките (кубичен сплайн без излишни вълни)."""
    p = np.array(sorted(points), float)
    x, y = p[:, 0], p[:, 1]
    h, d = np.diff(x), np.diff(y) / np.diff(x)
    m = np.zeros_like(y)
    same = d[:-1] * d[1:] > 0
    w1, w2 = 2 * h[1:] + h[:-1], h[1:] + 2 * h[:-1]
    with np.errstate(divide='ignore', invalid='ignore'):
        m[1:-1] = np.where(same, (w1 + w2) / (w1 / d[:-1] + w2 / d[1:]), 0)
    m[0], m[-1] = d[0], d[-1]

    def f(q):
        q = np.clip(q, x[0], x[-1])
        i = np.clip(np.searchsorted(x, q) - 1, 0, len(h) - 1)
        t = (q - x[i]) / h[i]
        return ((1 + 2 * t) * (1 - t) ** 2 * y[i] + t * (1 - t) ** 2 * h[i] * m[i]
                + t * t * (3 - 2 * t) * y[i + 1] + t * t * (t - 1) * h[i] * m[i + 1])
    return f


def smax(a, b, k):
    h = np.clip(0.5 + 0.5 * (a - b) / k, 0, 1)
    return b + (a - b) * h + k * h * (1 - h)


def smin(a, b, k):
    return -smax(-a, -b, k)


# deck - горният край на долната част (капак, под прозорците, багажник), roof - линията на кабината,
# belt - долният край на прозорците, posts - A/B/C колони при belt, glass_end - докъде стигат задните стъкла горе
STYLES = {
    'sedan': dict(
        nose=2.16, tail=-2.20, axles=(1.33, -1.36), wheel=1.0, floor=.175, width=.905, nose_z=.44, side=(.80, .52),
        deck=[(2.25, .56), (2.05, .635), (1.75, .73), (1.35, .82), (.95, .885), (.6, .92), (-.4, .945), (-1.2, .975), (-1.75, .99), (-2.05, .985), (-2.25, .95)],
        roof=[(1.25, .72), (.88, .885), (.5, 1.09), (.12, 1.265), (-.2, 1.345), (-.6, 1.365), (-1.0, 1.325), (-1.45, 1.17), (-1.9, .975), (-2.2, .80)],
        shoulder=[(2.2, .60), (1.33, .735), (0, .76), (-1.36, .80), (-2.2, .80)],
        door=.80, pillar_b=-.31, glass=(.60, -1.40), rear_corner=-1.47, screen=(.02, 1.285), back=(-.95, 1.035, 1.262), gate=(-1.55, .60, 1.10),
        lights=0, rear_lights=[(.36, .80), (.80, .79), (1.12, .775), (1.14, .84), (.85, .885), (.36, .865)]),
    'hatchback': dict(
        nose=2.0, tail=-1.95, axles=(1.27, -1.30), wheel=.98, floor=.18, width=.89, nose_z=.47, side=(.80, .42),
        deck=[(2.1, .60), (1.9, .69), (1.6, .785), (1.2, .875), (.9, .925), (.5, .955), (-.8, .99), (-1.6, 1.01), (-2.05, 1.0)],
        roof=[(1.25, .72), (.93, .925), (.55, 1.15), (.15, 1.35), (-.2, 1.435), (-.6, 1.46), (-1.1, 1.435), (-1.48, 1.365), (-1.70, 1.22), (-1.93, .96), (-2.05, .72)],
        shoulder=[(2.1, .64), (1.27, .77), (0, .80), (-1.30, .85), (-2.0, .86)],
        door=.80, pillar_b=-.27, glass=(.66, -1.50), rear_corner=-1.36, screen=(.08, 1.375), back=(-1.45, 1.045, 1.335), gate=(-1.42, .62, 1.40),
        lights=.05, rear_lights=[(.60, .82), (.84, .82), (1.06, .84), (1.10, 1.0), (.86, .985), (.64, .96)]),
    'wagon': dict(
        nose=2.18, tail=-2.34, axles=(1.34, -1.38), wheel=1.0, floor=.175, width=.905, nose_z=.45, side=(.80, .44),
        deck=[(2.25, .57), (2.05, .645), (1.75, .74), (1.35, .83), (.95, .895), (.6, .93), (-.4, .955), (-1.4, .985), (-2.4, 1.0)],
        roof=[(1.25, .72), (.90, .895), (.52, 1.11), (.13, 1.30), (-.2, 1.385), (-.6, 1.415), (-1.3, 1.41), (-1.75, 1.37), (-2.03, 1.24), (-2.27, 1.0), (-2.42, .76)],
        shoulder=[(2.2, .61), (1.34, .745), (0, .775), (-1.38, .82), (-2.3, .82)],
        door=.80, pillar_b=-.31, glass=(.62, -1.95), rear_corner=-1.42, screen=(.05, 1.335), back=(-1.80, 1.035, 1.325), gate=(-1.76, .60, 1.385),
        lights=0, rear_lights=[(.58, .80), (.84, .79), (1.10, .80), (1.14, .90), (.86, .955), (.62, .93)]),
    'suv': dict(
        nose=2.14, tail=-2.10, axles=(1.35, -1.36), wheel=1.12, floor=.27, width=.93, nose_z=.62, side=(.83, .36),
        deck=[(2.22, .80), (2.04, .90), (1.75, .985), (1.35, 1.05), (.98, 1.095), (.6, 1.12), (-.4, 1.145), (-1.4, 1.17), (-2.2, 1.17)],
        roof=[(1.30, .90), (.98, 1.095), (.60, 1.33), (.24, 1.53), (-.1, 1.635), (-.5, 1.67), (-1.2, 1.655), (-1.62, 1.60), (-1.86, 1.44), (-2.08, 1.13), (-2.2, .9)],
        shoulder=[(2.2, .80), (1.35, .93), (0, .955), (-1.36, 1.0), (-2.1, 1.0)],
        door=.84, pillar_b=-.27, glass=(.70, -1.72), rear_corner=-1.42, screen=(.14, 1.575), back=(-1.62, 1.205, 1.565), gate=(-1.58, .74, 1.625),
        lights=.23, rear_lights=[(.58, .98), (.84, .97), (1.08, .985), (1.12, 1.10), (.86, 1.14), (.62, 1.115)]),
    'van': dict(
        nose=2.36, tail=-2.72, axles=(1.62, -1.62), wheel=1.04, floor=.24, width=.95, nose_z=.55, side=(.915, .10),
        deck=[(2.45, .74), (2.25, .86), (2.0, .985), (1.75, 1.08), (1.5, 1.13), (1.0, 1.15), (-2.8, 1.15)],
        roof=[(2.05, .84), (1.72, 1.09), (1.35, 1.44), (1.02, 1.74), (.72, 1.93), (.35, 2.02), (-.2, 2.05), (-2.3, 2.045), (-2.58, 1.99), (-2.70, 1.80), (-2.78, 1.2), (-2.9, .6)],
        shoulder=[(2.4, .76), (1.62, .90), (0, .95), (-2.8, .95)],
        door=1.24, pillar_b=.22, glass=(1.36, .25), rear_corner=-1.02, screen=(.62, 1.86), back=(-2.5, 1.20, 1.78), gate=(-2.45, .46, 1.94),
        lights=.19, rear_lights=[(.76, .78), (.98, .78), (.985, 1.20), (.76, 1.20)]),
    'sport': dict(
        nose=2.20, tail=-2.12, axles=(1.32, -1.28), wheel=1.03, floor=.135, width=.94, nose_z=.34, side=(.80, .62),
        deck=[(2.28, .40), (2.1, .49), (1.8, .62), (1.32, .755), (.95, .79), (.5, .82), (-.4, .86), (-1.28, .925), (-1.8, .92), (-2.2, .87)],
        roof=[(1.4, .60), (1.04, .775), (.62, .955), (.22, 1.105), (-.12, 1.18), (-.45, 1.19), (-.85, 1.135), (-1.35, 1.01), (-1.85, .87), (-2.2, .7)],
        shoulder=[(2.2, .45), (1.32, .70), (0, .70), (-1.28, .80), (-2.1, .78)],
        door=.76, pillar_b=-.52, glass=(.72, -1.12), rear_corner=None, screen=(.10, 1.135), back=(-.80, .945, 1.10), gate=(-1.60, .56, 1.02),
        lights=-.08, arch=.10, rear_lights=[(.40, .765), (.78, .755), (1.06, .745), (1.08, .79), (.80, .825), (.40, .815)]),
}
SCALE = 3.0             # в GLB координатите са цели числа, разделени на този мащаб
S = {}                  # избраният вид


def use(name):
    global deck, roof, plan, shoulder, floor, AXLES, NOSE, TAIL, WHEEL_Z, ARCH_R
    S.clear()
    S.update(STYLES[name], name=name)
    deck, roof, shoulder = curve(S['deck']), curve(S['roof']), curve(S['shoulder'])
    AXLES, NOSE, TAIL = S['axles'], S['nose'], S['tail']
    WHEEL_Z, ARCH_R = .33 * S['wheel'], .33 * S['wheel'] + .055
    w, f = S['width'], S['floor']
    plan = curve([(NOSE, w - .11), (NOSE - .28, w - .035), (AXLES[0], w), (.5, w - .01), (-.4, w - .005), (AXLES[1], w + .02),
                  (TAIL + .3, w - .02), (TAIL, w - .095)])
    floor = curve([(NOSE, f + .06), (NOSE - .45, f + .01), (0, f), (TAIL + .5, f + .025), (TAIL, f + .125)])


def body(p):
    x, y, z = p[..., 0], np.abs(p[..., 1]), p[..., 2]
    zs, base = shoulder(x), S['floor']
    w = plan(x) + sum(.018 * np.exp(-((x - a) / .34) ** 2) for a in AXLES)
    below, above = np.maximum(zs - z, 0), np.maximum(z - zs, 0)
    # под рамото стената леко влиза навътре и пак излиза при прага
    w = w - .03 * np.sin(np.clip(below / (zs - base - .1), 0, 1) * np.pi) ** 2 * np.exp(-(x / 1.0) ** 4)
    w = w - .5 * np.maximum(base + .185 - z, 0) ** 1.6 - 1.1 * above ** 1.5
    c = S['nose_z']
    front = x - (NOSE - .42 * (y / .9) ** 2.6 - .55 * np.abs(z - c) ** 1.7)
    back = (TAIL + .20 * (y / .9) ** 3 + .10 * np.abs(z - c - .18) ** 1.5 + .28 * np.maximum(c - z, 0)) - x
    hump = S.get('arch', 0) * np.exp(-((x - AXLES[0]) / .42) ** 2) * np.exp(-((y - .74) / .2) ** 2)     # изпъкнал калник
    low = smax(y - w, z - (deck(x) + hump - .045 * (y / .8) ** 2), .055)
    low = smax(smax(low, floor(x) - z, .05), smax(front, back, .02), .07)
    # кабина: горе е по-тясна, предното стъкло е извито
    belt, (half, lean) = deck(np.array(0.)), S['side']
    side = y - (half - lean * np.maximum(z - belt, 0) - .10 * np.clip((x + .9) / (TAIL + .9), 0, 1) ** 2 * (lean > .2))
    top = z - (roof(x + .16 * y ** 2 * np.sign(x + .5)) - .06 * (y / .6) ** 2 * (1 if lean > .2 else .35))
    cabin = smax(smax(smax(side, top, .06), belt - .24 - z, .02), np.maximum(x - NOSE + .5, TAIL + .03 - x), .03)
    cabin = np.maximum(cabin, back + .012)          # да не се подава зад задницата
    return smin(low, cabin, .035)


def gradient(p, f=body, e=2e-3):
    g = np.stack([f(p + d) - f(p - d) for d in np.eye(3) * e], -1)
    return g / np.maximum(np.linalg.norm(g, axis=1, keepdims=True), 1e-9)


def surface():
    """Surface nets: по една точка в клетка, през която минава повърхността."""
    lo, hi = np.array([TAIL - .15, -1.1, .05]), np.array([NOSE + .15, 1.1, max(z for _, z in S['roof']) + .12])
    n = np.ceil((hi - lo) / STEP).astype(int)
    n[1] += n[1] % 2                       # симетрично спрямо средата
    axes = [np.linspace(lo[i], hi[i], n[i] + 1) for i in range(3)]
    v = body(np.stack(np.meshgrid(*axes, indexing='ij'), -1))
    s = v < 0
    corner = sum(s[a:a + n[0], b:b + n[1], c:c + n[2]].astype(int) for a in (0, 1) for b in (0, 1) for c in (0, 1))
    cells = np.argwhere((corner > 0) & (corner < 8))
    ids = -np.ones(n, int)
    ids[tuple(cells.T)] = np.arange(len(cells))
    size = (hi - lo) / n
    pts = lo + (cells + .5) * size
    for _ in range(12):
        d = body(pts)
        g = np.stack([(body(pts + e) - body(pts - e)) / 4e-3 for e in np.eye(3) * 2e-3], -1)
        pts = pts - np.clip(d / np.maximum((g * g).sum(1), .2), -.02, .02)[:, None] * g
    tris = []
    for ax in range(3):
        u, w = (ax + 1) % 3, (ax + 2) % 3
        a = s.take(range(n[ax]), ax)
        b = s.take(range(1, n[ax] + 1), ax)
        for flip, mask in ((False, a & ~b), (True, ~a & b)):
            e = np.argwhere(mask)
            du, dw = np.eye(3, dtype=int)[u], np.eye(3, dtype=int)[w]
            q = [ids[tuple((e - k).T)] for k in (0 * du, du, du + dw, dw)]
            q = q[::-1] if flip else q
            quad = np.stack(q, 1)
            d1 = np.linalg.norm(pts[quad[:, 0]] - pts[quad[:, 2]], axis=1)
            d2 = np.linalg.norm(pts[quad[:, 1]] - pts[quad[:, 3]], axis=1)
            short = d1 <= d2
            tris += [np.where(short[:, None], quad[:, [0, 1, 2]], quad[:, [0, 1, 3]]),
                     np.where(short[:, None], quad[:, [0, 2, 3]], quad[:, [1, 2, 3]])]
    t = np.concatenate(tris)
    nrm = np.cross(pts[t[:, 1]] - pts[t[:, 0]], pts[t[:, 2]] - pts[t[:, 0]])
    wrong = (nrm * gradient(pts[t].mean(1))).sum(1) < 0
    t[wrong] = t[wrong][:, ::-1]
    return pts, t


# ------------------------------------------------------------------ рязане

def cut(mesh, g):
    """Реже мрежата по g = 0. Връща (частта с g < 0, останалото)."""
    v, t = mesh
    if not len(t):
        return mesh, mesh
    d = g(v)
    d = np.where(np.abs(d) < 1e-6, 1e-6, d)
    neg = d[t] < 0
    k = neg.sum(1)
    parts = {True: [t[k == 3]], False: [t[k == 0]]}
    verts, cache, extra = v, {}, []

    def mid(i, j):
        key = (min(i, j), max(i, j))
        if key not in cache:
            a, b = v[key[0]], v[key[1]]
            f = d[key[0]] / (d[key[0]] - d[key[1]])
            cache[key] = len(v) + len(extra)
            extra.append(a + (b - a) * f)
        return cache[key]

    new = {True: [], False: []}
    for tri, m in zip(t[(k == 1) | (k == 2)], neg[(k == 1) | (k == 2)]):
        alone = m.sum() == 1
        i = int(np.argmax(m == alone))
        a, b, c = tri[i], tri[(i + 1) % 3], tri[(i + 2) % 3]
        ab, ac = mid(a, b), mid(a, c)
        new[bool(alone)].append((a, ab, ac))
        new[not alone] += [(ab, b, c), (ab, c, ac)]
    if extra:
        verts = np.vstack([v, np.array(extra)])
    out = []
    for side in (True, False):
        tt = np.concatenate(parts[side] + ([np.array(new[side])] if new[side] else []))
        out.append((verts, tt.astype(int)))
    return out


def polygon(pts, r=0.0):
    """Разстояние до многоъгълник (отрицателно вътре), r закръгля ъглите."""
    p = np.array(pts, float)
    c = p.mean(0)

    def g(q):
        d = np.full(len(q), 1e9)
        inside = np.zeros(len(q), bool)
        for a, b in zip(p, np.roll(p, -1, 0)):
            e, w = b - a, q - a
            h = np.clip((w @ e) / (e @ e), 0, 1)
            d = np.minimum(d, np.linalg.norm(w - h[:, None] * e, axis=1))
            cross = ((a[1] > q[:, 1]) != (b[1] > q[:, 1]))
            with np.errstate(divide='ignore', invalid='ignore'):
                inside ^= cross & (q[:, 0] < (b[0] - a[0]) * (q[:, 1] - a[1]) / (b[1] - a[1]) + a[0])
        return np.where(inside, -d, d) - r
    if r:                                   # вътрешният многоъгълник е по-малък, закръглянето го връща
        e = np.roll(p, -1, 0) - p
        area = (p[:, 0] * np.roll(p[:, 1], -1) - np.roll(p[:, 0], -1) * p[:, 1]).sum()
        nrm = np.stack([-e[:, 1], e[:, 0]], 1) / np.linalg.norm(e, axis=1)[:, None] * np.sign(area)
        q = []
        for i in range(len(p)):
            n1, n2 = nrm[i - 1], nrm[i]
            q.append(p[i] + r * (n1 + n2) / (1 + n1 @ n2))
        p = np.array(q)
    return g


def both(*gs):
    return lambda v: np.max([g(v) for g in gs], 0)


side_view = lambda g: (lambda v: g(v[:, [0, 2]]))
top_view = lambda g: (lambda v: g(np.stack([v[:, 0], np.abs(v[:, 1])], 1)))
front_view = lambda g: (lambda v: g(np.stack([np.abs(v[:, 1]), v[:, 2]], 1)))
around_nose = lambda g: (lambda v: g(np.stack([np.abs(v[:, 1]) + NOSE - v[:, 0], v[:, 2]], 1)))
around_tail = lambda g: (lambda v: g(np.stack([np.abs(v[:, 1]) + v[:, 0] - TAIL, v[:, 2]], 1)))
more = lambda i, a: (lambda v: a - v[:, i])     # координата i > a
less = lambda i, a: (lambda v: v[:, i] - a)
wide = lambda a: (lambda v: a - np.abs(v[:, 1]))
narrow = lambda a: (lambda v: np.abs(v[:, 1]) - a)


def floor_plate():
    """Подът - лек лист, изрязан около колелата."""
    a, b, r = *AXLES, ARCH_R
    xs = np.array([TAIL + .24, b - r, b + r, (b + a) / 2 - .35, (b + a) / 2 + .35, a - r, a + r, NOSE - .3])
    v, t = [], []
    for i in range(len(xs) - 1):
        half = S['width'] - (.36 if i in (1, 5) else .28 if i in (0, 6) else .125)
        p, q, k = xs[i], xs[i + 1], len(v)
        zp, zq = float(floor(p)) + .03, float(floor(q)) + .03
        v += [(p, -half, zp), (q, -half, zq), (q, half, zq), (p, half, zp)]
        t += [(k, k + 1, k + 2), (k, k + 2, k + 3)]
    return np.array(v), np.array(t)


# ------------------------------------------------------------------ линии по панелите (само за чертежа)

def project(pts, axis, start):
    """Спуска точките по ос, докато опрат в каросерията."""
    p = np.array(pts, float)
    a, b = np.full(len(p), start), np.zeros(len(p))
    b[:] = .3 if axis == 2 else 0
    for _ in range(40):
        m = (a + b) / 2
        p[:, axis] = m
        inside = body(p) < 0
        a, b = np.where(inside, a, m), np.where(inside, m, b)
    p[:, axis] = a
    return p


def stroke(axis, pts, start, n=26, mirror=True):
    """Гладка линия; pts са в двете останали координати."""
    p = np.array(pts, float)
    s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))]
    q = np.linspace(0, s[-1], n)
    c = np.stack([curve(list(zip(s, p[:, i])))(q) for i in (0, 1)], 1)
    out = []
    for m in ((1, -1) if mirror else (1,)):
        full = np.insert(c, axis, 0, axis=1)
        if axis == 1:
            line = project(full, 1, 1.1)
            line[:, 1] *= m
        else:
            line = project(full, axis, NOSE + .2 if axis == 0 else 2.2)
            line[:, 1] *= m
        out.append(line)
    return out


def GRILLE():
    """Долен и горен край на решетката."""
    c = S['nose_z']
    return (c - .17, c + (.10 if S['name'] in ('suv', 'van') else .035))


def strokes():
    side = lambda pts, **k: stroke(1, pts, 1.1, **k)
    top = lambda pts, **k: stroke(2, pts, 1.6, **k)
    nose = lambda pts, **k: stroke(0, pts, 2.4, **k)
    lines = {}

    def put(name, pair):                     # stroke връща лявата, после дясната линия
        lines.setdefault(name + '_L', []).append(pair[0])
        lines.setdefault(name + '_R', []).append(pair[1])

    def along(x0, x1, dz):                   # успоредно на рамото
        return side([(x, float(shoulder(x)) + dz) for x in np.linspace(x0, x1, 5)])

    def handle(x, z):
        return side([(x, z - .02), (x - .09, z - .003), (x - .19, z - .015), (x - .09, z - .027), (x, z - .02)], n=20)
    a, b = AXLES
    door, mid, end, sill = S['door'], S['pillar_b'], S['rear_corner'], S['floor'] + .155
    front_z, back_z = float(shoulder(mid + .15)) + .09, float(shoulder(b + .4)) + .075
    put('fender_front', along(NOSE - .55, door + .01, .012))
    put('door_front', along(door - .02, mid + .01, .015))
    put('door_front', side([(door - .03, sill + .01), (mid + .01, sill)]))
    put('door_front', handle(mid + .24, front_z))
    if end is not None:
        put('door_rear', along(mid - .02, max(end, b + .16) + .04, .015))
        put('door_rear', side([(mid - .02, sill), (b + ARCH_R + .08, sill + .02)]))
        put('door_rear', handle(mid - .15, front_z) if S['name'] == 'van' else handle(b + .5, back_z))
        put('fender_rear', along(b + .12, TAIL + .25, .012))
    else:
        put('fender_rear', along(mid - .02, TAIL + .25, .012))
    if S['name'] == 'van':                   # релса на плъзгащата врата и ребра на товарния отсек
        put('fender_rear', side([(-1.06, 1.17), (-2.45, 1.17)]))
        for x in (-1.45, -1.9, -2.3):
            put('fender_rear', side([(x, 1.24), (x, 1.80)]))
    front = S['glass'][0] + .35
    lines['hood'] = (top([(NOSE - .42, .30), ((NOSE - .42 + front) / 2, .43), (front, .53)])
                     + top([(NOSE - .36, .10), ((NOSE - .36 + front) / 2, .15), (front + .02, .2)]))
    g = GRILLE()
    lines['grille'] = [l for k in (.22, .42, .62, .82) for l in nose([(-.55, g[0] + (g[1] - g[0]) * k), (0, g[0] + (g[1] - g[0]) * k), (.55, g[0] + (g[1] - g[0]) * k)], mirror=False)]
    m = g[0]
    lines['bumper_front'] = (nose([(.70, m + .03), (.80, m + .06), (.78, m + .17), (.70, m + .15), (.70, m + .03)], n=22)
                             + nose([(-.62, m - .035), (0, m - .045), (.62, m - .035)], mirror=False)
                             + nose([(-.5, g[1] + .045), (0, g[1] + .035), (.5, g[1] + .045)], mirror=False))
    return lines


def panels():
    rest = surface()
    out = {}

    def take(name, g, split=False):
        nonlocal rest
        part, rest = cut(rest, g)
        if split:                            # лява и дясна половина като отделни части
            l, r = cut(part, less(1, 0))
            out[name + '_R'], out[name + '_L'] = l, r
        else:
            out[name] = part

    for a in AXLES:                          # отвори за колелата
        _, rest = cut(rest, both(lambda v, a=a: np.hypot(v[:, 0] - a, v[:, 2] - WHEEL_Z) - ARCH_R, wide(.52)))
    under, rest = cut(rest, lambda v: v[:, 2] - floor(v[:, 0]) - .035)
    out['floor'] = floor_plate()

    # ---- светлини и решетка
    d = S['lights']
    take('headlight', around_nose(polygon([(x, z + d) for x, z in ((.62, .585), (.86, .565), (1.12, .60), (1.40, .695), (1.34, .712), (1.02, .675), (.70, .635))], .012)), True)
    g0, g1 = GRILLE()
    take('grille', both(more(0, NOSE - .46), around_nose(polygon([(-.7, g0), (.62, g0), (.70, g0 + .06), (.60, g1), (-.7, g1)], .03))))
    take('taillight', both(less(0, 0), around_tail(polygon(S['rear_lights'], .012))), True)

    # ---- стъкла
    side_top = lambda x: float(roof(x)) - .058 - .045 / (1 + 3 * abs(float(roof(x + .05) - roof(x - .05)) / .1))
    belt = lambda x: float(deck(x)) + .03
    half, lean = S['side']
    at = lambda z, gap: half - lean * max(z - float(deck(0)), 0) - gap
    head_x, head_z = S['screen']
    cowl = float(roof(S['glass'][0] + .24))
    take('windscreen', both(more(0, head_x), front_view(polygon([(-.8, cowl + .045), (at(cowl, .075), cowl + .02), (at(head_z, .075), head_z - .025), (.3, head_z), (-.8, head_z + .01)], .03))))
    back_x, back_lo, back_hi = S['back']
    take('rear_window', both(less(0, back_x), front_view(polygon([(-.8, back_lo + .01), (at(back_lo, .17), back_lo), (at(back_hi, .15), back_hi - .025), (.3, back_hi), (-.8, back_hi + .01)], .03))))

    mid, (gx0, gx1) = S['pillar_b'], S['glass']
    cabin_side = both(wide(.42), lambda v: float(deck(0)) - .05 - v[:, 2])

    def window(x0, x1):
        """Стъкло между две колони: долу е прав ръб, горе следва покрива."""
        xs = [x for x in np.linspace(x0, x1, 9) if side_top(x) > belt(x) + .02]
        return side_view(polygon([(x0, belt(x0)), (x1, belt(x1))] + [(x, side_top(x)) for x in xs[::-1]], .018))
    take('glass_front', both(cabin_side, window(gx0, mid + .04)), True)
    if S['rear_corner'] is None or S['name'] in ('wagon', 'suv'):     # малкото стъкло зад вратите
        split = mid if S['rear_corner'] is None else S['rear_corner'] + .02
        take('glass_quarter', both(cabin_side, window(split - .05, gx1)), True)
        gx1 = split + .05
    if gx1 < mid - .1:
        take('glass_rear', both(cabin_side, window(mid - .04, gx1)), True)

    # ---- врати
    rim = lambda x: side_top(x) + .037
    door, low, (fa, ra) = S['door'], S['floor'] + .062, AXLES
    door = min(door, fa - ARCH_R - .02)
    xs = np.linspace(mid, gx0 - .06, 7)
    take('door_front', both(wide(.40), side_view(polygon([(door, low + .06), (door - .06, low), (mid, low - .005)] + [(x, rim(x)) for x in xs] + [(door - .02, belt(door) - .03)], .02))), True)
    end = S['rear_corner']
    if end is not None:
        if S['name'] == 'van':
            shape = [(mid, low - .005), (end, low), (end, 1.86), (mid, 1.88)]
        else:
            z0 = WHEEL_Z
            shape = [(mid, low - .005), (ra + ARCH_R + .10, low), (ra + ARCH_R - .02, z0 + .08), (ra + ARCH_R - .04, z0 + .28), (ra + .17, z0 + ARCH_R + .06),
                     (end + .02, belt(end) - .03), (end, belt(end) + .05)] + [(x, rim(x)) for x in np.linspace(end + .12, mid, 7) if rim(x) > belt(x) + .06]
        take('door_rear', both(wide(.40), side_view(polygon(shape, .02))), True)

    # ---- капаци, покрив, брони, калници
    nose_hood, cowl_x = NOSE - .27, S['glass'][0] + .25
    take('hood', both(lambda v: deck(v[:, 0]) - .28 - v[:, 2], top_view(polygon([(nose_hood, -.9), (nose_hood - .01, .25), (nose_hood - .13, .56), (fa + .12, .70), (cowl_x + .08, .735), (cowl_x - .04, .60),
                                                             (cowl_x + .05, .3), (cowl_x + .08, -.9)], .03))))
    gate_x, gate_lo, gate_hi = S['gate']
    ew = at(gate_hi, .10)
    take('trunk', both(less(0, gate_x), front_view(polygon([(-.9, gate_lo), (.62, gate_lo), (.68, gate_lo + .10), (max(ew, .52) if gate_hi > 1.2 else .66, gate_hi), (-.9, gate_hi)], .03))))
    rx = min(back_x, gate_x) if gate_hi > 1.2 else back_x
    hw = at(head_z, .10)
    take('roof', both(lambda v: head_z - .12 - v[:, 2], top_view(polygon([(head_x + .04, -.9), (head_x + .01, hw - .1), (head_x - .05, hw), (rx + .15, hw - .02), (rx + .02, hw - .09), (rx - .02, -.9)], .03))))
    take('bumper_front', lambda v: np.maximum(fa + .405 - v[:, 0], v[:, 2] - .74 - d))
    take('bumper_rear', lambda v: np.maximum(v[:, 0] - (ra - .40), v[:, 2] - max(S['rear_lights'][0][1] - .05, .5) * (S['name'] != 'van') - .60 * (S['name'] == 'van')))
    take('fender_front', both(more(0, min(S['door'], door) - .03), more(2, .2), wide(.45), lambda v: v[:, 2] - deck(v[:, 0]) - .01 - S.get('arch', 0)), True)
    take('fender_rear', both(less(0, (mid - .01) if end is None else end - .005 if S['name'] == 'van' else ra + .5), wide(.35), more(2, .2)), True)
    out['frame'] = rest
    return out


# ------------------------------------------------------------------ линии и запис

def compact(mesh):
    v, t = mesh
    a = v[t]
    t = t[np.linalg.norm(np.cross(a[:, 1] - a[:, 0], a[:, 2] - a[:, 0]), axis=1) > 1e-9]
    used, inv = np.unique(t, return_inverse=True)
    return v[used], inv.reshape(-1, 3)


def border(t):
    e = np.sort(np.concatenate([t[:, [0, 1]], t[:, [1, 2]], t[:, [2, 0]]]), 1)
    u, c = np.unique(e, axis=0, return_counts=True)
    return u[c == 1]


def write_glb(meshes, lines, path):
    info = {'front': AXLES[0], 'rear': AXLES[1], 'wheel': S['wheel'], 'floor': S['floor'], 'belt': float(deck(0)), 'width': S['width'],
            'nose': NOSE, 'tail': TAIL, 'height': max(z for _, z in S['roof']), 'column': S['pillar_b'], 'cowl': S['glass'][0], 'hood': float(deck(AXLES[0] + .1))}
    blob, views, acc, gl_meshes, nodes = b'', [], [], [], []

    def add(arr, target, ctype, kind, norm=False, **kw):
        nonlocal blob
        raw = arr.tobytes()
        view = {'buffer': 0, 'byteOffset': len(blob), 'byteLength': len(raw), 'target': target}
        if target == 34962:
            view['byteStride'] = arr.strides[0]
        views.append(view)
        blob += raw + b'\0' * (-len(raw) % 4)
        acc.append({'bufferView': len(views) - 1, 'componentType': ctype, 'count': arr.size if kind == 'SCALAR' else len(arr),
                    'type': kind, **({'normalized': True} if norm else {}), **kw})
        return len(acc) - 1

    scale = SCALE
    for name, mesh in meshes.items():
        v, t = compact(mesh)
        n = gradient(v)
        to_gl = lambda a: np.stack([a[:, 0], a[:, 2], -a[:, 1]], 1)     # z нагоре -> y нагоре
        q = np.zeros((len(v), 4), '<i2')
        q[:, :3] = np.round(to_gl(v) / scale * 32767)
        qn = np.zeros((len(v), 4), 'i1')
        qn[:, :3] = np.round(to_gl(n) * 127)
        pos = add(q, 34962, 5122, 'VEC3', True, min=q[:, :3].min(0).tolist(), max=q[:, :3].max(0).tolist())
        nor = add(qn, 34962, 5120, 'VEC3', True)
        idx = add(t.astype('<u2').ravel(), 34963, 5123, 'SCALAR')
        prims = [{'attributes': {'POSITION': pos, 'NORMAL': nor}, 'indices': idx, 'mode': 4}]
        edges = v[border(t)].reshape(-1, 3)
        extra = [np.repeat(l, 2, 0)[1:-1] for l in lines.get(name, [])]
        edges = np.vstack([edges, *extra]) if extra else edges
        e = np.zeros((len(edges), 4), '<i2')
        e[:, :3] = np.round(to_gl(edges) / scale * 32767)
        prims.append({'attributes': {'POSITION': add(e, 34962, 5122, 'VEC3', True, min=e[:, :3].min(0).tolist(), max=e[:, :3].max(0).tolist())}, 'mode': 1})
        gl_meshes.append({'name': name, 'primitives': prims})
        nodes.append({'name': name, 'mesh': len(gl_meshes) - 1, 'scale': [scale] * 3})
    doc = json.dumps({'asset': {'version': '2.0', 'generator': 'MechTech build_body.py'}, 'scene': 0,
                      'extensionsUsed': ['KHR_mesh_quantization'], 'extensionsRequired': ['KHR_mesh_quantization'],
                      'scenes': [{'nodes': list(range(len(nodes))), 'extras': info}], 'nodes': nodes, 'meshes': gl_meshes,
                      'accessors': acc, 'bufferViews': views, 'buffers': [{'byteLength': len(blob)}]}).encode()
    doc += b' ' * (-len(doc) % 4)
    path.write_bytes(struct.pack('<4sII', b'glTF', 2, 28 + len(doc) + len(blob)) + struct.pack('<I4s', len(doc), b'JSON') + doc
                     + struct.pack('<I4s', len(blob), b'BIN\0') + blob)


if __name__ == '__main__':
    target = pathlib.Path(__file__).resolve().parents[2] / 'src/main/resources/static/models'
    for style in sys.argv[1:] or STYLES:
        use(style)
        parts = panels()
        write_glb(parts, strokes(), target / f'{style}.glb')
        print(f"{style:10} {sum(len(t) for _, t in parts.values())} триъгълника, {(target / f'{style}.glb').stat().st_size // 1024} KB")
