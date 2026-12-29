// node tools/sim.js [games] (eight processes at once) : bots play whole campaigns on the bare engine
const { execFileSync: x } = require('child_process'), fs = require('fs'), path = require('path'), os = require('os'); process.chdir(path.join(__dirname, '..'));
require('./story.js');
const find = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? find(path.join(d, e.name)) : /gson-2\.2\.4\.jar$/.test(e.name) ? [path.join(d, e.name)] : []);
const gson = find(path.join(os.homedir(), '.gradle/caches/modules-2/files-2.1/com.google.code.gson/gson/2.2.4'))[0];
const g = 'src/main/java/com/larper/wod/game/'; fs.mkdirSync('build/sim', { recursive: true });
if (!process.env.READY) x('javac', ['-nowarn', '--release', '8', '-encoding', 'UTF-8', '-cp', gson, '-d', 'build/sim', ...fs.readdirSync(g).map(f => g + f), 'tools/sim/Sim.java', 'tools/sim/Doors.java', 'tools/sim/Lines.java', 'tools/sim/Beast.java', 'tools/sim/Chase.java'], { stdio: ['ignore', 'inherit', 'inherit'] });
const sp = require('child_process').spawn; for (const t of ['Lines', 'Doors', 'Beast', 'Chase']) if (!process.env.TUNE && (!process.env.LINES || t === 'Lines') && (!process.env.ONLY || t === process.env.ONLY)) sp('java', ['-Dstdout.encoding=UTF-8', '-cp', ['build/sim', 'src/main/resources', gson].join(path.delimiter), 'com.larper.wod.game.' + t], { stdio: ['ignore', 'inherit', 'inherit'] }).on('close', c => { if (c) { console.log('GAME ' + t + ' failed'); process.exitCode = 1; } });
if (process.env.LINES || process.env.ONLY) return;
const n = +process.argv[2] || 160, k = 8, { spawn } = require('child_process');
const out = [], sum = () => { // one report of all processes
  console.log(out.join('\n').split('\n').filter(l => /GAME|Exception|\tat|UNREACH|^games/.test(l)).join('\n'));
  const add = (o, k, v) => o[k] = (o[k] || 0) + v, ends = {}, st = {}, size = {}, casts = {}; let never, dark;
  for (const t of out) for (const l of t.split('\n')) { let m;
    if (m = l.match(/^endings \{(.*)\}/)) m[1].split(', ').forEach(q => add(ends, q.split('=')[0], +q.split('=')[1]));
    else if (/^\{beasts/.test(l)) l.slice(1, -1).split(', ').forEach(q => add(st, q.split('=')[0], parseInt(q.split('=')[1])));
    else if (m = l.match(/players (\d+): fights won (\d+) (\d+), .* (\d+)\/(\d+)/)) { const s = size[m[1]] = size[m[1]] || [0, 0, 0, 0]; for (let i = 0; i < 4; i++) s[i] += +m[i + 2]; }
    else if (m = l.match(/^casts \{(.*)\}/)) m[1].split(', ').forEach(q => add(casts, q.split('=')[0], +q.split('=')[1]));
    else if (m = l.match(/^never marked \[(.*)\]/)) { const s = m[1].split(', '); dark = dark ? dark.filter(q => s.includes(q)) : s; }
    else if (m = l.match(/^never seen nodes \[(.*)\]/)) { const s = m[1].split(', '); never = never ? never.filter(q => s.includes(q)) : s; } }
  const blow = {}; for (const k in st) { const m = k.match(/^blow (\S+ \S+) (\w+)$/); if (m) { (blow[m[1]] = blow[m[1]] || {})[m[2]] = st[k]; delete st[k]; } }
  for (const k of Object.keys(blow).sort()) { const b = blow[k], p = (a, c) => Math.round((a || 0) * 100 / (c || 1)) + '%'; console.log('  ' + k + ': won ' + p(b.won, b.fights) + ' of ' + b.fights + ', foes killed ' + b.killed + ', by one blow ' + p(b.once, b.killed) + ', at the start ' + ((b.heroes || 0) / (b.starts || 1)).toFixed(1) + ' against ' + ((b.foes || 0) / (b.starts || 1)).toFixed(1) + ', blows for a foe ' + ((b.hits || 0) / (b.killed || 1)).toFixed(1)); }
  if (process.env.TUNE) { console.log(JSON.stringify(ends)); console.log(Object.entries(size).map(([p, s]) => (p > 8 ? 'careful ' + (p - 8) : 'careless ' + p) + ': ' + Math.round(s[0] * 100 / s[1]) + '% ' + s[2] + '/' + s[3]).join(' | ')); return; }
  console.log('endings', JSON.stringify(ends), '\nNOT SEEN endings', Object.keys(JSON.parse(fs.readFileSync('src/main/resources/assets/wodtabletop/story.json', 'utf8')).endings).filter(e => !ends[e]), 'nodes', never, '\nNOT MARKED on the map', dark, '\nby players: fights won %, lost by strength / campaigns', [0, 8].map(w => (w ? '\n  careful ' : '\n  careless ') + Object.entries(size).filter(([p]) => p > 8 == w > 0).map(([p, s]) => p - w + ': ' + Math.round(s[0] * 100 / s[1]) + '% ' + s[2] + '/' + s[3]).join(' | ')).join(''), '\n' + JSON.stringify(st), '\ncasts', JSON.stringify(casts)); };
for (let i = 0; i < k; i++) { let t = ''; const p = spawn('java', ['-Xmx512m', '-XX:+UseSerialGC', '-XX:CICompilerCount=2', ...(process.env.OPT || '').split(' ').filter(Boolean), '-Dstdout.encoding=UTF-8', '-cp', ['build/sim', 'src/main/resources', gson].join(path.delimiter), 'Sim', String(Math.ceil(n / k)), String(i * 100000)]); p.stdout.on('data', d => t += d); p.stderr.on('data', d => t += d); p.on('close', c => { out.push(t); if (c) process.exitCode = 1; if (out.length === k) sum(); }); }
