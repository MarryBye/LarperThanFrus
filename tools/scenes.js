// Grows the hand-made places of tools/scenes/*.txt: whole blocks of rooms, yards and streets are added round them.
// Everything is checked by a walk from the entrance. Writes src/main/resources/assets/wodtabletop/scenes, returns locks of the new doors.
const fs = require('fs'), path = require('path'), root = path.join(__dirname, '..'), OUT = path.join(root, 'src/main/resources/assets/wodtabletop/scenes');
const SOLID = {};
for (const q of [...fs.readFileSync(path.join(root, 'src/main/java/com/larper/wod/game/Scene.java'), 'utf8').matchAll(/"([a-z]+ [.\d]+ [.\d]+ [.\d]+(?:,[a-z0-9]+ [.\d]+ [.\d]+ [.\d]+)*),?"/g)]) for (const s of q[1].split(',')) { const p = s.split(' '); SOLID[p[0]] = p.slice(1).map(Number); }
const FLAT = { painting: [.6, .1, 0], pane: [.6, .1, 0], panelit: [.6, .1, 0], litter: [.7, .6, 0], mud: [1, .8, 0], tuft: [.2, .2, 0], grate: [.5, .5, 0], puddle: [1.1, 1, 0], rug: [1.3, .9, 0], candles: [.4, .2, 0], plant: [.3, .3, 1], bush: [.6, .6, 0], graffiti: [.8, .1, 0], pipes: [1, .2, 0], barstool: [.2, .2, .7] };

