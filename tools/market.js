// What things cost, who buys and sells them at night, new weapons, and everything that can be thrown: bottles, grenades, blades and furniture. Used by tools/story.js last.
// A new trader: a line in S.fences (place, who, what he keeps) and his talk fence_<id>. A new thing to throw: a line in S.toss.items, or S.toss.props for a piece of furniture (its picture is the prop of the same name).
module.exports = S => {
  const bad = [], N = S.nodes, G = S.gear, g = (id, name, slot, dmg, moves, o, d) => { if (G[id]) bad.push('gear twice ' + id); G[id] = Object.assign({ name, slot, dmg, do: moves }, o, { d }); };
  // ---------------------------------------------------------------- weapons
  g('fireaxe', 'Пожарный топор', 0, 3, 'cleave', { p: 1, str: 3, hard: 1, two: 1, cut: 1, love: 'brujah gangrel' }, 'Красная краска на обухе. На лезвии тоже была красная, но другая.');
  g('uzi', 'Узи', 1, 1, 'burst', { p: 0, hard: 1, love: 'brujah' }, 'Помещается под курткой. Магазин пустеет за один вдох, которого у вас нет.');
  g('tommy', 'Автомат Томпсона', 1, 2, 'volley', { p: 0, hard: 1, str: 2, two: 1, love: 'ventrue' }, 'Круглый диск, тёртый орех. Последний раз из него стреляли в порту, в тридцать первом.');
  for (const [k, l] of Object.entries({ guard: 'uzi', police: 'smg', anarch: 'fireaxe uzi', elders: 'tommy uzi', inquisition: 'smg', av_father: 'fireaxe', hound: 'fireaxe' })) if (S.foes[k]) S.foes[k].w = ((S.foes[k].w || '') + ' ' + l).trim(); else bad.push('foe ' + k);
  // ---------------------------------------------------------------- what flies. kind: what it does where it falls; r how far, n how hard; st strength to lift it
  Object.assign(S.items, {
    gas: { name: 'Газовая граната', d: 'Полицейский запас. Чека на месте, срок вышел в прошлом году.' },
    frag: { name: 'Граната', d: 'Рубчатая, тяжёлая, холодная. Кто-то нацарапал на ней женское имя.' },
    cash: { name: 'Наличные', d: 'Мятые, мокрые, настоящие.' },
  });
  S.toss = {
    items: { molotov: { kind: 'fire', r: 2.6, n: 4 }, gas: { kind: 'gas', r: 3.2, n: 2 }, frag: { kind: 'frag', r: 2.8, n: 6 } },
    gear: { blade: 0, dagger: 1, hammer: 0, axe: 1, machete: 1 },
    props: {}, far: 12,
  };
  const p = (id, name, st, n, s) => S.toss.props[id] = { name, st, n, s };
  p('chair', 'Стул', 1, 2, 'wood'); p('barstool', 'Барный стул', 1, 2, 'metal'); p('plant', 'Горшок с фикусом', 1, 2, 'stone'); p('monitor', 'Монитор', 1, 2, 'glass'); p('drip', 'Капельница', 1, 2, 'metal'); p('mannequin', 'Манекен', 1, 2, 'wood'); p('trash', 'Мусорный бак', 2, 2, 'metal'); p('tv', 'Телевизор', 2, 3, 'glass'); p('tires', 'Стопка шин', 3, 3, 'soft'); p('pallet', 'Поддон', 3, 3, 'wood'); p('crate', 'Ящик', 3, 3, 'wood');
  p('barrel', 'Бочка', 4, 4, 'metal'); p('table', 'Стол', 4, 4, 'wood'); p('bike', 'Велосипед', 3, 3, 'metal'); p('bench', 'Скамья', 4, 4, 'wood'); p('speaker', 'Колонка', 4, 4, 'wood'); p('sink', 'Раковина', 4, 4, 'stone'); p('toilet', 'Унитаз', 4, 4, 'stone'); p('washer', 'Стиральная машина', 5, 5, 'metal'); p('vending', 'Торговый автомат', 5, 5, 'glass'); p('tomb', 'Надгробие', 5, 5, 'stone'); p('statue', 'Статуя', 6, 6, 'stone'); p('piano', 'Пианино', 6, 6, 'wood');
  const t = (k, ...v) => S.trophies[k] ? S.trophies[k].push(...v) : bad.push('trophy ' + k); t('merc', 'gas', 'frag'); t('swat', 'gas', 'gas'); t('inquisitor', 'gas'); t('trooper', 'frag');
  S.caches.items[1].push('gas'); S.caches.items[2].push('frag');
  // ---------------------------------------------------------------- prices. A thing without a price is a part of the story, nobody buys it
  const cost = { blood: 15, vitae: 70, molotov: 20, gas: 30, frag: 45, amulet: 40 }; for (const k in cost) S.items[k].price = cost[k];
  for (const k in G) if (!G[k].price) { const q = G[k]; G[k].price = q.rar ? 90 : q.slot < 2 ? 15 + q.dmg * 12 + (q.slot === 1 ? 8 : 0) + (q.two ? 4 : 0) : 14 + (q.armor || 0) * 14 + (q.do ? 8 : 0); }
  // rare: how many times dearer by rarity; buy: the share of the price a trader gives, want: the share for what he looks for; start: what the party has in the evening
  S.money = { rare: [1, 1.7, 2.8, 4.5], buy: .35, want: .5, start: 30, body: [6, 18] };
  // ---------------------------------------------------------------- traders. items: what is always there, gear: what is drawn from, n how many, want: what they pay more for
  const C = S.cast; S.fences = [];
  const f = (id, place, name, model, o, look, t1, t2) => {
    S.fences.push(Object.assign({ id: 'fence_' + id, place, name, model }, o));
    C['fence_' + id] = { f: 'mortal', lv: 2, st: [2, 3, 4, 4], body: 6, talk: 'fence_' + id, again: 'fence_' + id + '2', look };
    const opts = [{ icon: 'bag', t: 'Показать товар', fx: 'trade' }, { t: 'Кто ещё в городе шумит по ночам?', if: 'prey:free', go: 'br_rumor' }, { icon: 'attack', t: 'Напасть', fx: 'fight:fence_' + id }, { t: 'Уйти' }];
    N['fence_' + id] = { t: t1, o: opts }; N['fence_' + id + '2'] = { t: t2, o: opts };
  };
  f('club', 'club', 'Жора Темщик', 'civ4', { items: 'blood molotov molotov', gear: 'knuckles bat uzi revolver sawn machete chain biker', n: 3, want: 'gun' }, 'Куртка с двойной подкладкой. Он стоит там, где камера видит только его ботинки.', 'Тихо, тихо. Красное в сумке-холодильнике, железо в багажнике. Вопросов не задаём. Твои сюда все ходят, {player_name}.', 'О, живые. Люблю постоянных. Чего надо?');
  f('metro', 'metro', 'Баба Тома с тележкой', 'granny', { items: 'blood blood amulet', gear: 'dagger hammer whistle hoodie beanie sneakers scarf bonering', n: 3, want: 'charm' }, 'Клетчатая тележка. Сверху укроп, под ним что-то капает.', 'Укроп, пирожки, первая отрицательная. Не стой столбом, милок, бледный такой. Бери, свежая, утром ещё ходила.', 'Кушать надо, а не воевать. Что возьмёшь?');
  f('station', 'station', 'Проводник Сеня', 'conductor', { items: 'blood gas gas', gear: 'tommy pistol shotgun coat cargo boots pack belt', n: 3, want: 'gun' }, 'Форма железной дороги, которой нет уже лет тридцать. Пуговицы начищены.', 'Багаж невостребованный. Документов нет, хозяев тоже нет. Для пассажиров вашего класса без скидок.', 'Стоянка сокращена. Берём или провожаем?');
  f('morgue', 'morgue', 'Аркаша из ночной смены', 'doctor', { items: 'blood blood blood vitae', gear: 'blade gasmask robe waders fang eye', n: 2, want: 'clothes' }, 'Халат на голое тело, термоконтейнер на плече. Он пересчитывает пакеты и не сбивается.', 'Списанное. По бумагам его в среду вылили. До пятницы хорошее, дальше горчит. Вам по группе или по настроению?', 'Осталось ещё. Кладовщик спит, холодильник гудит, всё законно.');
  f('opera', 'opera', 'Гардеробщица Эмма', 'granny', { items: 'blood vitae amulet', gear: 'suit tophat cane oxfords slacks signet locket watch crown', n: 4, want: 'clothes charm' }, 'Номерки у неё из слоновой кости. Часть пальто никто не забирал с премьеры сорок шестого.', 'Ваш номерок? Нет? Тогда выбирайте из невостребованного. Эти господа уже не вернутся, я узнавала.', 'Антракт короткий, голубчик. Решайте.');
  f('forest', 'forest', 'Егерь Панкрат', 'hunter', { items: 'blood molotov frag', gear: 'crossbow axe fur fireaxe shotgun boots fang rifle', n: 3, want: 'blade' }, 'Борода, ружьё за спиной, серебряная пуля на шнурке. Стоит с подветренной стороны.', 'Стой там. Вижу, не волк. Волкам не продаю, тебе продам. Оленью ты не станешь, знаю, есть и другая.', 'Бери быстро. Отсюда мне стрелять удобно.');
  for (const q of S.fences) { if (!S.places[q.place]) bad.push(q.id); for (const i of q.items.split(' ')) if (!S.items[i] || !S.items[i].price) bad.push(q.id + ' ' + i); for (const i of q.gear.split(' ')) if (!G[i]) bad.push(q.id + ' ' + i); }
  Object.assign(N, { loot_till: Object.assign({}, N.loot_till, { fx: ((N.loot_till || {}).fx ? N.loot_till.fx + ' ' : '') + 'item:cash item:cash' }) });
  for (const k in S.trophies) for (const i of S.trophies[k]) if (!S.items[i] && !G[i]) bad.push(k + ' ' + i);
  return bad;
};
