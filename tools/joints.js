// node tools/joints.js [id] : parts of the things in the backpack that hang in the air (Things.java), with the gap to the rest
const fs = require('fs'), src = fs.readFileSync(__dirname + '/../src/main/java/com/larper/wod/client/Things.java', 'utf8'), only = process.argv[2]; let bad = 0, all = 0;
const D = Math.PI / 180, F = x => (+x).toFixed(3);
const ring = () => Array.from({ length: 12 }, (_, i) => { const a = Math.PI * 2 * i / 12; return `@ 0 0 ${Math.round(a / D) - 90};white 0 ${F(Math.cos(a) * .27)} ${F(Math.sin(a) * .27 - .06)} 0 .16 .06 .12;`; }).join('');
function hull(n, round, t) { const p = [];
  if (round) for (let i = 0; i < n[6]; i++) { const a = 2 * Math.PI * i / n[6]; p.push([Math.sin(a) * n[3], 0, Math.cos(a) * n[3]], [Math.sin(a) * n[4], n[5], Math.cos(a) * n[4]]); }
  else for (const s of [-1, 1]) for (const z of [-1, 1]) p.push([s * n[3] / 2, 0, z * n[5] / 2], [s * (n[6] ?? n[3]) / 2, n[4], z * (n[7] ?? n[5]) / 2]);
  const [a, b, c] = (t || [0, 0, 0]).map(x => x * D);
  return p.map(([x, y, z]) => { [y, z] = [y * Math.cos(a) - z * Math.sin(a), y * Math.sin(a) + z * Math.cos(a)]; [x, z] = [x * Math.cos(b) + z * Math.sin(b), -x * Math.sin(b) + z * Math.cos(b)]; [x, y] = [x * Math.cos(c) - y * Math.sin(c), x * Math.sin(c) + y * Math.cos(c)]; return [x + n[0], y + n[1], z + n[2]]; }); }
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
function gap(A, B) { // Frank-Wolfe with away steps on the difference of the two hulls: the distance between them
  const far = (P, d) => P.reduce((m, p) => dot(p, d) > dot(m, d) ? p : m); let v = A[0].map((x, i) => x - B[0][i]);
  for (let k = 0; k < 3000; k++) { const l = dot(v, v); if (l < 1e-7) return 0; const m = v.map(x => -x), a = far(A, m), b = far(B, v), s = a.map((x, i) => x - b[i]), d = s.map((x, i) => x - v[i]), g = -dot(v, d); if (g < 1e-7) break; const t = Math.min(1, g / dot(d, d)); v = v.map((x, i) => x + d[i] * t); }
  return Math.sqrt(dot(v, v)); }
for (const m of src.matchAll(/a\("(\w+)", [^"\n]*?(ring\(\) \+ |beads\(\) \+ )?"([^"]+)"\);/g)) { const id = m[1]; if (only && id !== only) continue; let turn = null; const parts = [];
  for (const s of ((m[2] || '').startsWith('ring') ? ring() + m[3] : m[3]).split(';').filter(Boolean)) { const p = s.trim().split(' '); if (p[0] === '@') { turn = p.slice(1).map(Number); continue; } const r = p[0] === 'o', n = p.slice(r ? 3 : 2).map(Number); parts.push({ s, h: hull(n, r, turn), turn }); turn = null; }
  all++; const g = parts.map(() => []); parts.forEach((a, i) => parts.forEach((b, k) => { if (k > i) g[i][k] = g[k][i] = gap(a.h, b.h); }));
  const seen = new Set(), sets = []; parts.forEach((_, i) => { if (seen.has(i)) return; const set = [i]; seen.add(i); for (const q of set) parts.forEach((_, k) => { if (!seen.has(k) && g[q][k] < .009) { seen.add(k); set.push(k); } }); sets.push(set); }); sets.sort((a, b) => b.length - a.length);
  for (const s of sets.slice(1)) { bad++; const o = parts.map((_, i) => i).filter(i => !s.includes(i)); let best = [9]; for (const i of s) for (const k of o) if (g[i][k] < best[0]) best = [g[i][k], k]; console.log(id.padEnd(9), 'gap', best[0].toFixed(3), ' ', s.map(i => (parts[i].turn ? '@' + parts[i].turn + ' ' : '') + parts[i].s).join(' | '), ' -> ', parts[best[1]].s); } }
console.log(all + ' things, loose parts ' + bad); process.exit(bad ? 1 : 0);
