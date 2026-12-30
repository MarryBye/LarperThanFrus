// node tools/sound.js : the mixer and the voice of the storyteller without the game, see tools/sim/Sound.java
const { execFileSync: x } = require('child_process'), fs = require('fs'), path = require('path'); process.chdir(path.join(__dirname, '..'));
const out = 'build/sound', stub = out + '/stub/com/larper/wod'; fs.mkdirSync(stub, { recursive: true }); fs.mkdirSync(out + '/classes', { recursive: true });
fs.writeFileSync(stub + '/Wod.java', `package com.larper.wod; public class Wod { public static boolean voice = true; public static final int[] VOLUME = { 100, 100, 100, 100, 100 }; public static final Log LOG = new Log();
public static class Log { public void info(String s) { System.out.println(s); } public void warn(String s) { System.out.println(s); } public void warn(String s, Throwable t) { System.out.println(s + " " + t); } } }`);
x('javac', ['-nowarn', '--release', '8', '-encoding', 'UTF-8', '-d', out + '/classes', stub + '/Wod.java', ...['Audio', 'Sfx', 'Voices'].map(f => 'src/main/java/com/larper/wod/client/' + f + '.java'), 'tools/sim/Sound.java'], { stdio: ['ignore', 'inherit', 'pipe'] });
try { x('java', ['-Dstdout.encoding=UTF-8', '-cp', out + '/classes' + path.delimiter + 'src/main/resources', 'com.larper.wod.client.Sound'], { stdio: ['ignore', 'inherit', 'inherit'] }); } catch (e) { process.exitCode = 1; }
