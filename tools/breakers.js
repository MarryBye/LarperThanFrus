// Other kindred who break the Masquerade in the same city: who they are, what they do, where they hunt, and what the employer pays for them.
// The party hears of them (somebody talks) or is hired (a card at the table); then the culprit waits in one of his places. One of the list for every campaign.
// A new one: a line in S.breakers (creature fields as in beings.js) and his talk br_<id>. Used by tools/story.js after beings.js.
module.exports = S => {
  const bad = [], N = S.nodes, M = S.moves, C = Object.fromEntries(S.clans.map(c => [c.id, c]));
  const one = (id, name, model, c, lv, st, body, places, w, like, crime, look, talk, o) => {
    S.breakers.push(Object.assign({ id, name, model, f: 'kindred', c, lv, st, body, w, like, places: places.split(' '), crime, look, talk: 'br_' + id, again: 'br_' + id + '2', chief: 1 }, o));
    N['br_' + id] = { t: talk, o: [
      { t: 'Ты едешь с нами. К тому, кто умеет спрашивать.', test: 'cha 3', ok: 'br_yield', no: 'br_fight' }, { if: 'clan:ventrue disc', t: 'На колени.', test: 'cha 2', ok: 'br_yield', no: 'br_fight' }, { if: 'clan:malkavian', t: 'Рассказать, чем это кончится для тебя', test: 'wit 2', ok: 'br_yield', no: 'br_fight' },
      { t: 'Сколько стоит, чтобы мы тебя не видели?', go: 'br_price' }, { t: 'Напасть', fx: 'fight:prey' }, { t: 'Отойти' }] };
    N['br_' + id + '2'] = { t: 'Ну? Решили что-нибудь?', o: N['br_' + id].o };
  };
  S.breakers = [];
  one('lens', 'Лев Кадр', 'photo', 'toreador', 3, [2, 4, 4, 3], 9, 'opera club station', 'revolver pistol', 'awe entrance', 'снимает кормление на камеру и продаёт записи по подписке', 'Камера на груди включена. На зубах помада, и это не помада.', 'Свет не загораживайте. Это искусство, на него восемь тысяч подписано. Все думают, грим. {player_name}, в кадр хотите?');
  one('dj', 'Рваный', 'punk', 'brujah', 3, [4, 4, 3, 2], 9, 'club metro station', 'bat knuckles machete', 'prowess reflex', 'пьёт прямо в толпе и бросает тех, кто не дошёл до выхода', 'Ирокез, рваная куртка, рукав в свежей крови. Рот он не вытирает.', 'Да ладно, они же бухие. Проспятся, скажут, сон. Вы что, от Принца? Ну и рожи.');
  one('doc', 'Доктор Полночь', 'doctor', 'malkavian', 4, [2, 3, 3, 5], 10, 'clinic flat refuge', 'blade dagger', 'madness omen', 'рассказывает умирающим, кто он такой, и предлагает вечность бесплатно', 'Халат чистый. Он не дышит. В кармане список фамилий, семь вычеркнуты.', 'Тише, пациент слушает. Я говорю им правду, коллега. Помогает не всем, приходится повторять курс.');
  one('shepherd', 'Пастырь Гнили', 'cultist', 'ministry', 4, [3, 3, 5, 3], 10, 'forest morgue refuge', 'dagger machete', 'awe unseen', 'собрал паству из живых и показывает им чудеса с собственной кровью', 'Ряса, босые ноги, мягкий голос. Не моргает.', 'На проповедь? Они знают, кто я такой. И всё равно на колени встают, сами. В чём же моя вина?');
  one('driver', 'Попутчик', 'thirsty', 'gangrel', 3, [4, 4, 1, 3], 10, 'station forest flat', 'axe hammer', 'swarm flesh', 'сажает людей в машину и оставляет их на остановках, сидя, с открытыми глазами', 'Ключи от такси, под ногтями земля. Пахнет мокрой шерстью и чужими духами.', 'Подвезти? Нет? Умные. А другие садятся. На улице холодно, у меня печка.');
  Object.assign(N, {
    br_yield: { t: 'Он долго молчит и бросает оружие на пол. «Он меня хоть выслушает? Нет? Ну, я так и думал».', fx: 'prey:taken' },
    br_fight: { t: 'Не сегодня.', fx: 'fight:prey' },
    br_price: { t: 'Вот, другой разговор. Уеду этой же ночью, вы меня не нашли. Держите, старое, из-под замка.', o: [{ t: 'Взять и отвернуться', fx: 'prey:bribe' }, { t: 'Ты нас не понял.', go: 'br_fight' }, { t: 'Нужно подумать' }] },
    br_rumor: { t: 'Есть один. Ни ваш, ни наш. Говорят, {prey_crime}. Последний раз видели тут: {prey_place}. Я вам этого не говорил.', fx: 'prey:known' },
  });
  // who has heard of it
  const ask = { t: 'Кто ещё в городе шумит по ночам?', if: 'prey:free', go: 'br_rumor' };
  for (const k of ['rocks2', 'rocks_all', 'broker2', 'broker_ok', 'babka2', 'zoya2', 'laura2', 'vera2', 'agatha2', 'hermit2', 'scout2', 'fedor2', 'orsini2', 'director2']) { const n = N[k]; if (!n) { bad.push('rumor ' + k); continue; } if (!n.o) n.o = [{ t: 'Уйти' }]; n.o.splice(Math.max(0, n.o.length - 1), 0, Object.assign({}, ask)); }
  S.events.push({ id: 'breaker', title: 'Чужой беспорядок', if: ['prey:free'], t: 'Звонит секретарь Принца. «Кто-то из наших {prey_crime}. Мы проверили, это не вы. Место известно: {prey_place}. Двор будет признателен, если закончить тихо».', o: [
    { t: 'Взяться', ok: 'Он вешает трубку, не попрощавшись. Через минуту приходит адрес.', okfx: 'prey:job', d: 'Одним мертвецом меньше или одним пленником больше' },
    { t: 'Поторговаться', test: 'cha 2', ok: 'Пауза. «Хорошо. Вдвое. Но чтобы ни одного свидетеля».', okfx: 'prey:job flag:prey_more', no: '«Обычная цена. И срок обычный».', nofx: 'prey:job', d: 'Признательность бывает разной' },
    { t: 'У нас своё дело', ok: '«Я передам», говорит секретарь. И что-то записывает.', d: 'Положить трубку первыми' }] });
  Object.assign(S.gm, {
    prey_done: 'У Элизиума вас ждёт чёрная машина. Окно опустилось на ладонь. «Двор держит слово. Что вам нужнее?»',
    prey_failed: 'Опять секретарь на проводе. «Он всё ещё гуляет. О нём уже в очереди за хлебом говорят. Двор помнит, что вы обещали».',
    prey_bribe: 'По городу ходит новая запись. На ней тот, кого вы «не нашли». Машет в камеру, довольный.',
  });
  S.prey = [{ id: 'blood', t: 'Кровь из старого погреба', d: 'Каждому по бутылке' }, { id: 'thing', t: 'Вещь из хранилища', d: 'Каждому своя' }, { id: 'word', t: 'Слово Двора', d: 'Бумаги исчезнут, свидетели уедут' }];
  Object.assign(S.epilogue, { prey_dead: 'Того, кто шумел громче вас, больше не слышно. Двор вычеркнул его из списка. Спасибо не сказал.', prey_taken: 'В подвале Элизиума новый жилец. Каждую ночь стучит вам в стену.', prey_bribe: 'Тот, кого вы не нашли, прислал открытку из другого города. На ней чужая кровь и смайлик.' });
  const at = S.tree.findIndex(t => t.id === 'h:hunt');
  S.tree.splice(at + 1, 0, { id: 'f:prey_known', col: 3, name: 'Чужой беспорядок', ic: 'search', d: 'Ещё один мертвец, который забыл первую Традицию.', from: ['p:table'], sub: [['f:prey_job', 'Взяться за дело Двора'], ['f:prey_dead', 'Убить нарушителя'], ['f:prey_taken', 'Привести его живым'], ['f:prey_bribe', 'Взять плату за молчание']] }, { id: 'e:breaker', col: 2, name: 'Чужой беспорядок', ic: 'talk', d: 'Звонок секретаря.', from: ['p:table'], sub: [] });
  for (const b of S.breakers) { if (!C[b.c]) bad.push('breaker ' + b.id); for (const k of b.like.split(' ')) if (!M[k] || !C[b.c].arts.includes(M[k].art) || M[k].lv > b.lv + 1) bad.push(b.id + ' like ' + k); for (const g of b.w.split(' ')) if (!S.gear[g]) bad.push(b.id + ' ' + g); for (const p of b.places) if (!S.places[p]) bad.push(b.id + ' ' + p); }
  return bad;
};
