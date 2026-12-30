// 3D автомобилът: чертеж или цветен модел, разглобяване и червени проблемни части.
// Каросерията идва от models/<вид>.glb (tools/car-model/build_body.py), механиката се строи тук за седан
// и после се наглася по мерките на избраната каросерия.
// Оси: x напред, y нагоре, z надясно - лявата страна на водача е с отрицателно z.
import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { LineSegments2 } from 'three/addons/lines/LineSegments2.js';
import { LineSegmentsGeometry } from 'three/addons/lines/LineSegmentsGeometry.js';
import { LineMaterial } from 'three/addons/lines/LineMaterial.js';

const FRONT = 1.33, REAR = -1.36, HUB = 0.33, TRACK = 0.79;
const V = (x, y, z) => new THREE.Vector3(x, y, z);

// панел -> [зона, посока на разглобяване, цвят]
const PANELS = {
    hood: ['HOOD', V(.1, 1.15, 0), 'paint'], roof: ['ROOF', V(0, 1.05, 0), 'paint'], trunk: ['TRUNK', V(-.75, .75, 0), 'paint'],
    frame: ['FRAME', V(0, 0, 0), 'paint'], floor: ['FRAME', V(0, 0, 0), 'dark'],
    bumper_front: ['FRONT_BUMPER', V(1.15, 0, 0), 'paint'], grille: ['FRONT_BUMPER', V(1.15, 0, 0), 'dark'],
    bumper_rear: ['REAR_BUMPER', V(-1.0, 0, 0), 'paint'],
    windscreen: ['WINDSCREEN', V(.45, .95, 0), 'glass'], rear_window: ['REAR_WINDOW', V(-.45, .95, 0), 'glass'],
};
for (const [s, k] of [['L', -1], ['R', 1]]) Object.assign(PANELS, {
    ['door_front_' + s]: ['DOOR_F' + s, V(.12, 0, 1.05 * k), 'paint'], ['glass_front_' + s]: ['WINDOW_F' + s, V(.12, .3, 1.05 * k), 'glass'],
    ['door_rear_' + s]: ['DOOR_R' + s, V(-.12, 0, 1.05 * k), 'paint'], ['glass_rear_' + s]: ['WINDOW_R' + s, V(-.12, .3, 1.05 * k), 'glass'],
    ['glass_quarter_' + s]: ['WINDOW_R' + s, V(-.4, .4, .75 * k), 'glass'],
    ['fender_front_' + s]: ['FENDER_F' + s, V(.35, .25, .7 * k), 'paint'], ['fender_rear_' + s]: ['FENDER_R' + s, V(-.35, .25, .7 * k), 'paint'],
    ['headlight_' + s]: ['HEADLIGHT_' + s, V(.85, .35, .3 * k), 'lamp'], ['taillight_' + s]: ['TAILLIGHT_' + s, V(-.75, .3, .3 * k), 'rearlamp'],
});

const COLORS = {
    paint: 0x4b43d6, dark: 0x3a3f55, metal: 0xb9c0d2, steel: 0x8e96ad, rubber: 0x2a2d3a, light: 0xe9ecf6, accent: 0x5cc4ec,
    glass: 0xbfe3f5, lamp: 0xcfe0f2, rearlamp: 0xc9384a, seat: 0x6d7390, copper: 0xc98f5c,
};
const VEIL = .28;
const LINE = 0x6a66c8, LINE_SOFT = 0x9b9adb;
const BROKEN = { fill: 0xff6b63, shade: 0xe0453f, line: 0xb3261e, solid: 0xff4d45, glow: 0xd12a22 };
const FIXED = { fill: 0x5fd3a8, shade: 0x35b386, line: 0x17795a, solid: 0x3ecf98, glow: 0x128a5e };

// ------------------------------------------------------------------ форми

const box = (w, h, d, x = 0, y = 0, z = 0, r = .015) => new RoundedBoxGeometry(w, h, d, 2, Math.min(r, w / 2.1, h / 2.1, d / 2.1)).translate(x, y, z);
const cyl = (r, len, axis, x = 0, y = 0, z = 0, r2 = r, seg = 32) => {
    const g = new THREE.CylinderGeometry(r2, r, len, seg);
    if (axis === 'x') g.rotateZ(-Math.PI / 2);
    if (axis === 'z') g.rotateX(Math.PI / 2);
    return g.translate(x, y, z);
};
const ring = (r, tube, axis, x = 0, y = 0, z = 0) => {
    const g = new THREE.TorusGeometry(r, tube, 16, 64);
    if (axis === 'y') g.rotateX(Math.PI / 2);
    if (axis === 'x') g.rotateY(Math.PI / 2);
    return g.translate(x, y, z);
};
const tube = (r, points, seg = 40) => new THREE.TubeGeometry(new THREE.CatmullRomCurve3(points.map(p => V(...p))), seg, r, 16);
function lathe(profile, seg = 56) {
    let area = 0;                                       // посоката на профила решава накъде гледа повърхността
    profile.forEach((p, i) => { const q = profile[(i + 1) % profile.length]; area += p[0] * q[1] - q[0] * p[1]; });
    const points = (area < 0 ? [...profile].reverse() : profile).map(p => new THREE.Vector2(...p));
    return new THREE.LatheGeometry(points, seg).rotateX(Math.PI / 2);
}

