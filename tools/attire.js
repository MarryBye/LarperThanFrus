// Trousers, boots, rings and pendants: the places that came with 1.5. Pictures: Models.LEGS, FEET, RINGS and Things. Used by tools/story.js
// slots: 0 1 hands, 2 head, 3 top, 4 pendant, 5 trousers, 6 boots, 7 8 rings; the kind of a ring is 7. own: what every such thing gives, whatever is rolled
module.exports = S => {
  const bad = [], g = (id, name, slot, o, d) => { if (S.gear[id]) bad.push('gear twice ' + id); S.gear[id] = Object.assign({ name, slot, do: '' }, o, { d }); };
  S.slots = ['Правая рука', 'Левая рука', 'Голова', 'Верх', 'Амулет', 'Низ', 'Обувь', 'Кольцо', 'Кольцо'];
  S.kinds = ['Ближний бой', 'Стрельба', 'Голова', 'Верхняя одежда', 'Амулет', 'Нижняя одежда', 'Обувь', 'Кольцо'];
  S.gear.ring.slot = 7;
  g('jeans', 'Джинсы', 5, { own: { hp: 1 } }, 'Протёрты на коленях. Кто-то долго стоял на них перед закрытой дверью.');
  g('leathers', 'Кожаные штаны', 5, { own: { hp: 2 }, love: 'brujah' }, 'Скрипят при каждом шаге. Асфальт держат лучше кожи хозяина.');
  g('cargo', 'Штаны с карманами', 5, { own: { steps: 1 }, love: 'gangrel' }, 'Шесть карманов. В пятом засохший цветок.');
  g('slacks', 'Брюки со стрелкой', 5, { own: { cha: 1 }, love: 'ventrue' }, 'Стрелкой можно порезаться. Портной умер в тридцать девятом.');
  g('greaves', 'Наколенные щитки', 5, { armor: 1, str: 2, soft: 1, clumsy: 'stealth' }, 'Из полицейского фургона. На левом вмятина от кирпича.');
  g('boots', 'Армейские ботинки', 6, { own: { hp: 1 }, love: 'brujah gangrel' }, 'Подошва помнит три страны и одно болото.');
  g('sneakers', 'Кеды', 6, { own: { quiet: 1 }, love: 'malkavian' }, 'Один шнурок красный, второй белый. Так и было.');
  g('oxfords', 'Лаковые туфли', 6, { own: { cha: 1 }, love: 'ventrue' }, 'В носках отражаются люстры, которых давно нет.');
  g('cossacks', 'Казаки', 6, { own: { steps: 1 } }, 'Скошенный каблук, острый нос. Шпоры сняли, следы остались.');
  g('waders', 'Сапоги могильщика', 6, { armor: 1, clumsy: 'stealth' }, 'Глина на них разного цвета. Слоёв больше, чем кладбищ в городе.');
  g('signet', 'Печатка', 7, { own: { cha: 1 }, love: 'ventrue' }, 'Герб сбит зубилом. Осталась одна лапа зверя.');
  g('bonering', 'Костяное кольцо', 7, { own: { wit: 1 }, love: 'malkavian' }, 'Выточено из фаланги. Подошло не с первого пальца.');
  g('wedding', 'Обручальное кольцо', 7, { own: { calm: 1 } }, 'Внутри гравировка: «До утра».');
  g('nut', 'Гайка на палец', 7, { own: { str: 1 }, love: 'brujah gangrel' }, 'Обычная шестигранная гайка. Снимали её в последний раз вместе с кожей.');
  g('dogtags', 'Армейские жетоны', 4, { own: { hp: 2 }, love: 'brujah' }, 'Два жетона, две разные фамилии.');
  g('fang', 'Клык на шнурке', 4, { own: { dex: 1 }, love: 'gangrel' }, 'Волчий, если верить тому, кто его продал.');
  g('eye', 'Стеклянный глаз', 4, { own: { wit: 1 }, love: 'malkavian' }, 'Подвешен на цепочке. Всегда смотрит на дверь.');
  g('sweater', 'Свитер с горлом', 3, { own: { quiet: 1 }, love: 'malkavian' }, 'Чёрный, крупной вязки. Горло натянуто выше, чем нужно от холода.');
  g('biker', 'Жилет с нашивкой', 3, { own: { str: 1 }, love: 'brujah gangrel' }, 'Клуба больше нет. Нашивку всё равно узнают.');
  g('bandana', 'Бандана', 2, { own: { dex: 1 } }, 'Выцвела до цвета ржавчины. Или не выцвела.');
  for (const [k, on] of Object.entries({ str: '7', dex: '56', cha: '57', wit: '7', hp: '5', steps: '56', quiet: '56', calm: '7', mercy: '7', aim: '7', edge: '7', armor: '5' })) S.affix[k].on += on;
  const l = (k, ...v) => S.trophies[k].push(...v); l('guard', 'boots', 'jeans'); l('anarch', 'leathers', 'nut', 'biker'); l('merc', 'cargo', 'greaves', 'dogtags'); l('inquisitor', 'waders'); l('cultist', 'eye', 'bonering'); l('ratghoul', 'sneakers'); l('boss', 'signet', 'oxfords');
  S.dress = 'jeans jeans cargo slacks boots sneakers sneakers oxfords cossacks wedding signet nut dogtags fang sweater bandana hat jacket watch ring rosary'.split(' '); // what people in the street have on
  // the Masquerade: 2 the court lives by it, 1 the anarchs keep it as long as nobody provokes them. The rest are mortals with a warrant, beasts, or those who never cared: Tzimisce, their flesh, the starved, the Lupines
  for (const k of ['hound', 'archon', 'court', 'sheriff', 'prince', 'gargoyle', 'elders', 'elders_boss']) S.foes[k].veil = 2;
  for (const k of ['anarch', 'anarch_boss']) S.foes[k].veil = 1;
  S.veil = ['Не здесь. Здесь на нас смотрят.', 'Улыбайся. Вокруг живые.', 'Тебе повезло, что рядом люди.', 'Мы договорим там, где темно.', 'Традиция есть Традиция. Я подожду.'];
  for (const k in S.gear) for (const q of S.gear[k].do.split(' ').filter(Boolean)) if (!S.moves[q]) bad.push(k + ' ' + q);
  for (const k in S.gear) for (const q in S.gear[k].own || {}) if (!S.affix[q]) bad.push(k + ' ' + q);
  for (const k in S.trophies) for (const i of S.trophies[k]) if (!S.items[i] && !S.gear[i]) bad.push(k + ' ' + i);
  for (const i of S.dress) if (!S.gear[i]) bad.push('dress ' + i);
  return bad;
};
