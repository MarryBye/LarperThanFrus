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
  const talk = ['Вы не местный, да? Тут по ночам не ходят, люди пропадают. А вы... вам плохо, что ли? Бледный такой.', null, null, null,
    'Ого, у вас руки ледяные. (Прячет свою в карман.) Не, ничего. Показалось.', 'Вышел на минуту покурить, уже час стою. Не могу туда обратно, понимаете?', 'Сестра говорит, в этом районе глаза светятся. Я говорю, кошки это. Ну а кто ещё?', 'Телефон сел. Времени сколько, не подскажете? Светает во сколько сейчас?',
    'Слышите? Собаки весь вечер молчат. У нас тут три двора собак.', 'Мне за вопросы не платят, но у вас кровь на рукаве.', 'Вы первый за ночь, кто не отвернулся. Ну, спасибо. Наверное.', 'Я тут работаю. Или уже нет, не знаю, директор трубку не берёт. А вы к кому?'];
  talk.forEach((t, i) => { N['civ' + i] = Object.assign({}, N['civ' + i] || {}, t ? { t } : {}, { o: [...((N['civ' + i] || {}).o || []), ...awe, { t: 'Пройти мимо' }] }); });
  Object.assign(N, {
    civ_away: { t: 'Да. Да, поздно уже. Спасибо. (Он уходит быстрым шагом и ни разу не оглядывается.)', fx: 'away' }, civ_stay: { t: 'А вы мне кто? Никуда я не пойду.' }, witness_no2: { t: 'Господи... Что у вас с лицом?!', fx: 'panic' },
    watch: { t: 'Стоять. Сюда нельзя. Развернулись и пошли, а я вас не видел.', o: [
      { t: 'Нас ждут внутри. Позвоните, если не верите.', test: 'cha 2', ok: 'watch_ok', no: 'watch_no' }, { if: 'item:keycard', icon: 'keycard', t: 'Показать ключ-карту', go: 'watch_ok' }, { if: 'clan:ventrue disc', t: 'Ты нас уже проверил.', go: 'watch_ok' }, { if: 'clan:malkavian disc', t: 'Здесь никого нет. Дежурь дальше.', go: 'watch_ok' },
      { t: 'Подойти вплотную и подождать, пока он отведёт глаза', test: 'str 3', ok: 'watch_fear', no: 'watch_no' }, { t: 'Заметить, что смена закончилась десять минут назад', test: 'wit 2', ok: 'watch_ok', no: 'watch_no' }, { t: 'Уходим, уходим', fx: 'backoff' }, { icon: 'attack', t: 'Напасть', fx: 'brawl' }] },
    watch_ok: { t: 'Ладно, идите. Только тихо, у нас проверка.', fx: 'pass' }, watch_fear: { t: 'Я... я покурить. Меня тут не было.', fx: 'pass' }, watch_no: { t: 'Очень смешно. Последний раз по-хорошему говорю.', fx: 'backoff' }, watch_pass: { t: 'Да идите уже.' } });
  N.witness.o.splice(2, 0, { if: 'clan:brujah disc', t: 'Ты ничего не видел. Повтори.', go: 'witness_ok' }, { if: 'clan:malkavian disc', t: 'Это был сон. Просыпайся.', go: 'witness_ok' }, { if: 'clan:gangrel', icon: 'claws', t: 'Показать клыки: расскажешь, и я найду тебя', test: 'str 2', ok: 'witness_fear', no: 'witness_no' });
  N.witness.o.splice(N.witness.o.length - 1, 0, { t: 'Расскажи. Кто ж тебе поверит?', test: 'cha 2', ok: 'witness_ok', no: 'witness_no' }, { icon: 'attack', t: 'Взять за воротник: молчи, целее будешь', test: 'str 2', ok: 'witness_fear', no: 'witness_no' });
  N.witness_plain = { t: 'Вы его убили! Насмерть! Не подходите, я звоню в полицию!', o: [{ if: 'cash:30', icon: 'cash', t: 'Дать 30: «Ты сегодня сидел дома»', fx: 'pay:30', go: 'witness_paid' }, { t: 'Он первый полез. Хочешь потом по судам ходить?', test: 'cha 1', ok: 'witness_paid', no: 'witness_no' }, { icon: 'attack', t: 'Позвонишь, ляжешь рядом', test: 'str 2', ok: 'witness_fear', no: 'witness_no' }, { if: 'clan:ventrue disc', t: 'Забудь. Иди домой.', go: 'witness_ok' }, { if: 'clan:malkavian disc', t: 'Это был сон. Просыпайся.', go: 'witness_ok' }, { if: 'clan:brujah disc', t: 'Ты ничего не видел. Повтори.', go: 'witness_ok' }, { t: 'Пусть бежит' }] };
  N.witness_paid = { t: 'Дома. Весь вечер. Телевизор смотрел. Всё, меня нет.', fx: 'hush' };
  N.witness_fear = { t: 'Никому. Клянусь. Никому!', fx: 'hush' };
  S.warns = ['Эй. Стоять. Сюда нельзя.', 'Вы как сюда прошли? Развернулись и вышли.', 'Документы. Или на выход, прямо сейчас.', 'Закрыто. Считаю до десяти, и мы друг друга не видели.'];
  Object.assign(S.trophies, { court: ['blood', 'vitae', 'sword', 'cane', 'suit', 'amulet'], lupine: ['heart', 'fur', 'blood'], gargoyle: ['amulet', 'blood', 'crown'], risen: ['ring', 'blood', 'scarf'], starved: ['blood', 'hoodie'], surgeon: ['blade', 'vitae', 'blood'], orderly: ['blood', 'blood', 'hammer', 'keycard'] });
  S.cast.watch = { talk: 'watch', again: 'watch', look: 'Рация на плече, рука у пояса. Он обычный человек на обычной смене.' };
  S.civs.push(['civ3', 'Таксист'], ['civ2', 'Студентка'], ['civ1', 'Командировочный'], ['civ4', 'Старик с собачьим поводком'], ['civ2', 'Официантка'], ['civ3', 'Грузчик']);
  for (const [k, v] of Object.entries({ club: 6, metro: 4, clinic: 3, refuge: 4, morgue: 4, forest: 2, flat: 5, station: 6, opera: 5 })) S.crowd[k] = S.crowd[k].replace(/^\d+/, v);

  // ---- more to search
  const G = { loot_pantry: ['За банками с огурцами пакет крови с красным крестом.', 'item:blood'], loot_tools: ['Среди ключей лежит бутылка с тряпкой. Тряпка сухая.', 'item:molotov'], loot_wallet: ['Чужой бумажник. Пропуск ещё действует.', 'item:keycard'], loot_nurse: ['Два пакета, четвёртая отрицательная. Кто-то копил.', 'item:blood item:blood'], loot_watch: ['Часы тикают в темноте. Стрелки идут верно.', 'item:watch'], loot_bible: ['В вырезанной Библии лежат чётки, затёртые до нитки.', 'item:rosary'], loot_tool2: ['Инструмент разложен по размеру. Молоток тяжёлый.', 'item:hammer'], loot_gang: ['Кастет в носке. Носок, к счастью, чистый.', 'item:knuckles'], loot_dust: ['Паутина и паук.', ''], loot_photo2: ['Чужой отпуск, море, дети. Вы кладёте снимки обратно.', ''], loot_bite: ['Кто-то там был. Крыса.', 'hp-1'], loot_cash: ['Немного денег. Вам они без надобности.', ''] };
  for (const k in G) N[k] = { t: G[k][0], fx: G[k][1], once: 'Здесь уже пусто.' };
  for (const p in S.loot) S.loot[p].push(...Object.keys(G));
  for (const p of ['court', 'pier']) S.loot[p] = Object.keys(G).concat('loot_flask', 'loot_vest', 'loot_reliq');
  Object.assign(S.things, locks);

  // ---- the last hour
  S.places.court = { name: 'Дворец Принца', text: 'Элизиум. Кровь здесь не проливают. По правилам.', enter: 'Дворец Принца. Свет горит во всех окнах.', raid: 'court', goals: [{ t: 'Дойдите до тронного зала.' }] };
  S.places.pier = { name: 'Старый причал', text: 'Катер, туман и последние полчаса темноты.', enter: 'Причал. Доски скользкие.', raid: 'patron', goals: [{ t: 'Доберитесь до катера.' }] };
  Object.assign(S.gm, { fallen: 'Одной улицы не хватило. Обидно.' });
  S.after = {
    prince: { place: 'court', to: 'prince', boss: 'patron', men: 'patron', friends: 'court', talk: 'prince_last', goal: 'Отнесите флешку Принцу. Чужие люди уже во дворце.', table: 'Везёте флешку домой. Только {boss} тоже знает, во сколько рассвет, и у ворот дворца стоят чужие машины.', enter: 'Стража узнала вас и пропускает. Внутри стреляют. Люди {whose} пришли за флешкой.' },
    monster: { place: 'court', to: 'prince', boss: 'prince sheriff', men: 'court', kill: 1, goal: 'Убейте Принца.', table: 'Список короткий. Последним в нём Принц. {party}, до дворца двадцать минут.', enter: 'Ворота дворца открыты. Он вас ждёт, и давно.' },
    anarch: { place: 'court', to: 'prince', boss: 'prince sheriff', men: 'court', thin: 1, kill: 1, goal: 'Анархи ждут у ворот. Снимите корону с Принца.', table: 'Анархи смотрят запись стоя. Потом кто-то заводит мотор, и за ним ещё сорок. Корона не падает сама, {party}. Её снимают.', enter: 'Половина стражи уже дерётся на улице с Анархами. Вторая половина между вами и троном.' },
    elder: { place: 'court', to: 'prince', boss: 'prince', men: 'court', thin: 1, kill: 1, goal: 'Старший идёт домой. Расчистите ему путь к трону.', table: 'Он идёт пешком, босиком, машины его объезжают. «Мой сын живёт недалеко». Вы идёте следом.', enter: 'Старые стражники увидели, кто с вами, и встали на колени. Молодые его в лицо не знают. Им объяснят.' },
    dawn: { place: 'pier', to: 'exit_pier', boss: 'patron', men: 'patron', escort: 1, goal: 'Доведите Маркуса живым до катера.', table: 'Маркус жив и свободен, так что убить его хотят все. {party}, на старом причале ждёт катер. У вас полчаса темноты.', enter: 'Маркус жмётся к вам и считает шаги. Между складами кто-то бросил окурок в воду.' },
    betrayal: { place: 'pier', to: 'exit_pier', boss: 'sheriff', men: 'hound', goal: 'Уйдите из города до рассвета. Катер в конце причала.', table: 'Флешка у вас, и об этом уже знают. Шериф Принца не звонит заранее. {party}, из города остался один выход, и он пахнет рыбой.', enter: 'Гончие шерифа пришли раньше вас. Они не прячутся: им нравится, когда их видно.' },
    train: { place: 'station', to: 'zoya', boss: 'patron', men: 'patron', escort: 1, goal: 'Доведите Маркуса до поезда 6:10.', table: 'Поезд 6:10 ждать не будет. Маркус сидит сзади и мнёт билет, он его год назад купил. {party}, люди {whose} тоже умеют читать расписание.', enter: 'Вокзал почти пустой. У касс стоят люди без вещей и смотрят на Маркуса.' },
    premiere: { place: 'pavilion', to: 'director', boss: 'patron', men: 'patron', goal: 'Донесите запись до Аделины Рейн.', table: 'Аделина Рейн зарядила проектор. {party}, везите ей запись. Люди {whose} постараются, чтобы не довезли.', enter: 'На студии свет. Аделина где-то там, и чужие тоже.' },
    rats: { place: 'metro', to: 'broker', boss: 'patron', men: 'patron', goal: 'Донесите флешку до Крысолова.', table: 'Архив Крысолова под землёй, провод туда один. {party}, придётся спускаться самим. И за вами уже кто-то идёт.', enter: 'Крысы бегут вам навстречу. То есть они от кого-то бегут.' } };
  Object.assign(S.cast, { prince: { s: '14 4 5 6 5 1 2 undead', talk: 'prince_wait', again: 'prince_wait', look: 'Принц. Он не встаёт. Встают все остальные.' } });
  Object.assign(N, {
    prince_wait: { t: 'Сначала уберите из моего дома посторонних.' },
    prince_last: { who: 'Принц', t: 'Он протягивает руку. На пальце перстень старше города. «Вы принесли её. Саму запись, надеюсь, а не рассказ о ней».', o: [{ icon: 'flash', t: 'Отдать флешку', fx: 'end:prince' }, { icon: 'attack', t: 'Ударить первым', go: 'prince_fight' }] },
    prince_fight: { who: 'Принц', t: '«Вот как. Тогда закройте двери».', fx: 'treason' },
    marcus_run: { t: 'Я тут, тут. Иду. (Он отстаёт.) Слушай, а там правда откроют?', o: [{ t: 'Правда. Иди за нами.' }, { t: 'Пригнись и молчи.' }] } });
  S.endings.fallen = { title: 'Последний час', t: 'Оставалась одна дверь, ну, может, две. {party}, утром дворник сметёт пепел в совок и пойдёт дальше.' };
  S.endings.orphan = { title: 'Не довезли', t: 'Маркус лежит на спине и смотрит вверх. Флешку вы сожгли у него в ладони, она больше никому не нужна. {party}, где-то на платформе женщина держит дверь вагона и смотрит на часы.' };
  S.epilogue.innocent = 'По городу расклеены листовки с пропавшими. Все они в ту ночь просто шли домой.';
  // the map of the night gets one more step
  S.cols.splice(6, 0, 'Последний час'); for (const t of S.tree) if (t.id.startsWith('end:')) t.col = 7;
  S.tree.push({ id: 'p:court', col: 6, name: 'Дворец Принца', ic: 'dominate', d: 'Дорога к трону.', from: ['p:roof'], sub: [['f:dead_prince', 'Дойти до Принца с оружием'], ['f:dead_sheriff', 'Пройти мимо Шерифа']] }, { id: 'p:pier', col: 6, name: 'Старый причал', ic: 'leave', d: 'Последний выход из города.', from: ['p:roof'], sub: [['f:pier_marcus', 'Посадить Маркуса на катер']] },
    { id: 'end:fallen', col: 7, name: 'Последний час', ic: 'end', d: 'Пасть, не дойдя.', from: ['p:court', 'p:pier'], sub: [] }, { id: 'end:orphan', col: 7, name: 'Не довезли', ic: 'skull', d: 'Потерять Маркуса в дороге.', from: ['p:pier'], sub: [] });
  for (const t of S.tree) { if (/^end:(camarilla|throne|anarch|monster|elder)$/.test(t.id)) t.from = t.from.filter(q => q !== 'p:roof').concat('p:court'); if (/^end:(dawn|betrayal)$/.test(t.id)) t.from = t.from.filter(q => q !== 'p:roof').concat('p:pier'); }
  S.ask.push({ id: 'r16', tab: 'rules', q: 'Почему на него не действует?', a: 'У каждого врага своя шкура. Камень не режется, мёртвых не уговоришь. Попробуй другое оружие и смотри, как заходит.' }, { id: 'r17', tab: 'rules', q: 'Что делать со свидетелями?', a: 'Уговорить, прогнать, заставить забыть. Можно и убить. Лишь бы никто не видел.' });
  const bad = []; for (const k in F) for (const m of (F[k].do || '').split(' ').filter(Boolean)) if (!S.magic[m]) bad.push(k + ' ' + m); for (const k in S.boss) for (const m of S.boss[k].do.split(' ')) if (!S.magic[m]) bad.push(k + ' ' + m); for (const k in S.after) if (!S.places[S.after[k].place]) bad.push(k); if (bad.length) throw new Error(bad.join(', '));
};