function spring(r, wire, height, turns) {
    const pts = [];
    for (let i = 0; i <= turns * 14; i++) {
        const a = i / 14 * Math.PI * 2;
        pts.push(V(Math.cos(a) * r, i / (turns * 14) * height, Math.sin(a) * r));
    }
    return new THREE.TubeGeometry(new THREE.CatmullRomCurve3(pts), turns * 22, wire, 14);
}

function rim() {
    const shape = new THREE.Shape();
    const n = 5, outer = .222, inner = .06;
    shape.absarc(0, 0, outer, 0, Math.PI * 2);
    for (let i = 0; i < n; i++) {                       // отвор между две спици
        const a = i / n * Math.PI * 2, w = Math.PI / n;
        for (const [from, to, near] of [[a + .13, a + 2 * w - .13, .088]]) {
            const hole = new THREE.Path();
            hole.absarc(0, 0, outer - .018, from, to, false);
            hole.lineTo(Math.cos(a + w + .1) * near, Math.sin(a + w + .1) * near);
            hole.lineTo(Math.cos(a + w - .1) * near, Math.sin(a + w - .1) * near);
            shape.holes.push(hole);
        }
    }
    const spokes = new THREE.ExtrudeGeometry(shape, { depth: .022, bevelEnabled: true, bevelSize: .005, bevelThickness: .006, bevelSegments: 2, curveSegments: 40 });
    const barrel = lathe([[.222, .03], [.234, .035], [.232, .01], [.215, -.03], [.215, -.16], [.232, -.175], [.225, -.18], [.205, -.165], [.205, -.02], [.222, .03]]);
    return [spokes, barrel, cyl(inner - .015, .02, 'z', 0, 0, .03)];
}

// ------------------------------------------------------------------ механика: [зона, посока, {цвят: форми}]

const mix = (a, b, t) => a + (b - a) * t;
const ramp = (a, b, x) => { const t = Math.min(1, Math.max(0, (x - a) / (b - a))); return t * t * (3 - 2 * t); };

/** Частите са начертани за седан; тук всяка точка се мести според базата, височината и купето на колата. */
function fitting(car) {
    const front = car.front - FRONT, rear = car.rear - REAR;
    const nose = (car.nose - car.front) - .83, tail = (car.tail - car.rear) + .84;
    const low = car.floor - .175, bay = Math.min(car.hood - .8, low + .06) - .068;
    const tall = (car.belt - car.floor) / .77, seat = car.column + .31;
    const chassis = p => {
        const x = p.x;
        p.y += mix(low, mix(low, bay, ramp(.28, .5, p.y)), ramp(.6, 1, x));
        p.x += mix(rear, front, ramp(-1, .9, x)) + nose * ramp(1.6, 1.82, x) + tail * ramp(-1.6, -1.75, x);
    };
    const cabin = p => { p.x += seat; p.y = car.floor + (p.y - .175) * tall; };
    const both = p => {
        const a = p.clone(), b = p.clone(), t = ramp(.5, 1, p.x);
        cabin(a); chassis(b); p.lerpVectors(a, b, t);
    };
    const wheel = p => { p.y = mix(HUB * car.wheel + (p.y - HUB), p.y + bay, ramp(.4, .7, p.y)); p.x += p.x > 0 ? front : rear; p.z += Math.sign(p.z) * (car.width - .905); };
    return { chassis, cabin, both, wheel };
}
function warp(geometry, move) {
    const pos = geometry.attributes.position, v = V(0, 0, 0);
    for (let i = 0; i < pos.count; i++) { move(v.fromBufferAttribute(pos, i)); pos.setXYZ(i, v.x, v.y, v.z); }
    return geometry;
}

