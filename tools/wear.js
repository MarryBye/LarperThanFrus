// Clothes, hats and trinkets that change how a hero looks; the pictures of them are drawn by Models.worn
module.exports = S => {
  const g = (id, name, slot, moves, o, d) => S.gear[id] = Object.assign({ name, slot, do: moves }, o, { d });
  g('cap', 'Кепка', 2, 'tumble', { p: 2, love: 'brujah' }, 'Козырёк сломан посередине. Кто-то нервно мял его годами.');
  g('beanie', 'Вязаная шапка', 2, 'vanish', { p: 3, love: 'gangrel' }, 'Колючая шерсть. Пахнет костром и чужим чердаком.');
  g('tophat', 'Цилиндр', 2, 'hex', { p: 4, love: 'ventrue' }, 'Шёлк вытерт до блеска. Последний хозяин носил его на свои похороны.');
  g('shades', 'Тёмные очки', 2, 'aim', { p: 0, love: 'brujah' }, 'Ночью в них не видно ничего. Почти никому.');
  g('gasmask', 'Противогаз', 2, 'brace', { p: 0, armor: 1, clumsy: 'stealth' }, 'Фильтр просрочен. Дышать вам всё равно незачем.');
  g('plague', 'Маска чумного доктора', 2, 'fright', { p: 4, love: 'malkavian' }, 'Клюв набит сухими травами. Среди них чей-то зуб.');
  g('crown', 'Венец изгнанного Принца', 2, 'mesmer', { p: 4, hard: 2, rar: 1, love: 'ventrue' }, 'Имя на ободе соскоблили. Зубцы не затупились.');
  g('suit', 'Костюм-тройка', 3, 'gift', { p: 4, love: 'ventrue' }, 'Сшит по мерке. Мерка чужая, но сидит как влитой.');
  g('hoodie', 'Толстовка', 3, 'vanish', { p: 3, love: 'malkavian' }, 'Капюшон глубже, чем кажется.');
  g('fur', 'Волчья шуба', 3, 'shove', { p: 2, armor: 1, str: 2, clumsy: 'stealth', love: 'gangrel' }, 'Мех ещё помнит, как его звали.');
  g('robe', 'Ряса', 3, 'calm', { p: 4 }, 'Воротничок белый, подол в саже. Исповедей он слышал больше, чем простил.');
  g('trench', 'Плащ шерифа', 3, 'unseen', { p: 3, armor: 1, hard: 1, rar: 1, love: 'gangrel malkavian' }, 'Чёрная кожа в пол. Прежний хозяин приходил без стука.');
  g('scarf', 'Шарф', 4, 'tumble', { p: 2 }, 'Длинный. Под ним удобно прятать то, что осталось на шее.');
  g('chain', 'Цепь', 4, 'shove', { p: 2, love: 'brujah' }, 'Толстая, с висюлькой. Звенит, когда хозяин злится.');
  g('belt', 'Патронташ', 4, 'aim', { p: 0, love: 'gangrel' }, 'Кожа через плечо. Три гильзы пустые, одна с запиской.');
  g('pack', 'Рюкзак', 4, 'second', { p: 0 }, 'Туристический. В боковом кармане детский компас.');
  const l = (k, ...v) => S.trophies[k].push(...v); l('guard', 'cap', 'shades'); l('anarch', 'beanie', 'hoodie', 'chain'); l('merc', 'gasmask', 'belt'); l('inquisitor', 'robe', 'belt'); l('cultist', 'plague', 'robe'); l('boss', 'crown', 'trench');
  // hiding places; Scene.hide puts them where few people look
  S.caches = {
    names: ['Расшатанная плитка', 'Заделанная щель', 'Тяжёлая плита с царапинами'],
    look: ['Одна плитка лежит чуть выше других.', 'Здесь заделывали наспех. Цвет не тот.', 'Плиту двигали много раз и каждый раз ставили точно на место.'],
    items: [['blood', 'blood', 'molotov'], ['blood', 'molotov', 'amulet'], ['vitae', 'amulet', 'vitae']],
    dear: ['pavilion', 'aurora', 'crypt', 'womb'],
  };
  for (const c of S.caches.items) for (const i of c) if (!S.items[i]) throw new Error('cache ' + i);
};
