// node tools/pack.js "<folder of a Prism instance with lwjgl3ify>" : copies its mods and settings to run/pack (the instance itself is only read)
// and writes launch lines for PACK=1 node tools/play.js look 0 0 ; needs build/obfmods and build/launch-runObfServer.json, see WOD.md
const fs = require('fs'), path = require('path'), root = path.join(__dirname, '..'), I = process.argv[2], prism = path.join(I, '../..');
const game = ['.minecraft', 'minecraft'].map(d => path.join(I, d)).find(d => fs.existsSync(d)), to = path.join(root, 'run/pack');
const skip = /AutoUpdater/i; // it would download things
fs.rmSync(to, { recursive: true, force: true });
for (const d of ['mods', 'config']) fs.cpSync(path.join(game, d), path.join(to, 'client', d), { recursive: true, filter: f => !skip.test(path.basename(f)) });
fs.cpSync(path.join(to, 'client'), path.join(to, 'server'), { recursive: true, filter: f => !/SoundFilters|torohealth|angelica|Xaeros/i.test(path.basename(f)) || !f.endsWith('.jar') }); // those are for the client only
for (const f of ['options.txt', 'optionsnf.txt']) if (fs.existsSync(path.join(game, f))) fs.copyFileSync(path.join(game, f), path.join(to, 'client', f));
const cp = new Map(), jvm = [], args = [], osOk = l => { let ok = !l.rules; for (const r of l.rules || []) if (!r.os || r.os.name === 'windows' || r.os.name === 'windows-x86_64') ok = r.action === 'allow'; return ok; };
let main = '';
for (const c of JSON.parse(fs.readFileSync(path.join(I, 'mmc-pack.json'))).components) {
  const own = path.join(I, 'patches', c.uid + '.json'), j = JSON.parse(fs.readFileSync(fs.existsSync(own) ? own : path.join(prism, 'meta', c.uid, (c.version || c.cachedVersion) + '.json')));
  if (j.mainClass) main = j.mainClass; jvm.push(...j['+jvmArgs'] || []); for (const t of j['+tweakers'] || []) args.push('--tweakClass', t);
  for (const l of [...j.libraries || [], ...j.mainJar ? [j.mainJar] : []]) {
    if (!osOk(l)) continue; const [g, a, v, k] = l.name.split(':'), file = `${a}-${v}${k ? '-' + k : ''}.jar`;
    const p = l['MMC-hint'] === 'local' ? path.join(I, 'libraries', file) : path.join(prism, 'libraries', g.replace(/\./g, '/'), a, v, file);
    if (l.natives) continue; if (!fs.existsSync(p)) { console.log('missing', l.name); continue; }
    cp.set(g + ':' + a + ':' + (k || ''), p);
  }
}
const exe = (fs.readFileSync(path.join(I, 'instance.cfg'), 'utf8').match(/^JavaPath=(.*)$/m) || [])[1].trim().replace('javaw', 'java'), patches = [...cp.values()].find(f => /forgePatches/.test(f));
const S = JSON.parse(fs.readFileSync(path.join(root, 'build/launch-runObfServer.json')));
const write = (n, o) => fs.writeFileSync(path.join(root, 'build/launch-runPack' + n + '.json'), JSON.stringify(o));
write('Client', { exe, jvm, cp: [...cp.values()], main, args });
write('Server', { exe, jvm, cp: [patches, ...S.cp.filter(f => !/launchwrapper|asm-debug|java-8-unsupported/.test(f))], main: 'me.eigenraven.lwjgl3ify.rfb.entry.ServerMain', args: [] });
console.log(exe, main, cp.size, 'libraries');