function mechanics(car) {
    const parts = [], fit = fitting(car);
    const how = { INTERIOR: fit.cabin, STEERING: fit.both, ELECTRONICS: fit.both, SUSPENSION: fit.wheel, WHEEL: null, BRAKE: null };     // по първата дума от името на зоната
    const add = (zone, dir, tones) => {
        const kind = zone.split('_')[0], move = kind in how ? how[kind] : fit.chassis;
        if (move) Object.values(tones).flat().forEach(g => warp(g, move));
        parts.push({ zone, dir, tones });
    };
    const bench = car.tail > -2.5 && car.height > 1.25;     // бусът и спортната кола са без задна седалка

    // двигателят е напречен, над предния мост
    const X = 1.42;
    add('ENGINE', V(.05, 1.0, .12), {
        steel: [box(.34, .27, .46, X, .5, .1), ...[0, 1, 2, 3].map(i => cyl(.022, .05, 'y', X + .02, .775, -.06 + i * .11))],
        metal: [box(.31, .1, .46, X, .69, .1), cyl(.075, .03, 'z', X, .42, .365), cyl(.045, .03, 'z', X - .1, .6, .365), cyl(.04, .03, 'z', X + .1, .66, .365),
            ...[0, 1, 2, 3].map(i => tube(.02, [[X - .12, .7, -.06 + i * .11], [X - .22, .74, -.06 + i * .11], [X - .27, .64, -.06 + i * .11]], 14)),
            cyl(.045, .46, 'z', X - .28, .62, .1)],
        dark: [box(.24, .045, .42, X + .01, .76, .1, .02),
            tube(.009, [[X + .06, .36, .37], [X + .078, .42, .37], [X + .145, .66, .37], [X + .1, .705, .37], [X - .1, .65, .37], [X - .145, .6, .37], [X - .07, .39, .37], [X, .34, .37], [X + .06, .36, .37]], 60)],
    });
    add('OIL', V(.55, .62, .2), {
        accent: [cyl(.042, .1, 'x', X + .24, .47, .02), cyl(.03, .02, 'x', X + .18, .47, .02)],
        dark: [box(.3, .09, .4, X, .32, .1, .03), cyl(.025, .03, 'y', X + .06, .8, .24)],
    });
    add('TRANSMISSION', V(-.05, .62, -.75), {
        metal: [cyl(.17, .1, 'z', X, .47, -.18, .13), box(.26, .22, .2, X - .02, .45, -.32, .05), cyl(.09, .06, 'z', X - .06, .4, -.44)],
        copper: [cyl(.13, .018, 'z', X, .47, -.245), ring(.1, .012, 'z', X, .47, -.23)],
        dark: [tube(.012, [[X - .1, .56, -.32], [.9, .5, -.12], [.45, .42, 0], [.42, .62, 0]]), new THREE.SphereGeometry(.03, 16, 12).translate(.42, .64, 0)],
    });
    for (const [s, k] of [['L', -1], ['R', 1]]) add('DRIVESHAFT_' + s, V(-.1, -.38, 0), {
        steel: [cyl(.018, .42, 'z', FRONT, HUB, .42 * k), cyl(.045, .08, 'z', FRONT, HUB, .24 * k, .035), cyl(.045, .08, 'z', FRONT, HUB, .6 * k, .035)],
    });
    add('COOLING', V(.72, .35, 0), {
        metal: [box(.035, .34, .92, 1.86, .47, 0)], dark: [box(.045, .34, .05, 1.86, .47, -.47), box(.045, .34, .05, 1.86, .47, .47), ring(.14, .01, 'x', 1.82, .47, .1),
            ...[0, 1, 2, 3, 4].map(i => box(.012, .12, .035, 0, .07, 0, .005).rotateX(i * Math.PI * .4).translate(1.82, .47, .1)),
            tube(.02, [[1.83, .6, -.36], [1.7, .68, -.3], [1.58, .68, -.12]], 20)],
        accent: [box(.12, .12, .14, 1.02, .76, .52, .03)],
    });
    add('AIR_CONDITIONING', V(.3, .95, .62), {
        accent: [cyl(.055, .14, 'z', X + .2, .36, .28), cyl(.06, .02, 'z', X + .2, .36, .36)],
        metal: [box(.02, .3, .8, 1.905, .47, 0), tube(.008, [[1.9, .6, .38], [1.75, .7, .5], [1.2, .72, .5], [.95, .74, .3]])],
        light: [box(.16, .05, .3, .9, .8, .3)],
    });
    add('BATTERY', V(.25, 1.0, -.5), {
        dark: [box(.2, .17, .26, 1.5, .62, -.54)], light: [box(.205, .025, .265, 1.5, .715, -.54)],
        copper: [cyl(.014, .035, 'y', 1.55, .745, -.62), cyl(.014, .035, 'y', 1.55, .745, -.46)],
    });
    add('ALTERNATOR', V(.5, .85, .55), {
        copper: [cyl(.06, .11, 'z', X + .2, .56, .28)], metal: [cyl(.064, .02, 'z', X + .2, .56, .23), cyl(.03, .03, 'z', X + .2, .56, .36), cyl(.035, .16, 'z', X - .22, .4, -.12)],
    });
    add('ELECTRONICS', V(-.1, 1.05, -.75), {
        dark: [box(.2, .07, .14, 1.12, .78, -.55)], accent: [box(.18, .015, .12, 1.12, .822, -.55)],
        light: [box(.012, .1, .24, .56, .89, -.37), box(.012, .11, .2, .555, .88, 0)],
    });
    add('EXHAUST', V(0, -.42, 0), {
        steel: [...[0, 1, 2, 3].map(i => tube(.018, [[X + .16, .62, -.06 + i * .11], [X + .22, .56, .0 + i * .07], [X + .2, .36, .08], [X + .1, .25, .06]], 18)),
            tube(.026, [[X + .1, .25, .06], [1.0, .235, .05], [.6, .235, .05]], 24), tube(.026, [[.2, .235, .05], [-.6, .235, .05], [-1.25, .27, .16], [-1.72, .34, .16]], 40)],
        metal: [cyl(.07, .36, 'x', .4, .245, .05), box(.24, .15, .68, -1.86, .37, 0, .06), cyl(.035, .2, 'x', -2.05, .33, .3), cyl(.035, .2, 'x', -2.05, .33, -.3)],
    });
    add('FUEL', V(-.1, -.36, -.0), {
        dark: [box(.46, .17, .92, -.82, .35, 0, .06)], metal: [cyl(.08, .02, 'y', -.82, .445, .2), tube(.02, [[-.95, .42, .44], [-1.15, .62, .68], [-1.5, .84, .82]], 20)],
    });
    add('STEERING', V(-.15, .85, -.12), {
        dark: [ring(.175, .015, 'x', 0, 0, 0).rotateZ(-.42).translate(.24, .87, -.37), box(.03, .1, .11, 0, 0, 0, .02).rotateZ(-.42).translate(.25, .868, -.37),
            box(.02, .022, .33, 0, 0, 0).rotateZ(-.42).translate(.245, .868, -.37)],
        steel: [tube(.014, [[.25, .865, -.37], [.7, .68, -.37], [1.02, .42, -.3], [1.08, .33, -.3]], 24), cyl(.022, 1.0, 'z', 1.1, .32, 0),
            ...[-1, 1].map(k => tube(.012, [[1.1, .32, .5 * k], [1.18, .325, .68 * k]], 6))],
    });
    add('INTERIOR', V(0, .18, 0), {
        seat: [...[-.37, .37].flatMap(z => [box(.5, .13, .48, -.05, .44, z, .06), box(.13, .56, .47, 0, .28, 0, .06).rotateZ(.24).translate(-.28, .46, z),
            box(.08, .15, .25, 0, 0, 0, .035).rotateZ(.2).translate(-.455, 1.08, z)]),
            ...(bench ? [box(.46, .14, 1.12, -.86, .5, 0, .06), box(.13, .5, 1.12, 0, .25, 0, .06).rotateZ(.38).translate(-1.06, .53, 0)] : [])],
        dark: [box(.26, .2, 1.28, .68, .8, 0, .07), box(.72, .2, .2, .2, .42, 0, .05)],
    });

    for (const [axle, x, caliperSide] of [['F', FRONT, -1], ['R', REAR, 1]]) {
        for (const k of [-1, 1]) {
            const corner = axle + (k < 0 ? 'L' : 'R');
            const place = g => (k < 0 ? g.rotateY(Math.PI) : g).scale(car.wheel, car.wheel, 1)
                .translate(axle === 'F' ? car.front : car.rear, HUB * car.wheel, (car.width - .905 + TRACK) * k);
            add('WHEEL_' + corner, V(0, 0, .85 * k), {
                rubber: [lathe([[.232, .03], [.262, .055], [.3, .06], [.322, .045], [.328, .02], [.328, -.13], [.322, -.155], [.3, -.17], [.262, -.165], [.232, -.175]]),
                    ...[-.09, -.055, -.02].map(z => ring(.327, .003, 'z', 0, 0, z))].map(place),
                metal: rim().map(place),
            });
            add('BRAKE_' + corner, V(0, 0, .42 * k), {
                metal: [lathe([[.055, -.045], [.165, -.045], [.165, -.067], [.055, -.067]]), cyl(.06, .05, 'z', 0, 0, -.04),
                    ...[0, 1, 2, 3, 4].map(i => cyl(.008, .025, 'z', Math.cos(i * 1.2566) * .035, Math.sin(i * 1.2566) * .035, -.008))].map(place),
                accent: [box(.085, .17, .075, .14 * caliperSide * k, .03, -.056, .025)].map(place),
            });
            const top = axle === 'F' ? .8 : .78, zs = .56 * k;
            add('SUSPENSION_' + corner, V(0, .28, .16 * k), {
                accent: [spring(.055, .009, .24, 5).translate(x, .5, zs)],
                steel: [cyl(.028, .3, 'y', x, .42, zs), cyl(.013, .26, 'y', x, .66, zs), cyl(.066, .015, 'y', x, .495, zs), cyl(.066, .02, 'y', x, top - .03, zs),
                    tube(.017, [[x + .2, .27, .26 * k], [x + .06, .24, .5 * k], [x, .24, .62 * k]], 14), tube(.017, [[x - .2, .27, .26 * k], [x - .06, .24, .5 * k], [x, .24, .62 * k]], 14)],
            });
        }
    }
    return parts;
}

