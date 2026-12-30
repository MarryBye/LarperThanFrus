// node tools/links.js : the threads of the story: every flag that is set must be read somewhere, every flag that is asked for must be set somewhere, every node must be reachable by a link
const fs = require('fs'), path = require('path'), R = path.join(__dirname, '..'), S = JSON.parse(fs.readFileSync(path.join(R, 'src/main/resources/assets/wodtabletop/story.json')));
let J = ''; for (const d of ['game', 'client']) for (const f of fs.readdirSync(path.join(R, 'src/main/java/com/larper/wod', d))) if (f !== 'AutoTest.java') J += fs.readFileSync(path.join(R, 'src/main/java/com/larper/wod', d, f), 'utf8');
const set = new Map(), read = new Map(), pre = []; const put = (m, k, w) => m.set(k, (m.get(k) || new Set()).add(w));
const KNOWN = /^(patron|can|arts|art|item|any|disc|auspex|secret|clues|clue|masq|turn|n|path|kills|hungry|prey|code)(:|$)/;
const cond = (c, w) => { for (let t of String(c).split(/[ |]+/)) { t = t.replace(/^!/, ''); if (t && !KNOWN.test(t)) put(read, t, w); } };
const text = new Set(); (function w(o, at) {
  if (typeof o === 'string') { for (const m of o.matchAll(/(?:^|\s)flag:(\S+)/g)) put(set, m[1], at); text.add(o); return; }
  if (Array.isArray(o)) return o.forEach((q, i) => w(q, at)); if (!o || typeof o !== 'object') return;
  for (const k in o) { if (['if', 'need', 'lock', 'when', 'unless', 'req'].includes(k) && typeof o[k] === 'string') cond(o[k], at); if (/^f:/.test(o[k] && o[k].id)) put(read, o[k].id.slice(2), at + '(tree)'); w(o[k], at.split('.').length < 3 ? at + '.' + k : at); }
})(S, '');
for (const m of J.matchAll(/flags\.add\("([^"]+)"( \+)?/g)) m[2] ? pre.push(m[1]) : put(set, m[1], 'java'); for (const m of J.matchAll(/(?:flags\.contains|test|all|holds|met)\(\s*"([^"]+)"( \+)?/g)) m[2] ? pre.push(m[1]) : cond(m[1], 'java');
const raw = JSON.stringify(S), used = k => { const e = k.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'); return [...raw.matchAll(new RegExp('(.{6})(?<![\\w:])!?(?:f:)?' + e + '(?![\\w:])', 'g'))].some(m => !/flag:$/.test(m[1])) || new RegExp('"[^"]*\\b' + e + '\\b[^"]*"').test(J.replace(/flags\.add\("[^"]+"\)/g, '')); };
const lost = [...set].filter(([k]) => !read.has(k) && !used(k)), never = [...read].filter(([k]) => !set.has(k) && !pre.some(p => k.startsWith(p)));
const links = new Set(); for (const s of text) { links.add(s); for (const m of s.matchAll(/(?:node|go):(\S+)/g)) links.add(m[1]); }
const cut = Object.keys(S.nodes).filter(k => !links.has(k) && !J.includes('"' + k + '"') && !(k.includes('@') && S.nodes[k.split('@')[0]]) && !S.cast[k] && !/^(loot_|civ\d|hunt_|.*_body$|.*2$|.*_wait$|.*_last$)/.test(k));
const bad = []; for (const [n, o] of Object.entries(S.nodes)) for (const q of o.o || []) for (const k of ['go', 'ok', 'no']) if (q[k] && !S.nodes[q[k]]) bad.push(n + '.' + k + ' -> ' + q[k]);
console.log('flags set ' + set.size + ', read ' + read.size + '\nset, but nobody asks (' + lost.length + '): ' + lost.map(([k, w]) => k + ' [' + [...w].slice(0, 2) + ']').join(', ') + '\nasked for, but never set (' + never.length + '): ' + never.map(([k, w]) => k + ' [' + [...w].slice(0, 2) + ']').join(', ') + '\nnodes nobody leads to (' + cut.length + '): ' + cut + '\nlinks into nowhere: ' + bad);
