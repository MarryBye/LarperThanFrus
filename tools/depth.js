// Special foes with what they shrug off and what they fear, people who watch, guards who warn, and the last hour after the choice on the roof. Used by tools/story.js
module.exports = (S, locks) => {
  const N = S.nodes, F = S.foes;
  // res: how much of a wound of this kind gets through; mind: chance that a foreign will takes hold
  Object.assign(F, {
    police: { model: 'police', name: 'Патрульный', s: '6 3 3 2 2 1 1 gun', w: 'pistol revolver' },
    lupine: { model: 'lupine', name: 'Люпин', s: '14 5 4 1 3 1 3 undead', w: '', do: 'howl rush', res: { gun: .6, blade: .7, fire: 1.6, mind: .5 } },
    gargoyle: { model: 'gargoyle', name: 'Горгулья', s: '12 5 2 1 1 1 2 undead', w: '', do: 'stone', res: { gun: .4, blade: .5, blunt: 1.6, fist: .8, mind: .4 } },
    surgeon: { model: 'surgeon', name: 'Хирург Цимисхи', s: '9 2 3 3 5 0 1 undead', w: 'blade', do: 'carve birth', res: { fire: 1.6, fist: .7 } },
    orderly: { model: 'orderly', name: 'Санитар-гуль', s: '8 4 2 1 1 0 2', w: 'hammer bat knuckles', res: { fist: .7, mind: .7 } },
    risen: { model: 'risen', name: 'Восставший', s: '8 4 1 1 1 0 2 undead', w: '', res: { gun: .5, blade: .8, blunt: 1.3, fire: 1.8, mind: 0 } },
    starveling: { model: 'starved', name: 'Обезумевший', s: '10 4 4 1 1 0 2 undead', w: '', do: 'rush', res: { fire: 1.5, mind: .5 } },
    court: { model: 'court', name: 'Страж Элизиума', s: '8 4 4 3 2 1 2 undead', w: 'katana machete revolver', res: { fire: 1.4, mind: .6 } },
    sheriff: { model: 'sheriff', name: 'Шериф', s: '13 5 4 3 2 1 2 undead', w: 'sword', res: { fire: 1.4, fist: .7, mind: .3 } },
    prince: { model: 'prince', name: 'Принц', s: '14 4 5 6 5 1 2 undead', w: 'sword', res: { fire: 1.4, gun: .7, mind: 0 } } });
  const res = (l, r) => { for (const k of l.split(' ')) F[k].res = Object.assign({}, r, F[k].res); };
  res('ratghoul', { fire: 1.5, mind: .8 }); res('fleshling', { blunt: .6, gun: .8, fire: 1.7, mind: 0 }); res('cultist', { mind: .3, fire: 1.2 }); res('hunter inquisition slayer', { mind: .5, fist: 1.2 }); res('inquisition_boss', { mind: .3, fire: .6 });
  res('anarch hound archon anarch_boss elders_boss', { fire: 1.4 }); res('archon elders_boss', { mind: .4 }); res('anarch_boss', { blunt: .7, mind: .5 }); res('drone agent', { mind: 0, blunt: 1.3, gun: .8 }); res('elders', { gun: .8 });
  for (const k of ['guard', 'police']) F[k].warn = 1;
  S.resist = { gun: ['Пули его почти не берут', 'Пули рвут его, как бумагу'], blade: ['Лезвие скользит', 'Лезвие входит слишком легко'], blunt: ['Удар вязнет', 'Что-то внутри ломается с хрустом'], fist: ['Кулаки ему нипочём', 'Кулак проходит глубже, чем должен'], fire: ['Огонь его не пугает', 'Он горит, как сухая бумага'], mind: ['Чужая воля соскальзывает с него', ''] };
  Object.assign(S.boss, { surgeon: { hp: 1.5, do: 'carve birth' }, sheriff: { hp: 2, do: 'rush quake' }, prince: { hp: 2.4, do: 'majesty mass edict cauldron' } });
  const M = (n, art, cd, r, d, fx) => ({ n, art, cd, r, d, fx });
  Object.assign(S.magic, {
    howl: M('Вой', 'Ярость', 4, 14, 'Воля, нужно 2, иначе Страх на 2 хода.', 'quake 8090b0'), stone: M('Каменная шкура', 'Висцератика', 3, 0, 'Броня +3 до следующего хода.', 'rise 909098'),
    carve: M('Лепка плоти', 'Изменчивость', 3, 8, 'Сила, нужно 2, иначе тяжёлая рана и слабые руки на 2 хода.', 'beam c07068'), edict: M('Указ', 'Доминирование', 4, 14, 'Принц зовёт стражу. Она приходит всегда.', 'rise d0a848') });

  // ---- the people
  const awe = [
    { if: 'clan:ventrue disc', t: 'Иди домой и забудь эту улицу.', fx: 'away' }, { if: 'clan:malkavian disc', t: 'Тебя здесь нет. И никогда не было.', fx: 'away' }, { if: 'clan:brujah disc', t: 'Дать ему почувствовать, кто здесь хищник', fx: 'away' },
    { if: 'clan:gangrel', icon: 'claws', t: 'Зарычать так, как не умеют люди', test: 'str 2', ok: 'civ_away', no: 'witness_no2' }, { t: 'Посоветовать уйти отсюда', test: 'cha 2', ok: 'civ_away', no: 'civ_stay' }];
  const talk = ['Извините, вы не местный? Тут ночью лучше не гулять. Люди пропадают. Хотя вы и сами какой-то... бледный.', null, null, null,
    'У вас руки ледяные. (Он прячет свою в карман.) Нет, ничего. Показалось.', 'Я на минуту вышел покурить. Уже час стою. Не хочется возвращаться, понимаете?', 'Моя сестра говорит, в этом районе светятся глаза. Я ей говорю: кошки. А вы как думаете?', 'Телефон сел. Вы не подскажете, который час? До рассвета ещё далеко?',
    'Тише. Слышали? Вот и я нет. Собаки весь вечер молчат.', 'Мне платят, чтобы я не задавал вопросов. Но у вас кровь на манжете.', 'Знаете, вы первый за ночь, кто на меня посмотрел. Спасибо. Наверное.', 'Я здесь работаю. Работал. Не знаю уже. А вы к кому?'];
  talk.forEach((t, i) => { N['civ' + i] = Object.assign({}, N['civ' + i] || {}, t ? { t } : {}, { o: [...((N['civ' + i] || {}).o || []), ...awe, { t: 'Пройти мимо' }] }); });
  Object.assign(N, {
    civ_away: { t: 'Да. Да, поздно уже. Спасибо. (Он уходит, не оборачиваясь, и очень старается не бежать.)', fx: 'away' }, civ_stay: { t: 'А вы мне кто? Я никуда не спешу.' }, witness_no2: { t: 'Господи... Что у вас с лицом?!', fx: 'panic' },
    watch: { t: 'Стоять. Дальше закрыто. Разворачивайтесь, и мы друг друга не видели.', o: [
      { t: 'Нас ждут внутри. Позвоните, если не верите.', test: 'cha 2', ok: 'watch_ok', no: 'watch_no' }, { if: 'item:keycard', icon: 'keycard', t: 'Показать ключ-карту', go: 'watch_ok' }, { if: 'clan:ventrue disc', t: 'Ты нас уже проверил.', go: 'watch_ok' }, { if: 'clan:malkavian disc', t: 'Здесь никого нет. Дежурь дальше.', go: 'watch_ok' },
      { t: 'Подойти вплотную и подождать, пока он отведёт глаза', test: 'str 3', ok: 'watch_fear', no: 'watch_no' }, { t: 'Заметить, что смена закончилась десять минут назад', test: 'wit 2', ok: 'watch_ok', no: 'watch_no' }, { t: 'Уходим, уходим', fx: 'backoff' }, { icon: 'attack', t: 'Напасть', fx: 'brawl' }] },
    watch_ok: { t: 'Ладно. Проходите. Только тихо, у нас проверка.', fx: 'pass' }, watch_fear: { t: 'Я... Я пойду покурю. Меня тут не было.', fx: 'pass' }, watch_no: { t: 'Очень смешно. Последний раз говорю по-хорошему.', fx: 'backoff' }, watch_pass: { t: 'Идите уже. Я вас не видел.' } });
  N.witness.o.splice(2, 0, { if: 'clan:brujah disc', t: 'Ты ничего не видел. Повтори.', go: 'witness_ok' }, { if: 'clan:malkavian disc', t: 'Это был сон. Просыпайся.', go: 'witness_ok' }, { if: 'clan:gangrel', icon: 'claws', t: 'Показать клыки: расскажешь, и я найду тебя', test: 'str 2', ok: 'witness_fear', no: 'witness_no' });
  N.witness_fear = { t: 'Никому. Клянусь. Никому!', fx: 'hush' };
  S.warns = ['Эй. Стоять. Сюда нельзя.', 'Вы как сюда прошли? Развернулись и вышли.', 'Документы. Или на выход, прямо сейчас.', 'Закрыто. Считаю до десяти, и мы друг друга не видели.'];
  Object.assign(S.trophies, { court: ['blood', 'vitae', 'sword', 'cane', 'suit', 'amulet'], lupine: ['heart', 'fur', 'blood'], gargoyle: ['amulet', 'blood', 'crown'], risen: ['ring', 'blood', 'scarf'], starved: ['blood', 'hoodie'], surgeon: ['blade', 'vitae', 'blood'], orderly: ['blood', 'blood', 'hammer', 'keycard'] });
  S.cast.watch = { talk: 'watch', again: 'watch', look: 'Рация на плече, рука у пояса. Он обычный человек на обычной смене.' };
  S.civs.push(['civ3', 'Таксист'], ['civ2', 'Студентка'], ['civ1', 'Командировочный'], ['civ4', 'Старик с собачьим поводком'], ['civ2', 'Официантка'], ['civ3', 'Грузчик']);
  for (const [k, v] of Object.entries({ club: 6, metro: 4, clinic: 3, refuge: 4, morgue: 4, forest: 2, flat: 5, station: 6, opera: 5 })) S.crowd[k] = S.crowd[k].replace(/^\d+/, v);

  // ---- more to search
  const G = { loot_pantry: ['За банками с огурцами пакет с красным крестом.', 'item:blood'], loot_tools: ['Среди ключей лежит бутылка с тряпкой. Тряпка сухая.', 'item:molotov'], loot_wallet: ['Чужой бумажник. Пропуск ещё действует.', 'item:keycard'], loot_nurse: ['Два пакета, четвёртая отрицательная. Кто-то копил.', 'item:blood item:blood'], loot_watch: ['Часы тикают в темноте. Стрелки идут верно.', 'item:watch'], loot_bible: ['В вырезанной Библии чётки. Кто-то перебирал их до нитки.', 'item:rosary'], loot_tool2: ['Инструмент разложен по размеру. Молоток тяжелее, чем кажется.', 'item:hammer'], loot_gang: ['Кастет в носке. Носок чистый.', 'item:knuckles'], loot_dust: ['Паутина. Паук обиделся.', ''], loot_photo2: ['Чужой отпуск, море, дети. Вы кладёте снимки обратно.', ''], loot_bite: ['Крыса успевает первой.', 'hp-1'], loot_cash: ['Деньги, которых вам давно не нужно.', ''] };
  for (const k in G) N[k] = { t: G[k][0], fx: G[k][1], once: 'Здесь уже пусто.' };
  for (const p in S.loot) S.loot[p].push(...Object.keys(G));
  for (const p of ['court', 'pier']) S.loot[p] = Object.keys(G).concat('loot_flask', 'loot_vest', 'loot_reliq');
  Object.assign(S.things, locks);

  // ---- the last hour
  S.places.court = { name: 'Дворец Принца', text: 'Элизиум. Здесь не проливают кровь. Почти.', enter: 'Дворец Принца не спит.', raid: 'court', goals: [{ t: 'Дойдите до тронного зала.' }] };
  S.places.pier = { name: 'Старый причал', text: 'Катер, туман и последние полчаса темноты.', enter: 'Причал скрипит под ногами.', raid: 'patron', goals: [{ t: 'Доберитесь до катера.' }] };
  Object.assign(S.gm, { fallen: 'Не хватило одной улицы.' });
  S.after = {
    prince: { place: 'court', to: 'prince', boss: 'patron', men: 'patron', friends: 'court', talk: 'prince_last', goal: 'Отнесите флешку Принцу. Чужие люди уже во дворце.', table: 'Вы везёте флешку домой. Но {boss} тоже умеет считать до рассвета, и у ворот дворца уже стоят чужие машины.', enter: 'Стража узнаёт вас и расступается. Внутри стреляют. Люди {whose} пришли за тем, что лежит у вас в кармане.' },
    monster: { place: 'court', to: 'prince', boss: 'prince sheriff', men: 'court', kill: 1, goal: 'Убейте Принца.', table: 'Список короткий, и последнее имя в нём знает весь город. {party}, до дворца двадцать минут. Никто не выйдет вам навстречу с цветами.', enter: 'Ворота дворца открыты. Он ждёт. Он всегда знал, что это будете вы.' },
    anarch: { place: 'court', to: 'prince', boss: 'prince sheriff', men: 'court', thin: 1, kill: 1, goal: 'Анархи ждут у ворот. Снимите корону с Принца.', table: 'Анархи смотрят запись стоя. Потом кто-то заводит мотор, и за ним ещё сорок. Корона не падает сама, {party}. Её снимают.', enter: 'Половина стражи уже дерётся на улице с Анархами. Вторая половина между вами и троном.' },
    elder: { place: 'court', to: 'prince', boss: 'prince', men: 'court', thin: 1, kill: 1, goal: 'Старший идёт домой. Расчистите ему путь к трону.', table: 'Он идёт пешком, босой, и машины уступают ему дорогу. «Мой сын живёт недалеко», говорит он. Вы идёте следом.', enter: 'Стражники постарше опускаются на колени, увидев, кто пришёл с вами. Молодые не знают этого лица. Им придётся объяснить.' },
    dawn: { place: 'pier', to: 'exit_pier', boss: 'patron', men: 'patron', escort: 1, goal: 'Доведите Маркуса живым до катера.', table: 'Маркус жив и свободен, а значит, его хотят убить все. {party}, на старом причале ждёт катер. Полчаса темноты и сто метров досок.', enter: 'Маркус жмётся к вам и считает шаги вслух. Между складами кто-то докурил и бросил окурок в воду.' },
    betrayal: { place: 'pier', to: 'exit_pier', boss: 'sheriff', men: 'hound', goal: 'Уйдите из города до рассвета. Катер в конце причала.', table: 'Флешка у вас, и об этом уже знают. Шериф Принца не звонит заранее. {party}, из города остался один выход, и он пахнет рыбой.', enter: 'Гончие шерифа пришли раньше вас. Они не прячутся: им нравится, когда их видно.' },
    train: { place: 'station', to: 'zoya', boss: 'patron', men: 'patron', escort: 1, goal: 'Доведите Маркуса до поезда 6:10.', table: 'Поезд 6:10 никого не ждёт. Маркус сидит сзади и держит в руках билет, который купил год назад. {party}, люди {whose} тоже знают расписание.', enter: 'Вокзал почти пуст. Почти. У касс стоят люди без багажа, и все они смотрят на Маркуса.' },
    premiere: { place: 'pavilion', to: 'director', boss: 'patron', men: 'patron', goal: 'Донесите запись до Аделины Рейн.', table: 'Аделина Рейн уже зарядила проектор. {party}, осталось привезти ей плёнку. Люди {whose} не любят кино.', enter: 'На студии горит свет. Дубль последний: вы, запись и те, кому не досталось ролей.' },
    rats: { place: 'metro', to: 'broker', boss: 'patron', men: 'patron', goal: 'Донесите флешку до Крысолова.', table: 'Архив Крысолова стоит под землёй, и провод туда один. {party}, придётся спуститься самим. За вами спускаются ещё чьи-то шаги.', enter: 'Крысы бегут вам навстречу. Крысы никогда не бегут навстречу просто так.' } };
  Object.assign(S.cast, { prince: { s: '14 4 5 6 5 1 2 undead', talk: 'prince_wait', again: 'prince_wait', look: 'Принц. Он не встаёт. Встают все остальные.' } });
  Object.assign(N, {
    prince_wait: { t: 'Сначала выведите из моего дома посторонних.' },
    prince_last: { who: 'Принц', t: 'Он протягивает руку и ждёт. Перстень на пальце старше этого города. «Вы принесли её мне. Не копию. Не обещание. Не рассказ о том, как вы её почти достали».', o: [{ icon: 'flash', t: 'Отдать флешку', fx: 'end:prince' }, { icon: 'attack', t: 'Ударить первым', go: 'prince_fight' }] },
    prince_fight: { who: 'Принц', t: '«Вот как, говорит он без удивления. Тогда закройте двери».', fx: 'treason' },
    marcus_run: { t: 'Я рядом. Я не отстаю. (Он отстаёт.) Скажи, там правда есть кому открыть дверь?', o: [{ t: 'Правда. Иди за нами.' }, { t: 'Пригнись и молчи.' }] } });
  S.endings.fallen = { title: 'Последний час', t: 'Вы сделали выбор, и город сделал свой. До цели оставалась одна дверь, может быть, две. {party}, утром дворник подметёт пепел и не заметит, что он ещё тёплый.' };
  S.endings.orphan = { title: 'Не довезли', t: 'Маркус лежит на спине и смотрит вверх, туда, где должно быть утро. Флешку вы сожгли у него в ладони, больше она никому не нужна. {party}, кто-то где-то держит для него дверь открытой. Ещё долго будет держать.' };
  S.epilogue.innocent = 'В городе расклеивают листовки с лицами пропавших. Люди с этих листовок просто шли домой.';
  // the map of the night gets one more step
  S.cols.splice(6, 0, 'Последний час'); for (const t of S.tree) if (t.id.startsWith('end:')) t.col = 7;
  S.tree.push({ id: 'p:court', col: 6, name: 'Дворец Принца', ic: 'dominate', d: 'Дорога к трону.', from: ['p:roof'], sub: [['f:dead_prince', 'Дойти до Принца с оружием'], ['f:dead_sheriff', 'Пройти мимо Шерифа']] }, { id: 'p:pier', col: 6, name: 'Старый причал', ic: 'leave', d: 'Последний выход из города.', from: ['p:roof'], sub: [['f:pier_marcus', 'Посадить Маркуса на катер']] },
    { id: 'end:fallen', col: 7, name: 'Последний час', ic: 'end', d: 'Пасть, не дойдя.', from: ['p:court', 'p:pier'], sub: [] }, { id: 'end:orphan', col: 7, name: 'Не довезли', ic: 'skull', d: 'Потерять Маркуса в дороге.', from: ['p:pier'], sub: [] });
  for (const t of S.tree) { if (/^end:(camarilla|throne|anarch|monster|elder)$/.test(t.id)) t.from = t.from.filter(q => q !== 'p:roof').concat('p:court'); if (/^end:(dawn|betrayal)$/.test(t.id)) t.from = t.from.filter(q => q !== 'p:roof').concat('p:pier'); }
  S.ask.push({ id: 'r16', tab: 'rules', q: 'Почему на него не действует?', a: 'Камень не режут, мёртвых не уговаривают. У каждого врага своя кожа. Попробуй другое оружие и слушай, как оно входит.' }, { id: 'r17', tab: 'rules', q: 'Что делать со свидетелями?', a: 'Их можно уговорить, прогнать или заставить забыть. Можно и убить. Город считает и такие ответы.' });
  const bad = []; for (const k in F) for (const m of (F[k].do || '').split(' ').filter(Boolean)) if (!S.magic[m]) bad.push(k + ' ' + m); for (const k in S.boss) for (const m of S.boss[k].do.split(' ')) if (!S.magic[m]) bad.push(k + ' ' + m); for (const k in S.after) if (!S.places[S.after[k].place]) bad.push(k); if (bad.length) throw new Error(bad.join(', '));
};