// огледала - движат се с предните врати
const mirror = (k, car) => {
    const x = car.cowl + .02, y = car.belt + .02, z = car.width + .015, h = car.height > 1.9 ? 1.9 : 1;
    return [box(.11, .085 * h, .15, x, y + .04 * h, z * k, .035), box(.05, .025, .12, x + .02, y - .02, (z - .1) * k, .01)];
};

// ------------------------------------------------------------------ материали

/** Плавно лавандулово засенчване върху бяло - като рисувано с мастило. */
function inkFill(color, shade, extra = {}) {
    const m = new THREE.MeshBasicMaterial({ color, side: THREE.DoubleSide, polygonOffset: true, polygonOffsetFactor: 1.5, polygonOffsetUnits: 2, ...extra });
    m.onBeforeCompile = s => {
        s.uniforms.uShade = { value: new THREE.Color(shade) };
        s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying vec3 vWorldN;')
            .replace('#include <begin_vertex>', '#include <begin_vertex>\nvWorldN = normalize(mat3(modelMatrix) * normal);');
        s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nuniform vec3 uShade;\nvarying vec3 vWorldN;')
            .replace('#include <color_fragment>', `#include <color_fragment>
                vec3 nn = normalize(vWorldN) * (gl_FrontFacing ? 1. : -1.);
                float lit = dot(nn, normalize(vec3(.35, .9, .45))) * .5 + .5;
                diffuseColor.rgb = mix(uShade, diffuseColor.rgb, smoothstep(.22, .62, lit));`);
    };
    m.customProgramCacheKey = () => 'ink';
    return m;
}

