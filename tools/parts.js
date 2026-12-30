// What can be fixed to a weapon, what a thing asks of its owner, the dots of a character, and the words of the quest panel. Used by tools/story.js last.
// A new part: a line p(...) here, its picture in Things.java under the same id. A new side quest: a line in S.sides. A dot of another price: S.dots.
module.exports = S => {
  const bad = [], G = S.gear, N = S.nodes;
  // ---------------------------------------------------------------- places on a weapon
  S.mounts = { muzzle: 'Надульник', sight: 'Прицел', mag: 'Боезапас', stock: 'Приклад', grip: 'Рукоять', head: 'Навершие', edge: 'Лезвие', wrap: 'Обмотка' };
  const at = { pistol: 'muzzle sight mag stock grip', revolver: 'sight grip', uzi: 'muzzle sight mag stock', smg: 'muzzle sight mag stock grip', auto: 'muzzle sight mag stock grip', tommy: 'muzzle mag stock grip', rifle: 'muzzle sight mag stock', shotgun: 'muzzle sight mag stock', sawn: 'muzzle mag grip', dragon: 'muzzle mag stock', crossbow: 'sight mag stock',
    bat: 'head wrap', hammer: 'head wrap', sledge: 'head wrap', cane: 'head wrap', knuckles: 'head', blade: 'edge wrap', dagger: 'edge wrap', katana: 'edge wrap', sword: 'edge wrap', machete: 'edge wrap', axe: 'edge wrap', fireaxe: 'edge wrap' };
  for (const k in G) if (G[k].slot < 2 && !at[k]) bad.push('no places on ' + k);
  for (const k in at) if (G[k]) G[k].at = at[k]; else bad.push('places on nothing ' + k);
  // numbers of a part count on its own weapon; aim and edge go into the common limit of dice from things. No part gives a move.
  Object.assign(S.affix, {
    view: { of: '', t: 'Укрытие спасает врага реже, на 10% за очко', on: '', n: 1 }, bore: { of: '', t: 'Пробивает брони', on: '', n: 1 }, mag: { of: '', t: 'Умение оружия готово раньше, ходов', on: '', n: 1 },
    kick: { of: '', t: 'Серии и очереди точнее, кубиков', on: '', n: 1 }, light: { of: '', t: 'Легче: нужная Сила меньше', on: '', n: 1 }, cut: { of: '', t: 'Рвёт плоть: смертным урон целиком', on: '', n: 1 },
  });
  // the most that all parts of one weapon give together
  S.limits = { dmg: 1, aim: 1, edge: 1, view: 3, bore: 2, mag: 1, kick: 1, light: 1, cut: 1, quiet: 1, leech: 1 };
  // id, place, name, weapons, what it gives, what every rank of rarity adds, price, words. max: a home-made thing never gets better; min: nobody makes a bad one
  const p = (id, mod, name, on, own, up, price, d, o) => {
    if (G[id]) bad.push('gear twice ' + id); G[id] = Object.assign({ name, slot: 9, mod, on, own, up, price, do: '', d }, o);
    for (const w of on.split(' ')) if (!at[w] || !at[w].split(' ').includes(mod)) bad.push(id + ' does not fit ' + w); for (const q of [own, ...up]) for (const k in q) if (!S.affix[k]) bad.push(id + ' ' + k);
  };
  p('bottle', 'muzzle', 'Бутылка с ватой', 'pistol uzi', { quiet: 1 }, [], 6, 'Пластик, вата, пять витков изоленты. На один вечер хватит.', { max: 0 });
  p('silencer', 'muzzle', 'Глушитель', 'pistol uzi smg auto rifle', { quiet: 1 }, [{ view: 1 }, { aim: 1 }, { dmg: 1 }], 26, 'Резьба свежая, нагар старый. Щелчок вместо выстрела.');
  p('brake', 'muzzle', 'Дульный тормоз', 'pistol uzi smg auto tommy rifle', { view: 1 }, [{ kick: 1 }, { dmg: 1 }, { bore: 1 }], 20, 'Стальные рёбра. Пламя уходит вбок, ствол остаётся на месте.');
  p('choke', 'muzzle', 'Чоковая насадка', 'shotgun sawn dragon', { view: 1 }, [{ bore: 1 }, { dmg: 1 }, { view: 1 }], 18, 'Собирает дробь в кулак. Кулак выходит увесистый.');
  p('laser', 'sight', 'Лазерная указка', 'pistol revolver uzi smg', { view: 1 }, [{ aim: 1 }], 10, 'Из зоомагазина. Кошка была против.', { max: 1 });
  p('redsight', 'sight', 'Коллиматор', 'pistol revolver uzi smg shotgun auto crossbow', { view: 1 }, [{ aim: 1 }, { view: 1 }, { bore: 1 }], 24, 'Красная точка в стекле. Она не дрожит, даже если дрожат руки.');
  p('scope', 'sight', 'Оптический прицел', 'rifle auto crossbow', { view: 2 }, [{ aim: 1 }, { bore: 1 }, { dmg: 1 }], 32, 'Четыре крата. На резинке наглазника чья-то ресница.');
  p('longmag', 'mag', 'Удлинённый магазин', 'pistol uzi smg auto rifle', { mag: 1 }, [{ kick: 1 }, { dmg: 1 }, { bore: 1 }], 22, 'Торчит ниже ладони. Пружина тугая, пальцы помнят каждую.');
  p('drum', 'mag', 'Барабан на сотню', 'tommy', { mag: 1 }, [{ kick: 1 }, { dmg: 1 }, { bore: 1 }], 28, 'Тяжёлый, как консервная банка с гвоздями. Гремит так же.');
  p('saddle', 'mag', 'Патронташ на ствол', 'shotgun sawn dragon', { mag: 1 }, [{ bore: 1 }, { dmg: 1 }, { kick: 1 }], 16, 'Шесть петель, шесть красных гильз. Одна подписана.');
  p('quiver', 'mag', 'Обойма для болтов', 'crossbow', { mag: 1 }, [{ bore: 1 }, { dmg: 1 }, { aim: 1 }], 18, 'Жестяной короб под ложем. Осина пахнет даже сквозь железо.');
  p('foldstock', 'stock', 'Складной приклад', 'pistol uzi smg', { kick: 1 }, [{ view: 1 }, { aim: 1 }, { dmg: 1 }], 18, 'Гнутая проволока и шарнир. Раскрывается с тем самым звуком.');
  p('pad', 'stock', 'Затыльник с пружиной', 'shotgun auto tommy rifle dragon crossbow', { light: 1 }, [{ kick: 1 }, { aim: 1 }, { dmg: 1 }], 18, 'Резина и пружина от дивана. Плечо скажет спасибо.');
  p('foregrip', 'grip', 'Передняя рукоять', 'smg auto tommy', { kick: 1 }, [{ view: 1 }, { aim: 1 }, { light: 1 }], 18, 'Ручка от дрели. Сидит так, будто всегда была здесь.');
  p('pearl', 'grip', 'Накладки на рукоять', 'pistol revolver sawn', { kick: 1 }, [{ aim: 1 }, { cha: 1 }, { dmg: 1 }], 20, 'Перламутр с трещиной. Прежний хозяин держал крепко.');
  p('nails', 'head', 'Горсть гвоздей', 'bat', { cut: 1 }, [{ bore: 1 }, { dmg: 1 }, { edge: 1 }], 5, 'Сотка, ржавые, погнутые. Пара ударов молотком, и готово.');
  p('wire', 'head', 'Колючая проволока', 'bat hammer sledge', { bore: 1 }, [{ cut: 1 }, { dmg: 1 }, { leech: 1 }], 8, 'Моток с забора воинской части. На шипе остался клочок сукна.');
  p('cog', 'head', 'Велосипедная звезда', 'bat hammer sledge', { dmg: 1, light: -1 }, [{ bore: 1 }, { cut: 1 }, { edge: 1 }], 9, 'Сорок восемь зубьев, один сколот. Прикручивается двумя болтами.');
  p('studs', 'head', 'Приваренные шипы', 'knuckles cane', { bore: 1 }, [{ cut: 1 }, { dmg: 1 }, { leech: 1 }], 12, 'Обрезки арматуры и чья-то неровная сварка.');
  p('whet', 'edge', 'Точильный камень', 'blade dagger katana sword machete axe fireaxe', { bore: 1 }, [{ edge: 1 }, { dmg: 1 }, { bore: 1 }], 8, 'Серый брусок, протёртый посередине. Звук слышно через стену.');
  p('saw', 'edge', 'Полотно от пилы', 'blade machete axe fireaxe', { dmg: 1, edge: -1 }, [{ edge: 1 }, { bore: 1 }, { leech: 1 }], 9, 'Приклёпано вдоль лезвия, зубьями наружу. Уродливо и доходчиво.');
  p('silver', 'edge', 'Серебряная кромка', 'blade dagger katana sword', { bore: 1 }, [{ dmg: 1 }, { edge: 1 }, { leech: 1 }], 30, 'Столовое серебро, расплавленное в кофейной турке. На спуске видна буква «А».', { min: 1 });
  p('tape', 'wrap', 'Моток изоленты', 'bat hammer sledge machete axe fireaxe blade', { light: 1 }, [{ kick: 1 }, { edge: 1 }, { steps: 1 }], 4, 'Синяя. Держит всё, кроме обещаний.');
  p('braid', 'wrap', 'Кожаная оплётка', 'katana sword dagger cane knuckles blade'.replace(' knuckles', ''), { kick: 1 }, [{ edge: 1 }, { steps: 1 }, { leech: 1 }], 14, 'Чёрный шнур, узлы через один. Пахнет воском и рукой.');
  S.kinds[8] = 'Кольцо'; S.kinds[9] = 'Улучшение оружия';
  S.make = ['кустарная работа', 'заводская работа', 'армейский заказ', 'работа мастера'];
  for (const w in at) for (const m of at[w].split(' ')) if (!Object.values(G).some(g => g.slot === 9 && g.mod === m && g.on.split(' ').includes(w))) bad.push('nothing for ' + m + ' of ' + w);
  // ---------------------------------------------------------------- who sells them, where they lie
  const sell = { club: 'bottle silencer longmag laser foldstock pearl nails studs', metro: 'nails tape wire cog bottle whet braid', station: 'drum brake foregrip redsight longmag saddle pad', morgue: 'saw whet tape', opera: 'braid silver pearl studs whet', forest: 'scope quiver choke saddle pad wire whet' };
  for (const f of S.fences) { f.parts = sell[f.place]; f.pn = f.place === 'station' || f.place === 'club' ? 3 : 2; for (const k of (f.parts || '').split(' ')) if (!G[k]) bad.push(f.id + ' ' + k); }
  const box = (id, t, fx, ...where) => { N[id] = { t, fx, once: 'Здесь уже пусто.' }; for (const w of where) S.loot[w].push(id); };
  box('loot_nails', 'Жестяная банка. Гвозди, свёрла, чья-то коронка.', 'item:nails', 'club', 'morgue', 'den'); box('loot_cog', 'Половина велосипеда. Вторую, видимо, доели.', 'item:cog', 'metro', 'flat', 'street');
  box('loot_wire', 'Моток колючей проволоки в мешке. Мешок проигрывает.', 'item:wire', 'forest', 'pier', 'bridge'); box('loot_whet', 'Точильный брусок в тряпице. Рядом ничего острого. Странно.', 'item:whet', 'clinic', 'opera', 'refuge'); box('loot_tape', 'Синяя изолента, начатый моток. Кто-то чинил всё подряд.', 'item:tape', 'station', 'clinic', 'aurora');
  // how often: of a hundred. weapon and wear of an ordinary foe, a trophy that can be worn, a part on his weapon; the same for those with a name; what lies in a hiding place
  S.drop = { weapon: 7, wear: 16, trophy: 30, part: 16, boss: 40, box: 45 };
  // ---------------------------------------------------------------- what a thing asks: level by rarity; dots of the skill of a weapon by rarity (each missing one costs a die, two at most)
  S.asks = { level: [1, 1, 2, 3], skill: [0, 1, 2, 3] };
  // ---------------------------------------------------------------- dots. up: the step of the blood that lets one buy this dot (first number: the first dot); cost: experience of the book for the new level
  S.dots = { trait: { up: [1, 1, 2, 3, 5], cost: 5 }, skill: { up: [1, 2, 3, 4, 5], cost: 3 }, art: { cost: 5 } };
  const keep = {}, words = o => o.t.replace(/^[^.]*\. /, '');
  for (const o of N.grow.o.concat(N.grow_art.o)) { const m = (o.fx || '').match(/^grow:(\w+)/); if (m) keep[m[1]] = { icon: o.icon, t: m[1] === 'rest' ? 'Зверь ложится у ног.' : words(o) }; }
  Object.assign(keep, { stealth: { icon: 'sneak', t: 'Половицы молчат под тобой.' }, will: { icon: 'focus', t: 'Зверь тоже умеет слушаться.' } });
  S.grow = keep; delete N.grow; delete N.grow_art;
  for (const k of 'str dex cha wit hp rest guns melee brawl stealth will'.split(' ')) if (!S.grow[k]) bad.push('no words for a dot of ' + k);
  S.traits = [['Сила', 'str', 'Удары, тяжёлое оружие, здоровье.'], ['Ловкость', 'dex', 'Выстрелы, шаги, очередь в бою.'], ['Харизма', 'cha', 'Разговоры, цены, Присутствие.'], ['Смекалка', 'wit', 'Замки, тайники, Прорицание.'], ['Выносливость', 'hp', 'Здоровье: +5 за точку.']];
  // ---------------------------------------------------------------- the quest panel: only what the party already knows
  S.quest = { name: 'Флешка Маркуса', why: 'Гуль Маркус украл у Принца запись охоты. Увидят её люди, и Маскараду конец. Найдите его до рассвета.', table: 'Решите за столом, куда ехать.', plan: 'Решите, как войти на крышу «Олимпа».', wait: 'Говорит Рассказчик.',
    why_at: {
      club: 'Маркуса видели здесь последним. Спросите бармена Рокса.', metro: 'Крысолов торгует чужими тайнами. Он может знать, где Маркус.', forest: 'У старой часовни видели его машину. Там он что-то прятал.', clinic: 'Здесь Маркусу сделали новое лицо. Кто-то за это заплатил.',
      flat: 'Он прожил здесь тридцать лет.', station: 'Ради камеры хранения он рискнул вернуться в город.', opera: 'Через кассу Оперы прошли деньги за его побег.', roof: 'Маркус ждёт вертолёт. Флешка у него.', womb: 'Стены сжимаются. Выход где-то на севере.',
      morgue: 'Мёртвые этой ночи ждут здесь тех, кто их убил.', refuge: 'Здесь прячутся те, кого вы отпустили. Они позвали вас сами.', pavilion: 'Павильон, где кто-то построил ваш зал Элизиума.', aurora: 'Здесь сидят те, кто слушает город. На их карте отмечены ваши.', crypt: 'Под погребом Принца кого-то заперли в 1911 году.',
      hearth: 'Дороги назад не видно. Впереди один огонь.', street: 'Вас перехватили по дороге. Объезда нет.' },
    last: 'Последний час ночи.' };
  for (const k in S.places) if (!S.quest.why_at[k] && !Object.values(S.after).some(a => a.place === k)) bad.push('no reason to be in ' + k);
  // if: when it is known, off: when it is over. low: kept in the full list only
  S.sides = [
    { id: 'prince_note', if: 'prince_note', t: 'Заметка Принца', d: 'На программке из его ложи: «М. заслужил отдых. Подумать».', low: 1 },
    { id: 'liza', if: 'clue:story', off: 'marcus_met', t: 'Дочь Маркуса', d: 'У Маркуса есть дочь, Лиза. Ей девять.', icon: 'cha' },
    { id: 'photo', if: 'liza_photo', off: 'marcus_met', t: 'Снимок с качелями', d: 'Вы забрали из квартиры снимок Лизы.', icon: 'search', low: 1 },
    { id: 'debt', if: 'debt', t: 'Долг Крысолову', d: 'Он записал долг и обещал однажды прийти за услугой.', icon: 'wit' },
    { id: 'friends', if: 'friends', off: 'marcus_met', t: 'Свои среди охраны', d: 'Вера позвонила двоим из охраны «Олимпа».', icon: 'mercy' },
    { id: 'scout', if: 'scout_friend', off: 'marcus_met', t: 'Просьба разведчицы', d: 'Ива из Анархов просит отдать флешку тому, кто назовёт на крыше её имя.', icon: 'open' },
    { id: 'premiere', if: 'premiere', off: 'marcus_met', t: 'Премьера до рассвета', d: 'Режиссёр из Павильона ждёт запись и обещает снять её как плохое кино.', icon: 'camera' },
    { id: 'line', if: 'aurora_line', off: 'marcus_met', t: 'Голос «Авроры»', d: 'Охотники ответили: «Олимп, принято». Они ждут вашего сигнала перед рассветом.', icon: 'dossier' },
    { id: 'guest', if: 'aurora_free', off: 'marcus_met', t: 'Освобождённый пленник', d: 'Узник бункера обещал прийти на крышу раньше вас.', icon: 'mercy' },
    { id: 'elder', if: 'elder_awake', off: 'marcus_met', t: 'Тот, кто проснулся', d: 'Старший из погреба 1911 года свободен и помнит вас.', icon: 'skull' },
    { id: 'story', if: 'leshek_spare', t: 'Рассказ для Лэшика', d: 'Он ждёт рассказ, когда всё кончится.', icon: 'talk', low: 1 },
    { id: 'gift', if: 'bara_gift', off: 'marcus_met', t: 'Встреча у бочки', d: 'Вы вернулись оттуда, где горел один огонь. Флешка уже у вас.', icon: 'blood' },
  ];
  // the narrator's own words about dots and parts
  S.ask.push({ id: 'r19', tab: 'rules', q: 'Как расти?', a: 'За победы идёт опыт, за опыт ступень крови, каждая дороже прошлой. На ступени выбираешь одно: точку в листе или умение. Высокие точки только за старшую кровь. Лист на клавише K.' },
    { id: 'r20', tab: 'rules', q: 'Что крепят на оружие?', a: 'Глушители, прицелы, магазины, приклады. На биту гвозди. Правой кнопкой по оружию, потом «Модифицировать». С чужого тоже можно снять, если хозяин уже лежит.' });
  return bad;
};
