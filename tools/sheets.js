// node tools/sheets.js folder out prefix_ a,b,c d,e,f : contact sheets out0.png out1.png ... made at the same time
const { spawn } = require('child_process'), path = require('path'); const [, , dir, out, pre, ...l] = process.argv;
l.forEach((s, i) => spawn('powershell', ['-ExecutionPolicy', 'Bypass', '-File', path.join(__dirname, 'sheet.ps1'), out + i + '.png', '2', ...s.split(',').map(n => path.resolve(dir, pre + n + '.png'))], { stdio: 'inherit' }));
