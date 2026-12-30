// Who is made of what. One system for everybody, player or not: faction + clan + things worn + level give traits, powers and Hunger; the engine (Sheet.java) knows no names.
// A new faction, clan, power or creature is only a line here. What belongs to one person alone stands in his own field "own".
// Disciplines, their levels, costs and the clans they belong to follow the fifth edition: https://vtm.paradoxwikis.com/Disciplines and https://vtm.paradoxwikis.com/Clans
// Used by tools/story.js after all the other files.
module.exports = S => {
  const bad = [], M = S.moves, C = 'Стремительность', P = 'Могущество', R = 'Присутствие', D = 'Доминирование', A = 'Прорицание', O = 'Затемнение', N = 'Анимализм', F = 'Стойкость', T = 'Превращение', B = 'Магия крови', V = 'Забвение';
  // ---------------------------------------------------------------- one book of moves. c: a main action, b bonus, f free, p always at work (give: what it adds); art, lv: Discipline and its level; am: a second Discipline the clan must have; rouse: checks of the Blood; ghoul pays with a wound
  for (const k in S.magic) { const id = { stone: 'marble', drain: '', rapture: '', second: 'umbra' }[k]; if (id === '') continue; if (M[id || k]) bad.push('twice ' + k); M[id || k] = Object.assign({ c: 'a' }, S.magic[k]); }
  const old = S.powers, m = (id, art, lv, rouse, v5, o) => { M[id] = Object.assign(M[id] || {}, { art, lv, v5 }, rouse ? { rouse } : {}, o); if (!rouse) delete M[id].rouse; delete M[id].blood; M[id].d = M[id].d.replace(/ (Проверка Пробуждения|Голод \+1)\./g, '') + ['', ' Проверка Пробуждения.', ' Две проверки Пробуждения.'][rouse]; };
  const born = (id, v, glow, o) => Object.assign({ r: 0 }, v, { glow }, o);
  M.celerity = born('celerity', old[0][0], 0); M.crush = born('crush', old[0][1], 0, { cd: 2 }); M.auspex = born('auspex', old[1][0], 1); M.madness = born('madness', old[1][1], 1); M.shape = born('shape', old[2][0], 2); M.dominate = born('dominate', old[3][0], 3); M.terror = born('terror', old[3][1], 3, { cd: 3 });
  M.madness.d = M.madness.d.replace('забывает, что видел.', 'забывает, что видел, и все свидетели рядом с ним тоже.');
  m('celerity', C, 2, 1, 'Fleetness'); m('crush', P, 1, 0, 'Lethal Body'); m('auspex', A, 1, 0, 'Heightened Senses'); m('madness', D, 2, 1, 'Dementation', { am: O }); m('shape', T, 2, 1, 'Feral Weapons'); m('dominate', D, 1, 0, 'Compel'); m('terror', R, 1, 0, 'Daunt');
  Object.assign(M.terror, { d: 'Присутствие. Враги в 7 шагах бьют хуже, с трёх успехов теряют ход. Вне боя: +2 кубика Харизмы на 3 минуты.' });
  m('blink', C, 3, 1, 'Blink'); m('quicken', C, 4, 1, 'Draught of Elegance'); m('storm', C, 5, 1, 'Lightning Strike');
  m('prowess', P, 2, 1, 'Prowess'); m('soar', P, 4, 1, 'Crash Down'); m('quake', P, 5, 2, 'Earth Shock');
  m('entrance', R, 3, 1, 'Entrancement'); m('majesty', R, 5, 2, 'Majesty', { c: 'b' }); m('mesmer', D, 2, 1, 'Mesmerize'); m('mass', D, 5, 2, 'Mass Manipulation');
  m('omen', A, 2, 1, 'Premonition'); m('senses', A, 3, 1, 'Share the Senses'); m('unseen', O, 2, 1, 'Unseen Passage'); m('cloak', O, 5, 1, 'Cloak the Gathering');
  m('swarm', N, 2, 1, 'Feral Whispers'); m('quell', N, 3, 1, 'Quell the Beast'); m('flesh', F, 2, 1, 'Toughness'); m('defy', F, 3, 1, 'Defy Bane'); m('endure', F, 4, 1, 'Draught of Endurance'); m('marble', F, 5, 2, 'Flesh of Marble', { c: 'b', cd: 4, n: 'Мраморная плоть', d: 'Каждый удар по вам слабее на 3, 2 хода.' });
  m('wolf', T, 3, 1, 'Shapechange'); m('mist', T, 5, 2, 'Mist Form'); m('carve', T, 3, 1, 'Fleshcrafting', { am: D }); m('theft', B, 4, 1, 'Theft of Vitae'); m('cauldron', B, 5, 1, 'Cauldron of Blood'); m('withering', V, 5, 2, 'Withering Spirit');
  const add = (id, n, c, r, cd, d, fx, art, lv, rouse, v5, o) => { M[id] = Object.assign({ n, c, r, cd, d }, fx ? { fx } : {}); m(id, art, lv, rouse, v5, o); };
  add('reflex', 'Быстрые рефлексы', 'p', 0, 0, 'Всегда: ещё 2 шага.', '', C, 1, 0, 'Rapid Reflexes', { give: { steps: 2 }, ic: 'dash' });
  add('resil', 'Живучесть', 'p', 0, 0, 'Всегда: здоровье +4.', '', F, 1, 0, 'Resilience', { give: { hp: 4 }, ic: 'hp' });
  add('silence', 'Мёртвая тишина', 'p', 0, 0, 'Всегда: ваших шагов и выстрелов почти не слышно.', '', O, 1, 0, 'Silence of Death', { give: { quiet: 1 }, ic: 'sneak' });
  add('awe', 'Трепет', 'b', 0, 4, '+2 кубика Харизмы на 3 хода.', 'rise ffd070', R, 1, 0, 'Awe', { ic: 'cha' });
  add('dominion', 'Власть над стаей', 'a', 9, 5, 'Всё, что бегает и летает вокруг, бросается на врагов в 9 шагах: урон 2 сквозь броню, прицел сбит.', 'swarm 605030', N, 5, 2, 'Animal Dominion', { ic: 'swarm' });
  add('corrode', 'Едкая витэ', 'a', 3, 3, 'Плевок кровью, до 3 шагов: ожог 2 и на 1 меньше брони до конца боя.', 'drops 90c020', B, 1, 1, 'Corrosive Vitae', { ic: 'blood' });
  add('quench', 'Погасить витэ', 'a', 8, 4, 'Кровь мертвеца стынет: Сила, нужно 2, иначе Голод +1 и слабость на ход.', 'chains a01020', B, 2, 1, 'Extinguish Vitae', { ic: 'blood' });
  add('arms', 'Руки Аримана', 'a', 7, 4, 'Тени хватают за ноги: Сила, нужно 2, иначе рана и слабость на 2 хода.', 'chains 201828', V, 2, 1, 'Arms of Ahriman', { am: P, ic: 'terror' });
  add('servant', 'Слуга-тень', 'b', 9, 4, 'Тень встаёт за спиной врага: два удара он бьёт хуже.', 'cloud 201828', V, 3, 1, 'Shadow Servant', { am: A, ic: 'vanish' });
  Object.assign(M.mass, { ic: 'dominate' }); Object.assign(M.majesty, { ic: 'crown', d: 'Поднять на вас руку почти невозможно: атаки на 3 кубика слабее до вашего хода. Две проверки Пробуждения.' }); M.quake.ic = 'crush'; M.storm.ic = 'celerity'; M.marble.ic = 'stone';
  Object.assign(M.theft, { d: 'Смекалка и Воля. Кровь врага летит к вам по воздуху: рана не делится пополам, здоровье +3, живая кровь утоляет Голод. Проверка Пробуждения.' });
  delete M.share.lv; M.share.blood = 1; M.share.art = 'Витэ'; for (const k of ['rush', 'howl', 'gas', 'mire', 'faith', 'anoint', 'phosphor', 'stasis', 'primium', 'lullaby', 'birth', 'dead', 'rats', 'edict', 'oil', 'seat', 'unmake', 'swap', 'umbra']) M[k].kit = 1; // no Discipline: a rite, a tool or a nature
  for (const k of ['birth', 'dead', 'rats', 'edict', 'umbra']) M[k].call = 1; // somebody comes
  M.rush.art = 'Рывок'; M.mass.d = 'Приказ сразу нескольким, глядя в глаза. Смекалка или Харизма и Воля, нужно 2: они теряют ход. Две проверки Пробуждения.';
  for (const k of ['quake', 'faith', 'anoint', 'mass', 'primium', 'oil', 'swap', 'howl', 'storm', 'dominion']) M[k].wide = 1; // everybody within r at once, nobody has to be pointed at
  for (const q of 'faith=calm anoint=hp cauldron=blood rush=dash phosphor=flame stasis=second primium=focus birth=blood lullaby=madness dead=skull withering=skull rats=swarm oil=flame seat=calm unmake=vanish swap=blink umbra=sneak howl=wolf carve=claw edict=crown mire=blood gas=fright'.split(' ')) M[q.split('=')[0]].ic = q.split('=')[1];
  delete S.magic; delete S.powers;
  // ---------------------------------------------------------------- factions. vitae: lives on blood, so it has Hunger, Rouse checks and a Beast; human: mortal flesh, race: what an old eye calls it; prof: shooting weapons claws stealth will; kit: [level, move]; keep: most of the kit one of them knows; res: part of a wound that gets through
  const f = (n, race, o) => Object.assign({ n, race, prof: [1, 1, 1, 0, 1], kit: [], res: {} }, o);
  S.factions = {
    kindred: f('Сородичи', 'Мертвец', { vitae: 1 }),
    ghoul: f('Гули', 'Гуль', { human: 1, ghoul: 1 }), // a mortal with one power of the first level of his domitor's clan; pays with a wound instead of the Rouse check
    mortal: f('Смертные', 'Смертный', { human: 1 }),
    inquisition: f('Вторая Инквизиция', 'Смертный', { human: 1, kit: [[2, 'gas'], [3, 'phosphor'], [4, 'faith'], [4, 'anoint']], keep: 2 }), // V5: the Second Inquisition; True Faith
    technocracy: f('Технократия', 'Смертный', { human: 1, kit: [[2, 'primium'], [3, 'stasis'], [4, 'phosphor']], keep: 3 }), // Mage: The Ascension
    construct: f('Конструкты', 'Машина', { kit: [[1, 'rush']], res: { mind: 0 } }),
    machine: f('Дроны', 'Машина', { res: { mind: 0 } }),
    nephandi: f('Нефанди', 'Маг', { human: 1, kit: [[3, 'lullaby']], res: { mind: .3 } }), // Mage: The Ascension
    spawn: f('Создания', 'Не человек', { res: { mind: 0 } }), lupine: f('Люпины', 'Не человек', { kit: [[1, 'howl'], [1, 'rush']], keep: 2 }), // Werewolf: The Apocalypse
    gargoyle: f('Горгульи', 'Не человек', { vitae: 1, kit: [[1, 'marble']] }), shade: f('Тени', 'Не человек', { res: { mind: 0 } }), nameless: f('Те, у кого нет имени', 'Не человек', { res: { mind: 0 } }), animal: f('Звери', 'Зверь', {}),
  };
  // ---------------------------------------------------------------- clans. play: a player may be one; arts: the three Disciplines; born: the two powers everybody of the clan has; first: one more by the way of fighting (guns melee brawl stealth will); hit: damage of the bare hand; bane: rage crack beastly picky or none; seer: the first blow of a fight misses; shadow: damage out of the dark
  const old2 = S.traits, clan = (id, n, st, arts, b, first, o) => Object.assign({ id, n, model: id, st, arts, born: b.split(' '), first: first.split(' '), near: 0, far: 0, fist: 0, pair: '', grip: [0, 0], t: [] }, o);
  S.clans = [
    clan('brujah', 'Бруха', [4, 3, 2, 2], [C, P, R], 'celerity crush', 'prowess prowess prowess reflex awe', Object.assign({ play: 1, hit: 1, bane: 'rage' }, old2[0])),
    clan('malkavian', 'Малкавиан', [1, 3, 2, 5], [A, D, O], 'auspex madness', 'omen omen omen unseen mesmer', Object.assign({ play: 1, seer: 1, shadow: 2, bane: 'crack' }, old2[1])),
    clan('gangrel', 'Гангрел', [3, 4, 1, 3], [N, F, T], 'shape flesh', 'resil resil resil swarm swarm', Object.assign({ play: 1, bane: 'beastly' }, old2[2])),
    clan('ventrue', 'Вентру', [2, 2, 5, 3], [D, F, R], 'dominate terror', 'flesh flesh flesh mesmer mesmer', Object.assign({ play: 1, bane: 'picky' }, old2[3])),
    clan('nosferatu', 'Носферату', [3, 3, 1, 4], [N, O, P], 'crush unseen', 'silence prowess prowess silence swarm'),
    clan('toreador', 'Тореадор', [2, 4, 4, 2], [A, C, R], 'celerity terror', 'omen omen reflex omen awe'),
    clan('tremere', 'Тремер', [2, 2, 3, 5], [A, B, D], 'corrode auspex', 'quench quench quench quench quench'),
    clan('banu', 'Бану Хаким', [3, 4, 2, 3], [B, C, O], 'celerity corrode', 'silence reflex reflex unseen quench'),
    clan('tzimisce', 'Цимисхи', [3, 2, 3, 4], [N, D, T], 'shape swarm', 'mesmer mesmer mesmer mesmer mesmer'),
    clan('hecata', 'Геката', [2, 3, 2, 5], [A, F, V], 'auspex resil', 'flesh flesh flesh omen omen'),
    clan('lasombra', 'Ласомбра', [3, 3, 4, 2], [D, V, P], 'crush arms', 'prowess prowess prowess prowess mesmer'),
    clan('ministry', 'Служители', [2, 3, 5, 2], [O, R, T], 'terror shape', 'silence unseen unseen unseen awe'),
    clan('ravnos', 'Равнос', [2, 4, 3, 3], [N, O, R], 'terror unseen', 'silence swarm swarm silence awe'),
    clan('salubri', 'Салюбри', [2, 3, 4, 3], [A, D, F], 'auspex flesh', 'resil resil resil omen mesmer'),
  ];
  delete S.traits; delete S.arts; delete S.first;
  const CL = Object.fromEntries(S.clans.map(c => [c.id, c])), may = (c, k, lv) => M[k] && M[k].art && c.arts.includes(M[k].art) && (!M[k].am || c.arts.includes(M[k].am)) && M[k].lv <= lv;
  for (const c of S.clans) { for (const k of [...c.born, ...c.first]) if (!may(c, k, 2)) bad.push('clan ' + c.id + ' ' + k); for (let l = 1; l < 6; l++) if (l < 4 && !Object.keys(M).some(k => may(c, k, l) && M[k].lv === l)) if (c.play) bad.push(c.id + ' has nothing on level ' + l); }
  // ---------------------------------------------------------------- creatures. s of the older files: "health str dex cha wit armour damage [gun] [undead]"; from here on: st, body (health before Strength, gifts and things), hide, hit, gun
  const HP = 1.45, sheet = (o, f, c, lv, x) => {
    const [hp, str, dex, cha, wit, armor, dmg] = o.s.split(' ').map(Number), e = Object.assign({}, x), k = e.x === undefined ? HP : e.x; delete e.x;
    Object.assign(o, { f, lv, st: [str, dex, cha, wit], body: Math.max(1, Math.round(hp * k) - 2 * str) }, c ? { c } : {}, armor ? { hide: armor } : {}, dmg > 1 ? { hit: dmg - 1 } : {}, dmg < 1 ? { hit: -1 } : {}, /gun/.test(o.s) ? { gun: 1 } : {}, e); delete o.s; delete o.do; delete o.starve;
    if (!S.factions[f]) bad.push('faction ' + f); for (const q of (c || '').split(' ').filter(Boolean)) if (!CL[q]) bad.push('clan ' + q);
    for (const q of (o.own || '').split(' ').filter(Boolean)) if (!M[q] || M[q].art && !M[q].kit && M[q].lv < 0) bad.push('own ' + q);
    for (const q of (o.like || '').split(' ').filter(Boolean)) if (!(c || '').split(' ').every(z => may(CL[z], q, lv + 1))) bad.push(f + ' ' + c + ' cannot learn ' + q);
  };
  const K = S.foes, boss = (k, x) => HP * S.boss[k].hp * .5, foe = (k, f, c, lv, x) => { if (!K[k]) return bad.push('foe ' + k); sheet(K[k], f, c, lv, S.boss[k] ? Object.assign({ chief: 1, x: boss(k) }, x) : x); };
  foe('guard', 'mortal', '', 1); foe('police', 'mortal', '', 1); foe('police2', 'mortal', '', 1); foe('police3', 'mortal', '', 1); foe('av_father', 'mortal', '', 1); foe('av_hunter', 'mortal', '', 1); foe('av_sister', 'mortal', '', 1);
  foe('ratghoul', 'ghoul', 'nosferatu', 1); foe('orderly', 'ghoul', 'tzimisce', 1); foe('elders', 'ghoul', 'ventrue', 1);
  foe('hunter', 'inquisition', '', 1); foe('inquisition', 'inquisition', '', 1); foe('swat', 'inquisition', '', 2); foe('swat_fire', 'inquisition', '', 2); foe('swat_lead', 'inquisition', '', 4); foe('slayer', 'inquisition', '', 4); foe('inquisition_boss', 'inquisition', '', 5, { keep: 3 }); foe('inquisition_hand', 'inquisition', '', 4);
  foe('drone', 'technocracy', '', 1); foe('trooper', 'technocracy', '', 1); foe('agent', 'technocracy', '', 4); foe('overseer', 'technocracy', '', 5); foe('hitmark', 'construct', '', 2); foe('quad', 'machine', '', 1);
  foe('anarch', 'kindred', 'brujah gangrel nosferatu ministry malkavian', 1); foe('hound', 'kindred', 'gangrel brujah nosferatu', 1); foe('court', 'kindred', 'ventrue toreador tremere', 1); foe('templar', 'kindred', 'banu brujah ventrue', 1); foe('starveling', 'kindred', 'brujah gangrel malkavian nosferatu', 1, { hunger: 5 });
  foe('sheriff', 'kindred', 'brujah', 4, { like: 'blink quake' }); foe('prince', 'kindred', 'ventrue', 5, { like: 'majesty mass endure', own: 'edict' }); foe('archon', 'kindred', 'tremere', 4, { like: 'theft cauldron' }); foe('justicar', 'kindred', 'banu', 4, { like: 'theft cauldron' });
  foe('anarch_boss', 'kindred', 'brujah', 5, { like: 'blink quake storm' }); foe('anarch_hand', 'kindred', 'brujah', 4, { like: 'blink quake' }); foe('elders_boss', 'kindred', 'ventrue', 5, { like: 'majesty mass' }); foe('elders_hand', 'kindred', 'toreador', 4, { like: 'storm majesty' });
  foe('surgeon', 'kindred', 'tzimisce', 3, { like: 'carve', own: 'birth' }); foe('gargoyle', 'gargoyle', '', 1); foe('lupine', 'lupine', '', 2);
  foe('cultist', 'nephandi', '', 1); foe('fleshling', 'spawn', '', 1); foe('risen', 'spawn', '', 1); foe('tar', 'nameless', '', 2, { own: 'mire' }); foe('staker', 'nameless', '', 2, { own: 'rush' }); foe('weaver', 'nameless', '', 4, { own: 'swap mire' });
  for (const k in K) { if (K[k].s) bad.push('no sheet for ' + k); if (K[k].f === 'kindred' && K[k].res) { delete K[k].res.fire; if (!Object.keys(K[k].res).length) delete K[k].res; } }
  for (const [k, o] of [['shade', { name: 'Тень', model: 'shade', s: '4 3 2 2 2 0 1' }], ['deer', null]]) if (o) { K[k] = o; sheet(o, 'shade', '', 1); o.w = ''; }
  // those of the story who can be spoken to
  const one = (k, f, c, lv, x) => { if (!S.cast[k] || !S.cast[k].s) return bad.push('cast ' + k); const b = { midwife: 'midwife', giovanni: 'giovanni', broker: 'broker', orsini: 'orsini', director: 'director', firstborn: 'firstborn', barrelman: 'watcher', prince: 'prince', baron: 'anarch_boss' }[k]; sheet(S.cast[k], f, c, lv, Object.assign(b ? { chief: 1, x: boss(b) } : {}, x)); };
  one('midwife', 'nephandi', '', 5, { own: 'birth lullaby' }); one('giovanni', 'mortal', '', 5, { own: 'dead withering' }); one('broker', 'kindred', 'nosferatu', 4, { like: 'soar', own: 'rats' }); one('orsini', 'kindred', 'toreador', 5, { like: 'entrance storm' }); one('director', 'kindred', 'toreador', 3, { like: 'entrance' });
  one('firstborn', 'nameless', '', 5, { own: 'quake birth' }); one('barrelman', 'nameless', '', 5, { own: 'oil seat unmake swap umbra' }); one('prince', 'kindred', 'ventrue', 5, { like: 'majesty mass endure', own: 'edict' }); one('baron', 'kindred', 'brujah', 5, { like: 'blink quake storm' });
  one('laura', 'kindred', 'toreador', 2, { x: 1 }); one('rnd2_scout', 'kindred', 'brujah', 1, { x: 1 }); one('rnd1_child', 'kindred', 'malkavian', 2, { x: 1 }); one('rnd2_courier', 'kindred', 'gangrel', 1, { x: 1 }); one('rnd1_hermit', 'kindred', 'malkavian', 4, { x: 1 }); one('captive', 'kindred', 'tzimisce', 3, { x: 1 }); one('kira', 'kindred', 'malkavian', 4, { x: 1, like: 'cloak', hunger: 4 }); one('leshek', 'kindred', 'gangrel', 4, { x: 1, like: 'wolf mist' });
  for (const [k, c] of [['lyova', 'brujah'], ['vika', 'toreador'], ['gleb', 'gangrel'], ['tikhon', 'malkavian'], ['elza', 'toreador']]) one(k, 'kindred', c, 1, { x: 1, hunger: 5 });
  one('shade', 'shade', '', 1); for (const k of ['deer1', 'deer2', 'deer3']) one(k, 'animal', '', 1, { x: 1 });
  for (const k in S.cast) if (S.cast[k].s) sheet(S.cast[k], 'mortal', '', 1, { x: 1 });
  delete S.boss;
  // ---------------------------------------------------------------- growth: what a step of the blood may give, the same for a player who chooses and for a foe who follows his nature
  S.steps = { hp: 5 };
  // the talk about a new power
  const keep = Object.fromEntries(S.nodes.grow_art.o.map(o => [o.icon, o.t.replace(/^[^.]*\. /, '')])), say = { reflex: 'Дождь падает медленнее, чем ты думаешь.', resil: 'Кости срастаются раньше, чем ломаются.', silence: 'Твои шаги забыли, что они шаги.', awe: 'Разговоры стихают, когда ты входишь.', mass: 'Одно слово на всех.', majesty: 'Никто не помнит, как опустился на колени.', quake: 'Земля слушает кулак.', storm: 'Гром приходит потом.', dominion: 'Всё, что прячется под полом, твоё.', marble: 'Скульпторы плакали бы.', terror: 'Они отводят глаза первыми.', dominate: 'Одного слова хватит, если сказать его вовремя.', crush: 'Твои руки помнят больше, чем твоя голова.' };
  const all = [...new Set(S.clans.filter(c => c.play).flatMap(c => Object.keys(M).filter(k => M[k].art && !M[k].kit && may(c, k, 9) && !c.born.includes(k))))];
  for (const k of all) if (!keep[k] && !say[k]) bad.push('no whisper ' + k);
  S.nodes.grow_art.o = all.map(k => ({ if: 'art:' + k, icon: M[k].ic || k, t: M[k].art + ': ' + M[k].n + '. ' + (say[k] || keep[k]), fx: 'grow:' + k }));
  for (const k in S.gear) for (const d of S.gear[k].do.split(' ').filter(Boolean)) if (!M[d]) bad.push(k + ' ' + d);
  for (const k in M) { if (!M[k].n || M[k].r === undefined || !M[k].c) bad.push('move ' + k); }
  for (const k in S.factions) for (const [, d] of S.factions[k].kit) if (!M[d]) bad.push(k + ' kit ' + d);
  Object.assign(S.buffs, { majesty: ['crown', 'Величие', 'По вам бьют на 3 кубика хуже'], marble: ['stone', 'Мраморная плоть', 'Каждый удар слабее на 3'] });
  const q = S.ask.find(q => q.id === 'r15'); if (q) q.a = 'Живут дольше. Клан, ступень и вещи дают им то же, что и тебе. И голодают они так же.';
  return bad;
};