/** Контурът: същата форма, малко издута и обърната наопаки, така че се вижда само ръбът ѝ. */
function outline(color, width) {
    return new THREE.ShaderMaterial({
        side: THREE.BackSide,
        uniforms: { uColor: { value: new THREE.Color(color) }, uWidth: { value: width }, uSize: { value: new THREE.Vector2(1, 1) } },
        vertexShader: `uniform float uWidth; uniform vec2 uSize;
            void main() {
                vec4 p = projectionMatrix * modelViewMatrix * vec4(position, 1.);
                vec3 n = normalize(normalMatrix * normal);
                vec2 d = (projectionMatrix * vec4(n, 0.)).xy;
                p.xy += normalize(d + 1e-6) * uWidth * 2. / uSize * p.w * min(1., length(n.xy) * 2.);
                gl_Position = p;
            }`,
        fragmentShader: 'uniform vec3 uColor; void main() { gl_FragColor = vec4(uColor, 1.); \n#include <colorspace_fragment>\n }',
    });
}

function materials(mark) {
    const line = (color, width, opacity = 1) => new LineMaterial({ color, linewidth: width, transparent: opacity < 1, opacity });
    const solid = {};
    for (const [tone, color] of Object.entries(COLORS)) {
        solid[tone] = new THREE.MeshPhysicalMaterial({
            color, side: THREE.DoubleSide,
            metalness: { metal: .85, steel: .8, copper: .8, paint: .25 }[tone] ?? .05,
            roughness: { paint: .32, metal: .35, steel: .42, rubber: .85, seat: .8, glass: .05, lamp: .1, rearlamp: .15 }[tone] ?? .55,
            clearcoat: tone === 'paint' ? 1 : 0, clearcoatRoughness: .08,
            ...(tone === 'glass' ? { transparent: true, opacity: .38, depthWrite: false } : {}),
        });
    }
    // тънък воал в цвета на частта: през него проблемната част личи, че е отзад
    const veil = m => {
        const v = m.clone();
        Object.assign(v, { transparent: true, opacity: VEIL, depthWrite: false, onBeforeCompile: m.onBeforeCompile, customProgramCacheKey: m.customProgramCacheKey });
        return v;
    };
    const ink = inkFill(0xffffff, 0xdcdcf4), inkDark = inkFill(0xe7e8f8, 0xc9caec);
    return {
        veilInk: veil(ink), veilDark: veil(inkDark), veilSolid: Object.fromEntries(Object.entries(solid).map(([tone, m]) => [tone, veil(m)])),
        depth: new THREE.MeshBasicMaterial({ colorWrite: false, side: THREE.DoubleSide, polygonOffset: true, polygonOffsetFactor: 1.5, polygonOffsetUnits: 2 }),
        ink, inkGlass: inkFill(0xf3f8fe, 0xe2ecfa, { transparent: true, opacity: .55, depthWrite: false }),
        inkDark, inkRed: inkFill(mark.fill, mark.shade), inkHover: inkFill(0xd6effb, 0x9fd6ef),
        ghost: new THREE.MeshBasicMaterial({ color: 0xb9bcec, transparent: true, opacity: .1, depthWrite: false, side: THREE.DoubleSide }),
        solid, solidRed: new THREE.MeshPhysicalMaterial({ color: mark.solid, emissive: mark.glow, emissiveIntensity: .45, roughness: .35, side: THREE.DoubleSide }),
        solidHover: new THREE.MeshPhysicalMaterial({ color: 0x5cc4ec, emissive: 0x2a8fbd, emissiveIntensity: .3, roughness: .4, side: THREE.DoubleSide }),
        line: line(LINE, 1.5), lineSoft: line(LINE_SOFT, 1.05), lineRed: line(mark.line, 1.4), lineGhost: line(LINE, 1.1, .32), lineSolid: line(0x15163a, 1.1, .5),
        hull: outline(LINE, 1.6), hullSoft: outline(LINE_SOFT, 1.1), hullRed: outline(mark.line, 1.5),
    };
}

// ------------------------------------------------------------------ сцена

/**
 * Поставя колата в контейнера.
 * options: zones (проблемни зони), fixed (вече са оправени - в зелено), labels {код: име}, model (адрес на glb), onPick(код), zoom, spin
 */
