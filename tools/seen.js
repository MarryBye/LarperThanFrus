// node tools/seen.js build/f0.txt build/g1.txt ... : what no run of tools/sim.js has met: endings, nodes, marks on the map
const fs = require('fs'), T = process.argv.slice(2).map(f => fs.readFileSync(f, 'utf8'));
for (const k of ['NOT SEEN endings', 'NOT SEEN nodes', 'NOT MARKED on the map']) { const l = T.map(t => { const m = t.match(new RegExp('^' + k + ' *(.*)$', 'm')); return m ? m[1].trim().split(/\s+/) : null; }).filter(Boolean); console.log(k + ' (' + l.length + ' runs): ' + l.reduce((a, b) => a.filter(q => b.includes(q))).join(' ')); }