// kind of a room: floor, what stands along the walls, what stands in the middle, colour of the lamp, what a container is called
const K = {
  office: ['carpet', 'desk cabinet shelf plant painting safe desk cabinet', 'table', '.9 .7 .4', 'cabinet|Шкаф с папками'],
  lobby: ['tile', 'couch plant vending bench painting phonebooth couch', 'rug pillar', '.9 .75 .5', 'cabinet|Стойка с ключами'],
  bedroom: ['carpet', 'bed wardrobe mirror tv bed painting desk', 'rug', '.9 .55 .35', 'crate|Чемодан под кроватью'],
  bath: ['tile', 'toilet sink toilet mirror locker', '', '.6 .8 .8', 'cabinet|Аптечка'],
  lounge: ['carpet', 'couch tv plant piano couch painting shelf', 'table rug', '.9 .4 .3', 'cabinet|Бар'],
  diner: ['tile', 'counter vending tv plant fridge couch', 'table table barstool', '.9 .8 .5', 'fridge|Холодильник'],
  kitchen: ['tile', 'stove fridge sink counter shelf stove', 'counter', '.8 .8 .7', 'fridge|Морозильник'],
  shop: ['tile', 'shelf counter shelf fridge shelf vending', 'shelf shelf', '.8 .9 .8', 'crate|Коробка под прилавком'],
  storage: ['concrete', 'crate shelf barrel pallet crate locker trash', 'crate pallet', '.6 .6 .5', 'crate|Нераспечатанный ящик'],
  garage: ['concrete', 'workbench tires locker barrel shelf generator', 'car', '.7 .7 .6', 'crate|Ящик с инструментом'],
  workshop: ['concrete', 'workbench shelf barrel generator workbench locker', 'workbench', '.9 .6 .3', 'crate|Верстак с двойным дном'],
  boiler: ['metal', 'boiler pipes barrel generator pipes boiler', '', '1 .4 .15', 'barrel|Бочка с золой'],
  laundry: ['tile', 'washer washer sink shelf washer', 'bench', '.7 .8 .9', 'crate|Корзина с чужим бельём'],
  ward: ['tile', 'gurney drip cabinet gurney sink monitor', 'gurney', '.6 .9 .8', 'cabinet|Шкаф с препаратами'],
  lab: ['tile', 'desk monitor cabinet fridge server sink', 'optable', '.5 .9 .7', 'fridge|Холодильник с пробами'],
  surgery: ['tile', 'cabinet monitor drip sink cabinet', 'optable optable', '.8 1 1', 'cabinet|Стерильный шкаф'],
  server: ['concrete', 'server server monitor server pipes', 'server', '.2 .8 .4', 'cabinet|Щит связи'],
  archive: ['planks', 'shelf cabinet shelf cabinet shelf', 'shelf shelf', '.7 .6 .4', 'cabinet|Ящик картотеки'],
  bunk: ['concrete', 'bed locker bed locker table', 'table', '.6 .6 .5', 'crate|Сундук у койки'],
  armory: ['metal', 'locker shelf crate locker workbench', 'crate', '.7 .7 .8', 'crate|Оружейный ящик'],
  cell: ['concrete', 'bed toilet cage graffiti', '', '.4 .5 .5', 'crate|Тюремный матрас'],
  chapel: ['stone', 'statue candles altar cross candles', 'pew pew pew', '.9 .6 .3', 'crate|Ящик для пожертвований'],
  crypt: ['stone', 'coffin statue candles coffin rubble', 'sarcophagus', '.7 .4 .25', 'coffin|Незакрытый гроб'],
  cave: ['gravel', 'rubble barrel rubble trash pipes', 'rubble', '.4 .6 .4', 'crate|Гнездо из тряпья'],
  cellar: ['stone', 'winerack barrel crate winerack shelf', 'barrel', '.8 .5 .2', 'crate|Ящик вина'],
  dressing: ['planks', 'mirror wardrobe couch mirror wardrobe', 'rug', '1 .7 .5', 'crate|Сундук с костюмами'],
  props: ['planks', 'crate statue mannequin wardrobe filmcam mannequin', 'mannequin softbox', '.8 .7 .5', 'crate|Реквизит'],
  gallery: ['carpet', 'painting statue painting plant statue painting', 'statue rug', '.9 .7 .45', 'cabinet|Витрина'],
  salon: ['carpet', 'couch piano painting shelf candles couch plant', 'rug table', '.9 .45 .3', 'cabinet|Буфет'],
  library: ['planks', 'shelf shelf desk shelf painting shelf', 'table rug', '.9 .6 .3', 'shelf|Книга с вырезанной серединой'],
  waiting: ['tile', 'bench vending bench plant bench tv', 'bench bench', '.7 .8 .9', 'crate|Забытая сумка'],
  bar: ['planks', 'counter speaker couch vending tv couch', 'table table barstool', '.9 .3 .4', 'fridge|Холодильник за стойкой'],
};
const LOCK = { server: 2, armory: 3, archive: 2, surgery: 2 };
let L, W, D, rnd, name, h, solid, taken, doors, rooms, locks = {}, nObj, nDoor, nGrp;
const f2 = v => String(+v.toFixed(2)), r = (a, b) => a + rnd() * (b - a), pick = l => l[Math.floor(rnd() * l.length)], out = (...a) => L.push(a.map(v => typeof v === 'number' ? f2(v) : v).join(' '));
const seedOf = s => { let a = 7; for (const c of s) a = a * 31 + c.charCodeAt(0) | 0; return () => { a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; };
const dims = (type, rot) => { const s = SOLID[type] || FLAT[type] || [.5, .4, 0], a = rot * Math.PI / 180, c = Math.abs(Math.cos(a)), n = Math.abs(Math.sin(a)); return [s[0] * c + s[1] * n, s[0] * n + s[1] * c]; };
const free = (x, z, hw, hd, gap = 0) => taken.every(t => Math.abs(t[0] - x) >= t[2] + hw + gap || Math.abs(t[1] - z) >= t[3] + hd + gap);
const put = (type, x, z, rot, extra = '') => { const [a, b] = dims(type, rot); taken.push([x, z, a, b]); out('prop', type, x, z, rot, extra); };
const floor = (tex, x0, z0, x1, z1, y = 0) => out('floor', tex, x0, z0, x1, z1, y);
const lamp = (x, y, z, col, rad = 7, fl = 0) => out('light', x, y, z, col, rad, fl);

/** A straight wall with openings: gaps are [centre, width]. */
function wall(tex, x0, z0, x1, z1, high, y, gaps = []) {
  const ax = Math.abs(x1 - x0) > Math.abs(z1 - z0); let p = ax ? Math.min(x0, x1) : Math.min(z0, z1); const e = ax ? Math.max(x0, x1) : Math.max(z0, z1);
  for (const [c, w] of [...gaps].sort((a, b) => a[0] - b[0]).concat([[e + 1e-3, 0]])) { const to = Math.min(e, c - w / 2); if (to - p > .1) ax ? out('wall', tex, p, z0, to, z0, high, y) : out('wall', tex, x0, p, x0, to, high, y); p = c + w / 2; }
}
/** An opening in a wall or a low box that is already there. */
function cut(x, z, w = 1.5) {
  for (let i = 0; i < L.length; i++) { const a = L[i].split(/\s+/); if (a[0] !== 'wall' && a[0] !== 'box') continue; const box = a[0] === 'box', [x0, z0, x1, z1] = a.slice(2, 6).map(Number), ax = Math.abs(x1 - x0) > Math.abs(z1 - z0);
    if (ax ? !(z >= Math.min(z0, z1) - .05 && z <= Math.max(z0, z1) + .05 && x - w / 2 > Math.min(x0, x1) && x + w / 2 < Math.max(x0, x1)) : !(x >= Math.min(x0, x1) - .05 && x <= Math.max(x0, x1) + .05 && z - w / 2 > Math.min(z0, z1) && z + w / 2 < Math.max(z0, z1))) continue;
    const rest = a.slice(6).join(' '), lo = ax ? Math.min(x0, x1) : Math.min(z0, z1), hi = ax ? Math.max(x0, x1) : Math.max(z0, z1), m = ax ? x : z, k = (p, q) => ax ? [a[0], a[1], f2(p), z0, f2(q), z1, rest].join(' ') : [a[0], a[1], x0, f2(p), x1, f2(q), rest].join(' ');
    L.splice(i, 1, k(lo, m - w / 2), k(m + w / 2, hi)); return; }
  throw new Error(name + ': nothing to cut at ' + x + ' ' + z);
}
function door(x, z, ax, tex, label, lock) { const id = 'd_' + name + ++nDoor; out('door', id, tex, x, z, ax, '| ' + label); if (lock) locks[id] = { lock: String(lock), look: 'Заперто. Замок чистят чаще, чем пол.' }; taken.push([x, z, ax === 'x' ? .9 : 1.3, ax === 'x' ? 1.3 : .9]); }
/** A passage between two places: straight, with walls on both sides. */
function hall(x0, z0, x1, z1, tex, wt, y, w = 2.4, high = 3) { const ax = Math.abs(x1 - x0) > Math.abs(z1 - z0); if (ax) { floor(tex, x0, z0 - w / 2, x1, z0 + w / 2, y); for (const s of [-1, 1]) wall(wt, x0, z0 + s * w / 2, x1, z0 + s * w / 2, high, y); } else { floor(tex, x0 - w / 2, z0, x0 + w / 2, z1, y); for (const s of [-1, 1]) wall(wt, x0 + s * w / 2, z0, x0 + s * w / 2, z1, high, y); } }

function fill(kind, x0, z0, x1, z1, y, rich = 1) {
  const k = K[kind], along = k[1].split(' '), spots = []; let n = 0;
  for (const [side, rot] of [['n', 0], ['s', 180], ['w', 90], ['e', -90]]) { const ax = side === 'n' || side === 's', len = ax ? x1 - x0 : z1 - z0; for (let p = r(.5, .9); p < len - .5;) { const type = along[n++ % along.length], [hw, hd] = dims(type, rot), half = ax ? hw : hd, deep = ax ? hd : hw; p += half; if (p + half > len - .25) break;
      const x = ax ? x0 + p : side === 'w' ? x0 + deep + .22 : x1 - deep - .22, z = ax ? side === 'n' ? z0 + deep + .22 : z1 - deep - .22 : z0 + p;
      if (free(x, z, hw, hd, .02) && rnd() < .86) { put(type, x, z, rot); spots.push([x, z]); } p += half + r(.15, .9) / rich; } }
  for (const type of k[2].split(' ').filter(Boolean)) for (let i = 0; i < 30; i++) { const rot = pick([0, 90]), [hw, hd] = dims(type, rot), x = r(x0 + 1.6 + hw, x1 - 1.6 - hw), z = r(z0 + 1.6 + hd, z1 - 1.6 - hd); if (x0 + 1.6 + hw > x1 - 1.6 - hw || z0 + 1.6 + hd > z1 - 1.6 - hd) break; if (free(x, z, hw, hd, FLAT[type] ? .1 : 1.25)) { put(type, x, z, rot); break; } }
  lamp((x0 + x1) / 2, y + 2.7, (z0 + z1) / 2, k[3], Math.max(5, Math.min(9, Math.hypot(x1 - x0, z1 - z0) * .62)), rnd() < .2 ? 1 : 0);
}
/** Something to search, by a wall where there is room. */
function container(kind, x0, z0, x1, z1) { const [type, label] = K[kind][4].split('|'); for (let i = 0; i < 80; i++) { const side = Math.floor(rnd() * 4), rot = [0, 180, 90, -90][side], [hw, hd] = dims(type, rot), x = side === 2 ? x0 + hw + .22 : side === 3 ? x1 - hw - .22 : r(x0 + hw + .3, x1 - hw - .3), z = side === 0 ? z0 + hd + .22 : side === 1 ? z1 - hd - .22 : r(z0 + hd + .3, z1 - hd - .3); if (!free(x, z, hw, hd, .15)) continue; taken.push([x, z, hw, hd]); out('obj', 's_' + name + ++nObj, type, x, z, rot, '| ' + label); return; } }
/**
 * A house: a corridor with rooms on both sides. o.a rooms to the north (west), o.b to the south (east); "kind+2>guard*2!" is a room
 * with two witnesses, two guards and a lock. o.in: ways in, "w" "e" ends of the corridor, "a0" "b1" street doors of the rooms; "~" before it leaves an open arch.
 */
function block(o) {
  const { x0, z0, x1, z1 } = o, X = (o.ax || 'x') === 'x', y = o.y || 0, high = o.h || 3.4, ot = o.wall || 'brick', it = o.inner || 'plaster', cor = 2.6, tag = 'g' + ++nGrp, A = o.a || [], B = o.b || [], len = X ? x1 - x0 : z1 - z0, wide = X ? z1 - z0 : x1 - x0;
  const deep = A.length && B.length ? (wide - cor) / 2 : wide - cor, c0 = (X ? z0 : x0) + (A.length ? deep : 0), c1 = c0 + cor, at = X ? (u, v) => [x0 + u, v] : (u, v) => [v, z0 + u], out4 = (u0, v0, u1, v1) => X ? [x0 + u0, v0, x0 + u1, v1] : [v0, z0 + u0, v1, z0 + u1];
  const gapA = [], gapB = [], gapW = [], gapE = [], inA = [], inB = [], off = X ? x0 : z0, v0 = X ? z0 : x0, v1 = X ? z1 : x1, ways = o.in || ['w'], tex = o.door || 'wood';
  floor(o.cor || 'tile', ...out4(0, c0, len, c1), y);
  for (const q of ways) { const arch = q[0] === '~', s = arch ? q.slice(1) : q, gap = arch ? 2 : 1.5, mid = (c0 + c1) / 2; if (s === 'w' || s === 'e') { (s === 'w' ? gapW : gapE).push([mid, gap]); const p = at(s === 'w' ? 0 : len, mid); arch ? taken.push([p[0], p[1], 1.4, 1.4]) : door(p[0], p[1], X ? 'z' : 'x', o.gate || 'metal', o.label || 'Дверь'); }
    else { const l = s[0] === 'a' ? A : B, n = Math.max(1, l.length), m = s.match(/@(.+)/), u = m ? +m[1] - off : len * (parseInt(s.slice(1)) + .5) / n, v = s[0] === 'a' ? v0 : v1; (s[0] === 'a' ? gapA : gapB).push([off + u, gap]); const p = at(u, v); arch ? taken.push([p[0], p[1], 1.4, 1.4]) : door(p[0], p[1], X ? 'x' : 'z', o.gate || 'metal', o.label || 'Дверь'); } }
  for (const [l, side] of [[A, 'a'], [B, 'b']]) l.forEach((spec, i) => { const m = spec.match(/^([a-z]+)(?:\+(\d))?(?:>([a-z_]+)(?:\*(\d))?)?(!)?$/); if (!m || !K[m[1]]) throw new Error(name + ' room ' + spec);
    const kind = m[1], u0 = len * i / l.length, u1 = len * (i + 1) / l.length, ra = side === 'a' ? v0 : c1, rb = side === 'a' ? c0 : v1, R = out4(u0, ra, u1, rb), um = u0 + (u1 - u0) * r(.3, .7), v = side === 'a' ? c0 : c1, p = at(um, v), lock = m[5] ? LOCK[kind] || 2 : 0, arch = !lock && /lobby|diner|waiting|bar|lounge|gallery|cave|storage/.test(kind) && rnd() < .7;
    (side === 'a' ? inA : inB).push([off + um, arch ? 2 : 1.5]); floor(K[kind][0], ...R, y); arch ? taken.push([p[0], p[1], 1.3, 1.3]) : door(p[0], p[1], X ? 'x' : 'z', lock ? 'metal' : tex, NAME[kind] || 'Дверь', lock);
    if (i) { const through = !lock && !/!$/.test(l[i - 1]) && rnd() < .35, w = (ra + rb) / 2; if (through) { const q = at(u0, w); taken.push([q[0], q[1], 1.2, 1.2]); } wall(it, ...out4(u0, ra, u0, rb), high - .2, y, through ? [[w, 1.6]] : []); }
    rooms.push({ kind, R, y, spec: m, tag, cx: (R[0] + R[2]) / 2, cz: (R[1] + R[3]) / 2, door: at(um, (c0 + c1) / 2), lock }); });
  if (A.length) wall(it, ...out4(0, c0, len, c0), high - .2, y, inA); if (B.length) wall(it, ...out4(0, c1, len, c1), high - .2, y, inB);
  const skip = o.skip || ''; if (!skip.includes(X ? 'n' : 'w')) wall(ot, ...out4(0, v0, len, v0), high, y, gapA); if (!skip.includes(X ? 's' : 'e')) wall(ot, ...out4(0, v1, len, v1), high, y, gapB); if (!skip.includes(X ? 'w' : 'n')) wall(ot, ...out4(0, v0, 0, v1), high, y, gapW); if (!skip.includes(X ? 'e' : 's')) wall(ot, ...out4(len, v0, len, v1), high, y, gapE);
  for (let u = 4; u < len - 1; u += 8) { const p = at(u, (c0 + c1) / 2); lamp(p[0], y + 2.6, p[1], '.7 .65 .5', 5.5, rnd() < .25 ? 1 : 0); }
  for (const q of rooms.filter(q => q.tag === tag)) { const [a, b, c, d] = q.R; fill(q.kind, a, b, c, d, y, o.rich); if (rnd() < (o.loot || .5)) container(q.kind, a, b, c, d); if (q.spec[2]) out('civs', q.spec[2], a + .8, b + .8, c - .8, d - .8);
    if (q.spec[3]) for (let i = 0; i < +(q.spec[4] || 1); i++) out('foe', (o.group || tag) + '', q.spec[3], q.cx + i * .9, q.cz, i * 90, q.door[0], q.door[1]); }
}
const NAME = { office: 'Кабинет', lobby: 'Холл', bedroom: 'Спальня', bath: 'Уборная', lounge: 'Гостиная', diner: 'Закусочная', kitchen: 'Кухня', shop: 'Лавка', storage: 'Склад', garage: 'Гараж', workshop: 'Мастерская', boiler: 'Котельная', laundry: 'Прачечная', ward: 'Палата', lab: 'Лаборатория', surgery: 'Операционная', server: 'Серверная', archive: 'Архив', bunk: 'Казарма', armory: 'Оружейная', cell: 'Камера', chapel: 'Молельня', crypt: 'Усыпальница', cave: 'Нора', cellar: 'Погреб', dressing: 'Гримёрная', props: 'Реквизиторская', gallery: 'Галерея', salon: 'Салон', library: 'Библиотека', waiting: 'Зал ожидания', bar: 'Бар' };
/** Things strewn over open ground. */
function yard(x0, z0, x1, z1, n, types, gap = 1.3) { const l = types.split(' '); for (let i = 0, k = 0; i < n * 30 && k < n; i++) { const type = l[k % l.length], rot = pick([0, 90, 180, 270]) + r(-8, 8), [hw, hd] = dims(type, rot), x = r(x0 + hw, x1 - hw), z = r(z0 + hd, z1 - hd); if (free(x, z, hw, hd, gap)) { put(type, x, z, rot); if (type === 'lamp') lamp(x, 3.6, z, '.8 .6 .35', 6.5, rnd() < .3 ? 1 : 0); if (type === 'pyre') lamp(x, 1.5, z, '1.5 .6 .2', 6, 1); k++; } } }
const street = (z0, z1, step = 13, from = 0, to = W) => { for (let x = from + 5; x < to - 2; x += step) { if (free(x, z0, .3, .3, .5)) { put('lamp', x, z0, 0); lamp(x, 3.6, z0, '.8 .6 .35', 6.5, rnd() < .25 ? 1 : 0); } } };
const foe = (g, type, x, z, px, pz) => out('foe', g, type, x, z, 0, px, pz), civs = (n, x0, z0, x1, z1) => out('civs', n, x0, z0, x1, z1);

/** Seats round the tables and the desks: light enough for anybody to throw. A list of random numbers of its own keeps the rest of the place as it was. */
function chairs() {
  const own = seedOf(id0() + 'chairs'), was = rnd; rnd = own;
  for (const l of [...L]) { const a = l.split(' |')[0].split(/\s+/), n = a.map(Number); if (a[0] !== 'prop' || !/^(table|desk|workbench)$/.test(a[1])) continue;
    const [hw, hd] = dims(a[1], n[4] || 0), q = (n[4] || 0) * Math.PI / 180, sides = a[1] === 'table' ? [[1, 0, 90], [-1, 0, -90], [0, 1, 0], [0, -1, 180]] : [[Math.sin(q), Math.cos(q), (n[4] || 0)]];
    let k = a[1] === 'table' ? 2 : 1; for (const [sx, sz, rot] of sides.sort(() => own() - .5)) { if (!k) break; const x = n[2] + sx * (hw + .42), z = n[3] + sz * (hd + .42); if (free(x, z, .24, .24, .05) && roomy(x, z)) { put('chair', x, z, rot + r(-14, 14)); k--; } } }
  rnd = was;
}
/** No wall within reach of the seat, so that nobody is shut in by it. */
const roomy = (x, z) => L.every(l => { if (!/^(wall|box) /.test(l)) return true; const n = l.split(/\s+/).map(Number), x0 = Math.min(n[2], n[4]), x1 = Math.max(n[2], n[4]), z0 = Math.min(n[3], n[5]), z1 = Math.max(n[3], n[5]); return x < x0 - .45 || x > x1 + .45 || z < z0 - .45 || z > z1 + .45; });
const id0 = () => name;

/** What makes a street a street: cars of all kinds, windows, rubbish nobody has taken away, puddles, mud, grass in the cracks. Random numbers of its own, so that the rest stays as it was. */
function grit(own) {
  if (/womb|hearth|elysium|crypt/.test(name)) return; const was = rnd; rnd = seedOf(name + 'grit');
  const S = l => l.split(' |')[0].trim().split(/\s+/), floors = [], foes = [], walls = [];
  L.forEach((l, i) => { const a = S(l), n = a.map(Number); if (/^(floor|ramp)$/.test(a[0])) floors.push({ tex: a[1], x0: n[2], z0: n[3], x1: n[4], z1: n[5], y: n[6] || 0, lot: i >= own && (n[4] - n[2]) * (n[5] - n[3]) > 150 }); if (a[0] === 'foe') { foes.push([n[3], n[4]]); if (a.length > 7) foes.push([n[6], n[7]]); } if (a[0] === 'spawn') foes.push([n[1], n[2]], [n[1], n[2]]); if (a[0] === 'wall') walls.push({ tex: a[1], x0: Math.min(n[2], n[4]), z0: Math.min(n[3], n[5]), x1: Math.max(n[2], n[4]), z1: Math.max(n[3], n[5]), h: n[6], y: n[7] || 0 }); });
  const at = (x, z) => { let f; for (const q of floors) if (x > q.x0 && x < q.x1 && z > q.z0 && z < q.z1) f = q; return f; }, open = (x, z) => { const f = at(x, z); return f && (/asphalt|sidewalk|dirt|grass|gravel|planks/.test(f.tex) && !(f.tex === 'planks' && name !== 'pier' && name !== 'clinic') || f.tex === 'concrete' && f.lot) ? f : null; };
  const clear = (x, z, d) => foes.every(f => Math.hypot(f[0] - x, f[1] - z) > d);
  // the red car is the car of the party and of nobody else
  L.forEach((l, i) => { if (/^prop car /.test(l)) L[i] = l.replace('prop car ', 'prop ' + (name === 'den' || /forest|refuge|aurora/.test(name) ? pick(['sedan', 'jeep', 'jeep']) : pick(['sedan', 'sedan', 'sedan', 'jeep', 'jeep', 'taxi'])) + ' '); });
  // parked at the kerb
  const need = { club: 'truck van taxi sedan jeep', station: 'taxi taxi truck van sedan jeep', opera: 'taxi truck sedan sedan jeep', flat: 'van truck sedan jeep taxi', morgue: 'van truck van sedan', street: 'truck van taxi jeep', court: 'sedan taxi jeep van', pavilion: 'truck truck van sedan', pier: 'truck van jeep', clinic: 'truck van', den: 'truck van', bridge: 'truck taxi van sedan truck', refuge: 'van', forest: 'jeep', aurora: 'truck jeep' }[name];
  for (const type of (need || '').split(' ').filter(Boolean)) for (let i = 0; i < 260; i++) { const f = pick(floors); if (!/asphalt|dirt/.test(f.tex) && !f.lot || Math.min(f.x1 - f.x0, f.z1 - f.z0) < 6) continue; const ax = f.x1 - f.x0 > f.z1 - f.z0, rot = ax ? pick([90, 270]) : pick([0, 180]), [hw, hd] = dims(type, rot), side = rnd() < .5, x = ax ? r(f.x0 + hw + .5, f.x1 - hw - .5) : side ? f.x0 + hw + .35 : f.x1 - hw - .35, z = ax ? side ? f.z0 + hd + .35 : f.z1 - hd - .35 : r(f.z0 + hd + .5, f.z1 - hd - .5);
    if (at(x, z) !== f || [[-1, -1], [1, -1], [-1, 1], [1, 1]].some(([a, b]) => at(x + a * hw, z + b * hd) !== f) || !free(x, z, hw, hd, i < 150 ? 1.2 : .8) || !clear(x, z, 4 + Math.max(hw, hd)) || !walls.every(w => x + hw < w.x0 - .9 || x - hw > w.x1 + .9 || z + hd < w.z0 - .9 || z - hd > w.z1 + .9)) continue; put(type, x, z, rot + r(-2, 2)); break; }
  // windows to the street: some dark, behind some there is still somebody awake
  let n = 0; for (const w of walls) { if (!/brick|concrete|stone|gothic|plaster/.test(w.tex) || w.h < 3 || w.y !== 0) continue; const ax = w.x1 - w.x0 > w.z1 - w.z0, len = ax ? w.x1 - w.x0 : w.z1 - w.z0; for (let p = 1.5; p < len - 1.1; p += r(2.7, 4.6)) { const x = ax ? w.x0 + p : w.x0, z = ax ? w.z0 : w.z0 + p, o = s => ax ? [x, z + s] : [x + s, z], a = open(...o(-.9)), b = open(...o(.9)); if (!a === !b || !at(...o(a ? .9 : -.9)) || (a || b).y !== 0) continue; const s = a ? -1 : 1, q = o(s * .17); if (L.some(l => /^(door|exit) /.test(l) && Math.hypot(+S(l)[3] - x, +S(l)[4] - z) < 1.9) || L.some(l => /^prop (sign_|pane)/.test(l) && Math.hypot(+S(l)[2] - x, +S(l)[3] - z) < 2.1) || n > 44) continue; n++; out('prop', rnd() < .5 ? 'panelit' : 'pane', q[0], q[1], ax ? s < 0 ? 180 : 0 : s < 0 ? -90 : 90, 1, 1.05); } }
  // what lies about: solid things keep out of the way, flat ones do not mind
  const area = floors.filter(f => open((f.x0 + f.x1) / 2, (f.z0 + f.z1) / 2)).reduce((s, f) => s + (f.x1 - f.x0) * (f.z1 - f.z0), 0), wild = /forest|refuge/.test(name), flat = [];
  const strew = (types, count, gap, ok, solid) => { const l = types.split(' '); for (let i = 0, k = 0; i < count * 40 && k < count; i++) { const type = l[k % l.length], x = r(1, W - 1), z = r(1, D - 1), f = open(x, z), [hw, hd] = dims(type, 0); if (!f || !ok(f, x, z) || flat.some(q => Math.hypot(q[0] - x, q[1] - z) < gap) || !free(x, z, solid ? hw : .1, solid ? hd : .1, solid ? .9 : .1) || solid && (!clear(x, z, 2.5) || !roomy(x, z))) continue; if (solid) put(type, x, z, r(0, 360)); else out('prop', type, x, z, r(0, 360), .75 + rnd() * .7); flat.push([x, z]); k++; } };
  const edge = (f, x, z) => Math.min(x - f.x0, f.x1 - x, z - f.z0, f.z1 - z) < .55 || walls.some(w => x > w.x0 - .8 && x < w.x1 + .8 && z > w.z0 - .8 && z < w.z1 + .8), m = Math.min(3.6, area / 1000), hard = f => /asphalt|sidewalk|concrete|planks/.test(f.tex);
  if (!wild) { strew('tipped trash tipped', Math.round(1.5 + m * 1.2), 6, hard, true); strew('bin', Math.round(m * 1.6), 9, f => f.tex === 'sidewalk', true); strew('grate', Math.round(m * 1.3), 9, f => f.tex === 'asphalt'); strew('litter', Math.round(3 + m * 7), 2, hard); }
  strew('mud', Math.round(2 + m * (wild ? 6 : 4)), 3, f => f.tex !== 'planks'); strew('tuft', Math.round(4 + m * 9), 1, (f, x, z) => wild ? /dirt|grass/.test(f.tex) : f.tex !== 'planks' && edge(f, x, z)); if (!/metro|morgue/.test(name)) strew('puddle', Math.round(2 + m * 4), 3.4, f => f.tex !== 'planks' && f.tex !== 'grass');
  rnd = was;
}

function scene(id, w, d, grow, base) {
  name = id; W = w; D = d; rnd = seedOf(id); nObj = 0; nDoor = 0; nGrp = 0; taken = []; rooms = [];
  L = (base || fs.readFileSync(path.join(__dirname, 'scenes', id + '.txt'), 'utf8')).replace(/\r/g, '').split('\n').filter(Boolean).map(l => l.startsWith('size ') ? `size ${w} ${d}` : l);
  for (const l of L) { const a = l.split(' |')[0].split(/\s+/), m = l.match(/^obj s_[a-z]+(\d+)/); if (m) nObj = Math.max(nObj, +m[1]); if (a[0] === 'prop') { const [p, q] = dims(a[1], +(a[4] || 0)); taken.push([+a[2], +a[3], p, q]); } if (/^(obj|npc|stash|exit|trap)$/.test(a[0])) { const [p, q] = dims(a[2], +(a[5] || 0)); taken.push([+a[3], +a[4], Math.max(p, .8), Math.max(q, .8)]); } if (a[0] === 'alt') taken.push([+a[2], +a[3], .8, .8]); if (a[0] === 'door') taken.push([+a[3], +a[4], 1.3, 1.3]); if (a[0] === 'spawn') taken.push([+a[1], +a[2], 2.5, 2.5]); if (a[0] === 'box') taken.push([(+a[2] + +a[4]) / 2, (+a[3] + +a[5]) / 2, Math.abs(a[4] - a[2]) / 2, Math.abs(a[5] - a[3]) / 2]); if (a[0] === 'wall') taken.push([(+a[2] + +a[4]) / 2, (+a[3] + +a[5]) / 2, Math.abs(a[4] - a[2]) / 2 + .2, Math.abs(a[5] - a[3]) / 2 + .2]); }
  const own = L.length; grow(); chairs(); grit(own); check(); const to = path.join(OUT, id + '.txt'), text = L.join('\n') + '\n'; if (!fs.existsSync(to) || fs.readFileSync(to, 'utf8') !== text) fs.writeFileSync(to, text); // a running game may hold the file
}
/** The same grid as in Scene.java, all doors open: whatever is in the place has to be reached on foot. */
function check() {
  const C = .5, gw = W * 2, gd = D * 2, hh = new Float32Array(gw * gd).fill(NaN), sol = new Uint8Array(gw * gd), gate = new Uint8Array(gw * gd); let sx, sz; const want = [];
  const each = (fn) => { for (let z = 0; z < gd; z++) for (let x = 0; x < gw; x++) fn((x + .5) * C, (z + .5) * C, z * gw + x); };
  const box = (x0, z0, x1, z1, m = .25) => each((x, z, c) => { if (x > x0 - m && x < x1 + m && z > z0 - m && z < z1 + m) sol[c] = 1; });
  const lines = L.map(l => l.split(' |')[0].trim().split(/\s+/)); let open = [];
  for (const a of lines) { const n = a.map(Number);
    if (a[0] === 'spawn') { sx = n[1]; sz = n[2]; } if (a[0] === 'floor' || a[0] === 'ramp') each((x, z, c) => { if (x >= n[2] && x <= n[4] && z >= n[3] && z <= n[5]) hh[c] = a[0] === 'floor' ? n[6] || 0 : n[6] + (n[7] - n[6]) * (a[8] === 'x' ? (x - n[2]) / (n[4] - n[2]) : (z - n[3]) / (n[5] - n[3])); });
    if (a[0] === 'wall') { const ax = Math.abs(n[4] - n[2]) > Math.abs(n[5] - n[3]); box(Math.min(n[2], n[4]) - (ax ? 0 : .15), Math.min(n[3], n[5]) - (ax ? .15 : 0), Math.max(n[2], n[4]) + (ax ? 0 : .15), Math.max(n[3], n[5]) + (ax ? .15 : 0)); } if (a[0] === 'box') box(n[2], n[3], n[4], n[5]);
    const solidAt = (t, x, z, rot) => { const s = SOLID[t]; if (!s) return; const q = rot * Math.PI / 180, c = Math.cos(q), i = Math.sin(q); each((X, Z, k) => { const dx = X - x, dz = Z - z; if (Math.abs(dx * c - dz * i) < s[0] + .2 && Math.abs(dx * i + dz * c) < s[1] + .2) sol[k] = 1; }); };
    if (a[0] === 'prop') solidAt(a[1], n[2], n[3], n[4] || 0); if (/^(obj|npc|stash|exit|trap)$/.test(a[0])) { solidAt(a[2], n[3], n[4], n[5] || 0); want.push([a[1], n[3], n[4], a[0] === 'npc' ? 1.6 : 2.2]); } if (a[0] === 'foe') { want.push([a[1] + ' ' + a[2], n[3], n[4], 2.5]); if (a.length > 7) want.push([a[1] + ' round', n[6], n[7], 2.5]); } if (a[0] === 'alt') want.push(['alt ' + a[1], n[2], n[3], 2.2]); if (a[0] === 'door') open.push([n[3], n[4], a[5] === 'x']); }
  for (const [x, z, ax] of open) each((X, Z, c) => { if (Math.abs(X - x) < (ax ? .55 : .45) && Math.abs(Z - z) < (ax ? .45 : .55)) sol[c] = 0; });
  const seen = new Uint8Array(gw * gd), q = [Math.floor(sz * 2) * gw + Math.floor(sx * 2)]; seen[q[0]] = 1; let area = 0;
  while (q.length) { const c = q.pop(); area++; for (const e of [c + 1, c - 1, c + gw, c - gw]) if (e >= 0 && e < seen.length && !seen[e] && !sol[e] && !Number.isNaN(hh[e]) && Math.abs(hh[e] - hh[c]) < .7) { seen[e] = 1; q.push(e); } }
  for (const m of rooms) want.push(['room ' + m.kind, m.cx, m.cz, 2.6]);
  const bad = want.filter(([, x, z, d]) => { for (let i = -d; i <= d; i += .25) for (let k = -d; k <= d; k += .25) { const X = Math.floor((x + i) * 2), Z = Math.floor((z + k) * 2); if (i * i + k * k <= d * d && X >= 0 && Z >= 0 && X < gw && Z < gd && seen[Z * gw + X]) return false; } return !/fold|firstborn|seam/.test(''); });
  const lost = bad.filter(b => !/womb_|firstborn/.test(b[0]) || name !== 'womb'); if (lost.length) console.log('SCENE ' + name + ' out of reach: ' + lost.map(b => b[0] + ' ' + f2(b[1]) + ',' + f2(b[2])).join('; ')); check.bad = (check.bad || 0) + lost.length;
  const o = fs.existsSync(path.join(__dirname, 'scenes', name + '.txt')) && fs.readFileSync(path.join(__dirname, 'scenes', name + '.txt'), 'utf8').match(/size (\d+) (\d+)/), cnt = k => L.filter(l => l.startsWith(k + ' ')).length;
  if (process.env.SCENES) console.log(name.padEnd(9), W + 'x' + D, o ? 'x' + (W * D / o[1] / o[2]).toFixed(2) : 'new', 'walkable', Math.round(area / 4), 'rooms', rooms.length, 'props', cnt('prop'), 'foes', cnt('foe'), 'civs', L.filter(l => l.startsWith('civs ')).reduce((s, l) => s + +l.split(' ')[1], 0), 'boxes', cnt('wall') + cnt('box'), 'lights', cnt('light'), 'loot', cnt('obj'));
}
module.exports = { scene, block, hall, cut, yard, street, floor, wall, foe, civs, put, lamp, line: (...a) => out(...a), door, locks, L: () => L, taken: () => taken };
require('./places.js'); if (check.bad) process.exit(1);
if (require.main === module) console.log('scenes ok');