export async function mountCar(host, options = {}) {
    const labels = options.labels ?? {};
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
    renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
    renderer.autoClear = false;
    renderer.toneMapping = THREE.NoToneMapping;
    host.append(renderer.domElement);
    renderer.domElement.setAttribute('aria-hidden', 'true');
    const tags = host.appendChild(Object.assign(document.createElement('div'), { className: 'car-tags' }));

    const scene = new THREE.Scene();
    const pmrem = new THREE.PMREMGenerator(renderer);
    scene.environment = pmrem.fromScene(new RoomEnvironment(), .04).texture;
    pmrem.dispose();
    const sun = new THREE.DirectionalLight(0xffffff, 1.6);
    sun.position.set(3, 6, 4);
    scene.add(sun);

    const camera = new THREE.PerspectiveCamera(26, 1, .1, 60);
    const controls = new OrbitControls(camera, renderer.domElement);
    Object.assign(controls, { enablePan: false, enableDamping: !calm, dampingFactor: .08, enableZoom: options.zoom ?? true, minDistance: 3.2, maxDistance: 16, maxPolarAngle: Math.PI * .56 });
    renderer.domElement.style.touchAction = 'pan-y';       // на телефон страницата още се превърта нагоре-надолу

    const root = scene.add(new THREE.Group()).children.at(-1);
    const shadow = new THREE.Mesh(new THREE.PlaneGeometry(6.4, 3.4), new THREE.MeshBasicMaterial({ map: shadowTexture(), transparent: true, depthWrite: false }));
    shadow.rotation.x = -Math.PI / 2;
    scene.add(shadow);

    const mat = materials(options.fixed ? FIXED : BROKEN);
    const items = [];

    function addItem(zone, dir, tone, geometry, edges, panel) {
        const group = new THREE.Group();
        const mesh = new THREE.Mesh(geometry, mat.ink);
        const hull = new THREE.Mesh(geometry, mat.hull);
        const line = new LineSegments2(edges, mat.line);
        group.add(hull, mesh, line);
        mesh.userData.zone = zone;
        root.add(group);
        geometry.computeBoundingBox();
        items.push({ zone, dir, tone, panel, group, mesh, hull, line, center: geometry.boundingBox.getCenter(V(0, 0, 0)) });
    }
    const fatEdges = array => new LineSegmentsGeometry().setPositions(array);

    const body = (await new GLTFLoader().loadAsync(options.model ?? '/models/sedan.glb')).scene;
    const car = body.userData;
    shadow.scale.set((car.nose - car.tail) / 4.36, 1, 1);
    shadow.position.x = (car.nose + car.tail) / 2;
    body.updateMatrixWorld(true);
    const lineSets = {}, meshes = {};
    body.traverse(o => {
        if (!o.geometry) return;
        const name = Object.keys(PANELS).find(n => o.name === n || o.parent.name === n || o.name.startsWith(n + '_') && !PANELS[o.name]) ?? o.name;
        const pos = o.geometry.attributes.position, xyz = new Float32Array(pos.count * 3), v = V(0, 0, 0);
        for (let i = 0; i < pos.count; i++) v.fromBufferAttribute(pos, i).applyMatrix4(o.matrixWorld).toArray(xyz, i * 3);
        if (o.isLineSegments) { lineSets[name] = xyz; return; }
        const g = new THREE.BufferGeometry();
        g.setAttribute('position', new THREE.BufferAttribute(xyz, 3));
        g.setAttribute('normal', o.geometry.attributes.normal);
        g.setIndex(o.geometry.index);
        meshes[name] = g;
    });
    for (const [name, [zone, dir, tone]] of Object.entries(PANELS)) {
        if (meshes[name]) addItem(zone, dir, tone, meshes[name], fatEdges(lineSets[name]), true);
    }
    const build = (zone, dir, tones, panel) => {
        for (const [tone, list] of Object.entries(tones)) {
            const g = mergeGeometries(list.map(x => { const n = x.index ? x.toNonIndexed() : x; n.deleteAttribute('uv'); return n; }));
            addItem(zone, dir, tone, g, fatEdges(new THREE.EdgesGeometry(g, 32).attributes.position.array), panel);
        }
    };
    mechanics(car).forEach(p => build(p.zone, p.dir, p.tones, false));
    build('DOOR_FL', V(.12, 0, -1.05), { paint: mirror(-1, car) }, true);
    build('DOOR_FR', V(.12, 0, 1.05), { paint: mirror(1, car) }, true);

    // ---------------------------------------------------------------- състояние
    const state = { mode: 'line', xray: false, explode: 0, target: 0, hover: null, focus: null, zones: new Set(options.zones ?? []) };

    function paint() {
        const ink = state.mode === 'line';
        for (const it of items) {
            const red = state.zones.has(it.zone), hot = state.hover === it.zone && !red, ghost = state.xray && it.panel && !red;
            const glass = it.tone === 'glass';
            it.mesh.material = red ? (ink ? mat.inkRed : mat.solidRed)
                : ghost ? mat.ghost
                : hot ? (ink ? mat.inkHover : mat.solidHover)
                : !ink ? mat.solid[it.tone]
                : glass ? mat.inkGlass : ['dark', 'rubber', 'seat'].includes(it.tone) ? mat.inkDark : mat.ink;
            it.line.material = red ? mat.lineRed : ghost ? mat.lineGhost : ink ? (it.panel ? mat.line : mat.lineSoft) : mat.lineSolid;
            it.line.visible = ink || red || ghost || it.panel;
            it.hull.material = red ? mat.hullRed : it.panel ? mat.hull : mat.hullSoft;
            it.hull.visible = (ink || red) && !ghost && !glass;
            // 0 - колата, 1 - проблемните части, 2 - посочване с мишката; 3, 4 и 5 - колата пред проблемните части (виж draw)
            it.group.traverse(o => { o.layers.set(red ? 1 : 0); });
            it.mesh.layers.enable(2);
            const clear = !red && (glass || ghost);
            if (!clear) it.mesh.layers.enable(3);
            if (!clear && !red) it.mesh.layers.enable(4);
            if (!red) { it.line.layers.enable(5); it.hull.layers.enable(5); }
            it.veil = !ink ? mat.veilSolid[it.tone] : it.mesh.material === mat.inkDark ? mat.veilDark : mat.veilInk;
            it.group.renderOrder = glass || ghost ? 2 : 1;
        }
        drawTags();
        wake();
    }

    /** Лявата и дясната заедно получават един етикет, иначе всяка част - своя. */
    function tagged() {
        const left = new Set([...state.zones].filter(z => labels[z] && items.some(i => i.zone === z))), tags = [];
        for (const g of options.together ?? []) {
            if (!g.zones.every(z => left.has(z))) continue;
            tags.push(g);
            g.zones.forEach(z => left.delete(z));
        }
        return [...tags, ...[...left].map(z => ({ label: labels[z], zones: [z] }))];
    }

    function drawTags() {
        tags.replaceChildren(...tagged().map(({ label, zones }) => {
            const el = Object.assign(document.createElement('div'), { className: 'car-tag' });
            el.append(Object.assign(document.createElement('span'), { textContent: label }));
            el.dataset.zones = zones;
            return el;
        }));
    }

    const anchor = V(0, 0, 0);
    function placeTags(w, h) {
        for (const el of tags.children) {
            const list = items.filter(i => el.dataset.zones.split(',').includes(i.zone));
            // най-близката до камерата от еднаквите части (напр. предните спирачки са две)
            let best = null, near = Infinity;
            for (const i of list) {
                const p = i.center.clone().add(i.group.position).add(root.position), d = p.distanceTo(camera.position);
                if (d < near - .02) { near = d; best = p; }
            }
            anchor.copy(best).project(camera);
            el.style.transform = `translate(${((anchor.x + 1) / 2 * w).toFixed(1)}px, ${((1 - anchor.y) / 2 * h).toFixed(1)}px)`;
        }
    }

    // ---------------------------------------------------------------- рисуване само при промяна
    let width = 1, height = 1, frame = 0, quietFrames = 0;
    const middle = (car.nose + car.tail) / 2, centre = car.height * .38, eye = options.eye ? V(...options.eye) : V(6.1, 2.5, 5.6);
    let flight = null;

    function pass(layer) { camera.layers.set(layer); renderer.render(scene, camera); }
    /**
     * Проблемните части се виждат през каросерията, но стоят на мястото си: над тях се рисуват още веднъж
     * само линиите и лек воал от всичко, което е пред тях. В разглобена кола нищо не ги закрива.
     */
    function draw() {
        renderer.clear();
        pass(0);
        if (!state.zones.size) return;
        const inside = state.explode < .25;
        if (inside) renderer.clearDepth();
        pass(1);
        if (!inside) return;
        renderer.clearDepth();
        scene.overrideMaterial = mat.depth;
        pass(3);
        scene.overrideMaterial = null;
        const shown = items.map(i => i.mesh.material);
        for (const it of items) if (!state.zones.has(it.zone)) it.mesh.material = it.veil;
        pass(4);
        items.forEach((it, i) => { it.mesh.material = shown[i]; });
        pass(5);
    }

    // най-много едно чакащо рисуване: controls.update() вика wake() и по средата на tick()
    function next() { if (!frame) frame = requestAnimationFrame(tick); }
    function wake() { quietFrames = 0; next(); }

    /** На слабо устройство се рисува с по-малко пиксели, за да върви въртенето гладко. */
    let last = 0, slow = 0;
    function keepSmooth(now) {
        const gap = now - last;
        last = now;
        if (gap > 250 || renderer.getPixelRatio() <= 1) return;     // първи кадър след пауза
        slow = gap > 28 ? slow + 1 : Math.max(0, slow - 1);
        if (slow > 15) renderer.setPixelRatio(1);
    }

    function tick(now) {
        frame = 0;
        if (now) keepSmooth(now);
        const step = (state.target - state.explode) * (calm ? 1 : .11);
        if (Math.abs(step) > 1e-4) { state.explode += step; quietFrames = 0; } else state.explode = state.target;
        for (const it of items) it.group.position.copy(it.dir).multiplyScalar(state.explode);
        root.position.y = state.explode * .42;
        shadow.material.opacity = 1 - state.explode * .45;
        if (flight) {
            const k = calm ? 1 : .12;
            controls.target.lerp(flight.target, k);
            camera.position.lerp(flight.eye, k);
            if (camera.position.distanceTo(flight.eye) < .01) flight = null;
            quietFrames = 0;
        }
        if (controls.update()) quietFrames = 0;
        draw();
        camera.updateMatrixWorld();
        placeTags(width, height);
        if (controls.autoRotate || quietFrames++ < 3) next();
    }

    function fit() {
        width = host.clientWidth || 1;
        height = host.clientHeight || 1;
        renderer.setSize(width, height);
        camera.aspect = width / height;
        camera.updateProjectionMatrix();
        for (const m of Object.values(mat)) {
            if (m.isLineMaterial) m.resolution.set(width, height);
            if (m.uniforms?.uSize) m.uniforms.uSize.value.set(width, height);
        }
        wake();
    }
    /** Разстояние, от което цялата кола се побира - и когато е разглобена. */
    function reach() {
        const size = (car.nose - car.tail) / 2 + .37 + state.target * 1.15, half = Math.tan(camera.fov / 2 * Math.PI / 180);
        return Math.max(size / (half * camera.aspect), (car.height * .84 + state.target * .75) / half) * 1.07;
    }
    function home() {
        controls.autoRotate = false;
        const y = centre + state.target * .5;
        flight = { target: V(middle, y, 0), eye: eye.clone().normalize().multiplyScalar(reach()).add(V(middle, y - .1, 0)) };
        wake();
    }

    scene.traverse(o => { if (o.isLight) { o.layers.enable(1); o.layers.enable(4); } });
    new ResizeObserver(() => { fit(); if (!state.touched) { home(); camera.position.copy(flight.eye); controls.target.copy(flight.target); } }).observe(host);
    fit();
    home();
    camera.position.copy(flight.eye);
    controls.target.copy(flight.target);
    controls.autoRotateSpeed = .9;
    controls.addEventListener('change', wake);
    controls.addEventListener('start', () => { state.touched = true; controls.autoRotate = false; flight = null; });

    // ---------------------------------------------------------------- посочване
    const ray = new THREE.Raycaster();
    ray.layers.set(2);
    const targets = items.map(i => i.mesh);
    function zoneAt(e) {
        const r = renderer.domElement.getBoundingClientRect();
        ray.setFromCamera(new THREE.Vector2((e.clientX - r.left) / r.width * 2 - 1, 1 - (e.clientY - r.top) / r.height * 2), camera);
        const hits = ray.intersectObjects(targets, false);
        const red = state.explode < .25 && hits.find(h => state.zones.has(h.object.userData.zone));
        const hit = red || (state.xray ? hits.find(h => !items[targets.indexOf(h.object)].panel) : null) || hits[0];
        return hit ? hit.object.userData.zone : null;
    }
    let down = null;
    renderer.domElement.addEventListener('pointerdown', e => { down = [e.clientX, e.clientY]; });
    renderer.domElement.addEventListener('pointerup', e => {
        if (!down || Math.hypot(e.clientX - down[0], e.clientY - down[1]) > 6) return;
        const z = zoneAt(e);
        if (z && labels[z]) options.onPick?.(z);
    });
    renderer.domElement.addEventListener('pointermove', e => {
        if (e.buttons || e.pointerType === 'touch') return;
        const z = zoneAt(e);
        api.hover(z && labels[z] ? z : null);
    });
    renderer.domElement.addEventListener('pointerleave', () => api.hover(null));

    const api = {
        setZones(z) { state.zones = new Set(z); paint(); },
        setMode(m) { state.mode = m; paint(); },
        setXray(x) { state.xray = x; paint(); },
        explode(v) { state.target = v; if (!state.touched) home(); wake(); },
        hover(z) {
            if (state.hover === z) return;
            state.hover = z;
            renderer.domElement.style.cursor = z ? 'pointer' : 'grab';
            options.onHover?.(z);
            paint();
        },
        turn(angle) {
            state.touched = true;
            const offset = camera.position.clone().sub(controls.target).applyAxisAngle(V(0, 1, 0), angle);
            flight = { target: controls.target.clone(), eye: controls.target.clone().add(offset) };
            wake();
        },
        zoom(k) {
            state.touched = true;
            const offset = camera.position.clone().sub(controls.target);
            offset.setLength(Math.min(controls.maxDistance, Math.max(controls.minDistance, offset.length() * k)));
            flight = { target: controls.target.clone(), eye: controls.target.clone().add(offset) };
            wake();
        },
        reset() { state.touched = false; home(); },
        snapshot(w, h) {                                  // за картинките в документацията
            renderer.setSize(w, h, false);
            camera.aspect = w / h;
            camera.updateProjectionMatrix();
            tick();
            const url = renderer.domElement.toDataURL('image/webp', .9);
            fit();
            return url;
        },
    };
    paint();
    controls.autoRotate = !!options.spin && !calm;
    return api;
}

function shadowTexture() {
    const c = document.createElement('canvas');
    c.width = c.height = 256;
    const g = c.getContext('2d'), r = g.createRadialGradient(128, 128, 20, 128, 128, 126);
    r.addColorStop(0, 'rgba(120, 122, 200, .34)');
    r.addColorStop(.6, 'rgba(120, 122, 200, .16)');
    r.addColorStop(1, 'rgba(120, 122, 200, 0)');
    g.fillStyle = r;
    g.fillRect(0, 0, 256, 256);
    return new THREE.CanvasTexture(c);
}
