// Which way the night turns: who may be met, what the storyteller brings and to whom, where every last choice leads,
// and the road to the one by the barrel. Used by tools/story.js after everything else.
module.exports = S => {
  const N = S.nodes, bad = [];
  // ---------------------------------------------------------------- on the roof stand those who were sent; the one who sent them waits elsewhere
  const hand = (k, name, model, s, boss) => { S.foes[k + '_hand'] = Object.assign({}, S.foes[k + '_boss'], { name, model, s }); S.boss[k + '_hand'] = boss; };
  hand('anarch', 'Вагнер, правая рука Барона', 'wagner', '12 5 3 2 2 1 2 undead', { hp: 2, do: 'quake rush' });
  hand('inquisition', 'Брат Лука, дознаватель', 'luka', '11 4 3 2 3 2 2 gun', { hp: 1.9, do: 'phosphor anoint' });
  hand('elders', 'Капитан Ренар, клинок Сенешаля', 'renard', '12 4 5 3 3 1 2 undead', { hp: 2, do: 'storm mass' });
  // ---------------------------------------------------------------- places of the last hour
  S.places.den = { name: 'Гараж Барона', text: 'Ангар за железной дорогой. Сорок моторов и один трон из покрышек.', enter: 'Ворота ангара открыты настежь.', raid: 'anarch', goals: [{ t: 'Дойдите до Барона.' }] };
  S.places.bridge = { name: 'Северный мост', text: 'Последняя дорога из города.', enter: 'Мост. Отсюда кажется, что пусто.', raid: 'hound', goals: [{ t: 'Перейдите мост.' }] };
  for (const p of ['den', 'bridge']) S.loot[p] = S.loot.pier;
  S.cast.baron = { s: '14 4 4 4 3 0 2 undead', talk: 'baron_wait', again: 'baron_wait', look: 'Барон Рэйвен. Сидит на покрышках так, будто под ним целый город.' };
 
  const A = S.after;
  A.prince.last = 'prince_last';
  A.anarch = { place: 'den', to: 'baron', boss: 'sheriff', men: 'hound', friends: 'anarch', last: 'baron_last', goal: 'Довезите флешку Барону Рэйвену. Шериф приехал раньше вас.', table: 'Адрес сказали один раз и вслух. Ангар за железной дорогой, там Барон. {party}, Шериф Принца узнал этот адрес на час раньше вас.', enter: 'В ангаре стреляют. Анархи держат дальний корпус. Между вами и Бароном гончие, и Шериф с ними.' };
  A.baron = { place: 'den', to: 'baron', boss: 'anarch_boss', men: 'anarch', kill: 1, goal: 'Доберитесь до Барона Рэйвена.', table: 'За вертолёт платили из этого ангара. {party}, сам Барон Рэйвен на крышу не поехал, послал других. Значит, едем к нему.', enter: 'Моторы глохнут. Он сидит на троне из покрышек и не встаёт. «Опаздываете. Где Вагнер?»' };
  A.sister = { place: 'aurora', to: 'captive', boss: 'inquisition_boss', men: 'inquisition', kill: 1, goal: 'Найдите Сестру Марию.', table: 'Вертолёт выходил на связь с радиовышкой. {party}, там бункер и женщина, которая молится перед каждым выстрелом. На крышу она послала Луку, а сама осталась слушать.', enter: 'Бункер. Из динамиков женский голос читает молитву. Вы делаете шаг, и он замолкает. «Я вас слышу».' };
  A.seneschal = { place: 'opera', to: 'orsini', boss: 'elders_boss', men: 'elders', kill: 1, goal: 'Найдите Сенешаля Огюста.', table: 'Сенешаль Огюст по крышам не бегает. {party}, он сейчас в старой Опере, в своей ложе, ждёт хороших новостей.', enter: 'Публики нет, между рядами наёмники. Сенешаль стоит на сцене и поправляет манжеты. Вид у него разочарованный.' };
  Object.assign(A.betrayal, { place: 'bridge', to: 'exit_bridge', goal: 'Уйдите из города. Машина ждёт на другом конце моста.', table: 'Флешка у вас, и все уже в курсе. {party}, из города на север ведёт один мост. На том берегу ждёт заведённая машина.', enter: 'Мост перегорожен машинами. Гончие Шерифа уже тут и даже не прячутся.' });
  A.rats.alt = { if: 'dead_broker', goal: 'Донесите флешку до архива Крысолова.', table: 'Крысолова больше нет, архив остался. {party}, провод к нему один, под землёй. Придётся спускаться самим. И за вами уже кто-то идёт.' };
  Object.assign(N, {
    baron_wait: { t: 'Потом. Сначала с гостями разберёмся.' },
    baron_last: { who: 'Барон Рэйвен', t: 'Он вытирает руки ветошью, палец за пальцем. «Триста лет этот хмырь рассказывает, какой он хороший. А тут одиннадцать минут, и всё ясно. Давай сюда. Спасибо не жди, у нас не принято».', o: [{ icon: 'flash', t: 'Отдать флешку', fx: 'end:anarch' }, { icon: 'attack', t: 'Ударить первым', go: 'baron_fight' }] },
    baron_fight: { who: 'Барон Рэйвен', t: '«А вот это у нас принято». Он поднимает кувалду.', fx: 'treason' } });
  Object.assign(S.endings, {
    anarch: { title: 'Сделка с Анархами', t: 'Запись крутят на стене ангара, прямо по ржавчине, и ржут все. К следующей ночи корона лежит в канаве, и каждый врёт, что это он её сбил. {party}, Барон наливает вам из своей фляги. Всё, вы свободны. Делайте что хотите.' },
    baron: { title: 'Сорок моторов', t: 'Барон лежит среди покрышек. Мотоциклы один за другим уезжают в темноту, командовать ими больше некому. Флешку вы бросаете в бочку с огнём. {party}, врагов у Принца не осталось. Анекдоты про него, правда, теперь тоже рассказывать некому.' },
    sister: { title: 'Радиомолчание', t: 'Молитва в динамиках обрывается. Охотники по всему городу слышат в наушниках один шум. Кто-то из них завтра уволится, кто-то придёт мстить. Флешка догорает на бетоне. {party}, вы выходите из бункера и ловите себя на том, что бормочете ту же молитву.' },
    seneschal: { title: 'Последний акт', t: 'Сенешаль Огюст падает лицом к залу, как всегда и хотел. Занавес опускается сам. На манжете у него список фамилий, и половина обедает у Принца. {party}, флешку вы сожгли в пепельнице, а список оставили себе. Старейшины теперь с вами очень вежливы.' },
    betrayal: { title: 'Предательство', t: 'Город всё меньше в зеркале. Флешка в кармане. Принц ищет вора, Барон ищет покупателя, а вы едете на север и радио не включаете. {party}, флешка-то одна. Кто сегодня спит первым?' } });
  // ---------------------------------------------------------------- what may be done with the recording, and by whom
  const o = N.flash.o, pickFx = (fx, cond) => o.filter(q => q.fx === fx && (!cond || (q.if || '').includes(cond))), only = (q, c) => { q.if = ((q.if || '') + ' ' + c).trim(); };
  for (const q of pickFx('end:anarch')) { if (/patron:anarch/.test(q.if)) { q.t = 'Предложить сделку Барону Рэйвену'; only(q, '!path:blood'); } else q.t = 'Отвезти запись Барону Рэйвену'; }
  for (const q of pickFx('end:train')) only(q, '!dead_zoya'); for (const q of pickFx('end:premiere')) only(q, '!dead_director');
  o.splice(3, 0, { if: 'patron:anarch !path:mercy', icon: 'attack', t: 'Поехать к Барону Рэйвену. Без флешки в руках', fx: 'end:baron' }, { if: 'patron:inquisition !path:mercy', icon: 'attack', t: 'Поехать к Сестре Марии', fx: 'end:sister' }, { if: 'patron:elders !path:mercy', icon: 'attack', t: 'Поехать к Сенешалю Огюсту', fx: 'end:seneschal' });
  // ---------------------------------------------------------------- what the storyteller brings, and to whom
  const E = Object.fromEntries(S.events.map(e => [e.id, e]));
  Object.assign(E.raid, { if: ['masq:1', 'path:blood'] }); Object.assign(E.video, { if: ['masq:1'] }); Object.assign(E.hunters, { if: ['masq:2', 'path:blood', 'hint_dossier'] });
  Object.assign(E.child, { if: ['!path:blood'] }); Object.assign(E.door, { if: ['barrel_seen', 'clue:nefandi', 'path:blood kills:6', 'path:grey hint_camera'] });
  S.events.push(
    { id: 'candle', if: 'path:mercy', title: 'Свеча на подоконнике', t: 'В окне напротив Элизиума зажгли свечу. Потом в соседнем. К полуночи горит вся улица. Кто вы, эти люди не знают, но кто-то рассказал им про сегодня.', o: [
      { t: 'Подняться и постучать в первую дверь', d: 'Там пахнет воском и хлебом.', test: 'cha 1', ok: 'Открыл старик. Молча вынес из холодильника пакет и закрыл дверь. На пакете ваша группа.', okfx: 'item:blood item:rosary', no: 'Дверь открылась на цепочку. Старик посмотрел, узнал и задул свечу.' },
      { t: 'Погасить их по одной, пока не увидели другие', d: 'Окон много, ночь короткая.', test: 'dex 2', ok: 'К двум часам на улице темно. Зачем зажигали, никто уже не вспомнит.', okfx: 'masq-2', no: 'На третьем этаже вас увидел ребёнок. Машет.', nofx: 'masq+1' },
      { t: 'Просто постоять внизу', d: 'Дождь почти кончился.', ok: 'Вы стоите, пока глаза не заболят. Зверь внутри улёгся.', okfx: 'hunger-2' }] },
    { id: 'altar', if: 'path:blood', title: 'Чужой алтарь', t: 'В подвале Элизиума нашли алтарь. Часы, ботинок, бейдж охранника, чья-то заколка. Всё это с тех, кого вы сегодня убили. На полу следы коленей. У вас, похоже, поклонник.', o: [
      { t: 'Забрать то, что ещё пригодится', d: 'Вещи сложены аккуратно.', ok: 'Среди ботинок лежит оружие. На рукояти ленточка с вашим именем.', okfx: 'item:machete hunger+1', no: '' },
      { t: 'Дождаться того, кто это построил', d: 'Свечи сгорели только наполовину.', test: 'wit 2', ok: 'Под утро он приходит, совсем мальчишка, и сам подставляет шею. Вы его отпускаете. Почти целым.', okfx: 'hunger-3 clue:seen', no: 'Он заметил вас первым. Утром про алтарь пишут в газете.', nofx: 'masq+2' },
      { t: 'Сжечь', d: 'Бейдж плавится первым.', ok: 'Горит долго и воняет.', okfx: 'masq-1' }] },
    { id: 'letters', if: 'path:grey', title: 'Два письма', t: 'Под дверью два конверта без марок. В одном вас благодарят, в другом проклинают. Почерк один и тот же.', o: [
      { t: 'Ответить на первое', d: 'Бумага тёплая.', ok: 'Ответ пропал из-под двери, чернила ещё не высохли. Взамен лежат пакет крови и адрес.', okfx: 'item:blood clue:seen', no: '' },
      { t: 'Ответить на второе', d: 'Бумага порвана пером.', test: 'str 2', ok: 'Вы пишете одно слово. За дверью смеются и оставляют на пороге то, с чем пришли.', okfx: 'item:dagger item:vitae', no: 'Вас ждали за дверью. Недолго, но больно.', nofx: 'hunger+2' },
      { t: 'Сличить почерк с бумагами Элизиума', d: 'Архив этажом ниже.', test: 'wit 2', ok: 'Почерк писаря Принца. Он всем такие шлёт, а ответы подшивает.', okfx: 'clue:letter masq-1', no: 'Почерк похож на ваш. Вы закрываете папку.', nofx: 'hunger+1' }] });
  // ---------------------------------------------------------------- the road through his world
  const res = (k, r) => { S.foes[k].res = r; };
  Object.assign(S.foes, { tar: { model: 'tar', name: 'Смоляной', s: '10 4 2 1 1 0 2 undead', w: '', do: 'mire' }, staker: { model: 'staker', name: 'Кольщик', s: '8 4 4 1 2 0 2 undead', w: '', do: 'rush' }, weaver: { model: 'weaver', name: 'Ткач мяса', s: '14 4 4 1 5 1 2 undead', w: '' } });
  res('tar', { fire: 1.8, gun: .5, blade: .6, fist: .7, blunt: 1.2, mind: 0 }); res('staker', { blunt: 1.4, blade: .8, fire: 1.3, mind: 0 }); res('weaver', { mind: 0, gun: .7, blade: 1.3, fire: 1.3 });
  S.boss.weaver = { hp: 1.5, do: 'swap mire drain' };
  S.magic.mire = { n: 'Нефть держит', art: 'Непостижимое', cd: 3, r: 7, d: 'Чёрное поднимается по ногам. Сила, нужно 2, иначе рана и слабость на 2 хода.', fx: 'drops 101408' };
  Object.assign(S.trophies, { tar: ['vitae', 'blood'], staker: ['blood', 'bonering'], weaver: ['heart', 'eye', 'vitae'] });
  Object.assign(S.places.hearth, { goals: [{ t: 'Идите на свет.' }], enter: 'Дым разошёлся, а города нет. Дождя нет, луны тоже. Низкое болотное небо, чёрная нефть до горизонта, полоска земли и далеко впереди костёр.' });
  Object.assign(S.zones, {
    hearth_stakes: { t: 'Это не деревья. Они стоят вдоль дороги, лицом к ней, и у каждого кол входит снизу, а выходит между ключиц. На одном костюм с биркой химчистки. Один ещё шевелит пальцами.' },
    hearth_field: { t: 'Нефть здесь подходит к самым ногам и отступает, как прибой. Бочки горят без дыма. Пустые стулья повёрнуты туда же, куда идёте вы.' },
    hearth_weaver: { t: 'Земля становится мягкой. Впереди что-то шьёт: слышно, как нитка проходит сквозь мокрое. Оно собрано из нескольких человек, и не все они согласны.' },
    hearth_ring: { t: 'Круг из нефти, пустой внутри. Стулья опрокинуты, как после ссоры. За кругом сидит он и смотрит в бочку. Он слышал каждый ваш шаг.' } });
  // ---------------------------------------------------------------- the map of the night
  for (const t of S.tree) {
    if (t.id === 'end:anarch') Object.assign(t, { from: ['p:den'], d: 'Отвезти запись Барону.' }); if (t.id === 'end:betrayal') Object.assign(t, { from: ['p:bridge'], d: 'Оставить флешку себе и уйти из города.' });
    if (t.id === 'end:fallen') t.from = ['p:court', 'p:pier', 'p:den', 'p:bridge'];
    if (/^e:(raid|video|hunters)$/.test(t.id)) t.d = 'Приходит к тем, кто наследил.'; if (t.id === 'e:door') t.d = 'Дверь, которой вчера не было. Открывается не всем.'; if (t.id === 'p:opera') t.d = 'Открывается по следу денег и тем, кто не выбрал сторону.';
  }
  const at = S.tree.findIndex(t => t.id === 'p:court');
  S.tree.splice(at + 1, 0, { id: 'p:den', col: 6, name: 'Гараж Барона', ic: 'attack', d: 'Ангар за железной дорогой.', from: ['p:roof'], sub: [['f:dead_anarch_boss', 'Убить Барона'], ['n:baron_last', 'Поговорить с Бароном']] }, { id: 'p:bridge', col: 6, name: 'Северный мост', ic: 'leave', d: 'Последняя дорога из города.', from: ['p:roof'], sub: [] });
  S.tree.push({ id: 'end:baron', col: 7, name: 'Сорок моторов', ic: 'attack', d: 'Спросить с Барона за вертолёт.', from: ['p:den'], sub: [] }, { id: 'end:sister', col: 7, name: 'Радиомолчание', ic: 'dossier', d: 'Спросить с Сестры Марии за вертолёт.', from: ['p:aurora'], sub: [] }, { id: 'end:seneschal', col: 7, name: 'Последний акт', ic: 'mask', d: 'Спросить с Сенешаля за вертолёт.', from: ['p:opera'], sub: [] });
  const last = S.tree.map(t => t.id).lastIndexOf('e:scales') + 1;
  S.tree.splice(last, 0, ...[['candle', 'mercy', 'Для тех, кто щадил.'], ['altar', 'skull', 'Для тех, кто убивал.'], ['letters', 'cha', 'Для тех, кто делал и то и другое.']].map(([id, ic, d]) => { const e = S.events.find(q => q.id === id); return { id: 'e:' + id, col: 2, name: e.title, ic, d, from: ['p:club', 'p:metro', 'p:forest'], sub: e.o.map((q, i) => ['e:' + id + ':' + i, q.t]) }; }));
  // ---------------------------------------------------------------- who sleeps or has nothing to say first
  for (const k of ['sleeper', 'dancer1', 'dancer2', 'dancer3', 'tikhon', 'firstborn', 'prince', 'baron']) S.cast[k].silent = 1;
  for (const k in A) { if (!S.places[A[k].place]) bad.push(k); if (!S.endings[k] && k !== 'prince') bad.push('no ending ' + k); } for (const q of o) if ((q.fx || '').startsWith('end:') && !S.endings[q.fx.slice(4)] && q.fx !== 'end:prince') bad.push(q.fx);
  return bad;
};
