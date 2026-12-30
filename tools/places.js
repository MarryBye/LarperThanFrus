// What every place has grown: see tools/scenes.js
const { scene, block, hall, cut, yard, street, floor, wall, foe, civs, put, lamp, line, L, taken } = require('./scenes.js');

scene('club', 74, 66, () => {
  floor('asphalt', 46, 28, 74, 40); floor('sidewalk', 46, 26, 74, 28); floor('sidewalk', 0, 40, 74, 43); floor('concrete', 46, 0, 74, 26); floor('concrete', 0, 43, 74, 66);
  street(40.6, 40.6, 14); street(27.4, 27.4, 13, 46);
  block({ x0: 50, z0: 3, x1: 72, z1: 24, wall: 'brick', a: ['bedroom+1', 'bedroom>anarch*2', 'bath'], b: ['lobby+2', 'lounge+2', 'office!'], in: ['b0', 'w'], label: 'Гостиница «Рубин»' });
  block({ x0: 3, z0: 44, x1: 36, z1: 63, wall: 'brick', a: ['diner+3', 'shop+2', 'laundry+1'], b: ['kitchen+1', 'storage>ratghoul*2', 'boiler', 'bath'], in: ['~a0', 'a1', 'a2', 'e'], label: 'Круглосуточно' });
  block({ x0: 42, z0: 44, x1: 72, z1: 63, wall: 'concrete', a: ['garage>anarch', 'garage', 'bar+3'], b: ['workshop>anarch', 'bunk>anarch', 'storage', 'armory!'], in: ['a0', 'a2', 'w'], label: 'Гаражи Анархов', group: 'gang' });
  foe('backstage', 'guard', 41, 10, 41, 22); foe('backstage', 'guard', 39, 22, 44, 12);
  civs(4, 2, 40.4, 72, 42.6); civs(3, 47, 26.4, 72, 27.6); civs(3, 11, 12, 21, 24); civs(2, 37, 44, 41, 62);
  yard(47, 1, 49.6, 25, 3, 'trash dumpster pallet'); yard(37.2, 45, 41, 62, 4, 'trash dumpster tires pallet', .9); yard(46, 30, 73, 39, 3, 'car puddle car'); yard(4, 40.8, 72, 42.4, 7, 'bench kiosk trash hydrant plant bike phonebooth', 1);
  line('alt', 'laura', 61, 21, 180); line('alt', 'stash_club', 39.6, 52); line('alt', 'bin_club', 48.2, 14);
});

scene('metro', 88, 64, () => {
  cut(52, 17, 2); hall(52.15, 17, 57, 17, 'metro', 'tilewall', -3);
  block({ x0: 57, z0: 4, x1: 86, z1: 30, y: -3, wall: 'tilewall', inner: 'concrete', cor: 'metro', a: ['waiting+2', 'cave>ratghoul*2', 'server!'], b: ['shop+1', 'cave', 'boiler>ratghoul'], in: ['~w', '~b1@71.5'], label: 'Переход' });
  cut(28, 32, 2); hall(28, 32.15, 28, 36, 'concrete', 'concrete', -3);
  block({ x0: 8, z0: 36, x1: 54, z1: 60, y: -3, wall: 'concrete', inner: 'concrete', cor: 'gravel', a: ['cave>ratghoul', 'bunk+1', 'cave', 'archive!'], b: ['boiler', 'cell>gargoyle', 'cave>ratghoul*2', 'storage+1', 'cellar'], in: ['~a1@28'], label: 'Старая ветка' });
  floor('gravel', 60, 36, 86, 60, -3); hall(71.5, 30.15, 71.5, 36, 'gravel', 'tilewall', -3); for (const w of [[60, 36, 86, 36], [60, 60, 86, 60], [60, 36, 60, 60], [86, 36, 86, 60]]) wall('tilewall', ...w, 4, -3, w[1] === 36 && w[3] === 36 ? [[71.5, 2]] : []);
  yard(61, 38, 85, 59, 9, 'wagon rubble barrel trash pyre rubble cage crate pallet', 1.6); lamp(72, 0, 48, '.4 .7 .6', 9); foe('depot', 'lupine', 78, 54, 66, 44); civs(2, 62, 40, 84, 58); civs(4, 20, 11, 51, 23);
  line('alt', 'kira', 72, 41, 180); line('alt', 'broker', 47, 57, 180);
});

scene('forest', 100, 84, () => {
  floor('grass', 60, 0, 100, 50); floor('grass', 0, 50, 100, 84); floor('dirt', 26, 41, 74, 44); floor('dirt', 71, 26, 75, 60); floor('dirt', 24, 46, 27, 60); floor('dirt', 27, 58, 74, 61);
  block({ x0: 66, z0: 5, x1: 94, z1: 24, wall: 'planks', inner: 'planks', cor: 'planks', a: ['bedroom', 'workshop>anarch', 'storage'], b: ['lounge+1', 'kitchen', 'armory!'], in: ['b0', 'w'], label: 'Охотничий дом' });
  block({ x0: 8, z0: 63, x1: 38, z1: 81, wall: 'planks', inner: 'planks', cor: 'dirt', a: ['workshop+1', 'storage>anarch*2'], b: ['garage', 'boiler', 'bunk>anarch'], in: ['a0', 'e'], label: 'Лесопилка' });
  block({ x0: 60, z0: 64, x1: 90, z1: 81, wall: 'ruin', inner: 'ruin', cor: 'stone', a: ['chapel', 'crypt>cultist*2'], b: ['cellar', 'crypt', 'cell'], in: ['~a0', 'e'], label: 'Скит', group: 'cult' });
  foe('pack', 'lupine', 48, 66, 48, 52); foe('hunters', 'hunter', 86, 46, 78, 34); foe('hunters', 'hunter', 90, 40, 84, 54); civs(2, 76, 30, 96, 58); civs(2, 28, 52, 58, 80);
  yard(76, 28, 98, 60, 9, 'tomb pyre rubble bench tomb crate fence bush barrel', 2); yard(40, 63, 58, 82, 8, 'rubble tomb deadtree bush pallet pyre', 2); yard(2, 52, 22, 61, 5, 'car bush rubble deadtree trash', 1.6); yard(28, 46, 70, 57, 8, 'bush deadtree rubble deadtree bench', 2); lamp(48, 3, 70, '.4 .5 .9', 9); lamp(86, 3, 40, '.5 .6 .9', 9); line('trees', 34, 9);
});

scene('clinic', 92, 74, () => {
  floor('planks', 60, 28, 92, 42); floor('planks', 0, 42, 92, 74); floor('concrete', 60, 2, 92, 28);
  block({ x0: 64, z0: 5, x1: 90, z1: 26, wall: 'plaster', a: ['ward+2', 'lab', 'surgery>surgeon!'], b: ['waiting+2', 'ward>orderly*2', 'laundry+1'], in: ['b0', 'w'], label: 'Корпус Б', group: 'wing' });
  block({ x0: 3, z0: 46, x1: 40, z1: 70, wall: 'metal', inner: 'concrete', cor: 'concrete', a: ['storage>patron*2', 'garage', 'office+1'], b: ['storage', 'bunk+2', 'cell>orderly', 'boiler'], in: ['a0', 'e'], label: 'Склад №4' });
  block({ x0: 50, z0: 48, x1: 88, z1: 70, wall: 'brick', a: ['bar+3', 'kitchen+1', 'shop+1'], b: ['bedroom+1', 'laundry', 'storage>patron', 'armory!'], in: ['~a0', 'a2', 'w'], label: 'Портовая гостиница' });
  yard(62, 29, 90, 45, 6, 'container pallet container crate trash container', 1.7); yard(41, 46, 49, 72, 4, 'crate barrel pallet trash', 1.4); street(43.5, 43.5, 15); civs(4, 6, 40, 60, 45); civs(3, 60, 30, 90, 46);
  line('alt', 'doctor', 68, 22, 180); line('alt', 'stash_clinic', 45, 64);
});

scene('roof', 84, 68, () => {
  cut(50.2, 30, 3); cut(26, 36.2, 3); floor('roof', 50, 4, 82, 36, 2); floor('roof', 13, 36, 82, 66, 2);
  for (const q of ['50.4 3.6 82.4 4', '82 4 82.4 66.4', '13 66 82 66.4', '12.6 36.4 13 66.4']) line('box concrete ' + q + ' .9 2');
  block({ x0: 54, z0: 6, x1: 80, z1: 25, y: 2, wall: 'glass', inner: 'plaster', cor: 'carpet', a: ['office', 'gallery+1', 'server!'], b: ['salon+2', 'bar>patron', 'bedroom'], in: ['~b0', 'w'], label: 'Пентхаус' });
  block({ x0: 17, z0: 44, x1: 44, z1: 63, y: 2, wall: 'concrete', cor: 'metal', a: ['boiler', 'workshop>patron'], b: ['storage', 'bunk>patron', 'server'], in: ['a0', 'e'], label: 'Технический этаж' });
  yard(52, 28, 80, 42, 6, 'vent plant bench vent antenna crate', 1.8); yard(48, 45, 80, 64, 9, 'vent crate vent antenna pallet generator pipes plant', 1.9); lamp(66, 5, 34, '.5 .55 .8', 9); lamp(62, 5, 56, '.6 .5 .7', 9); foe('terrace', 'patron', 60, 50, 74, 60); foe('terrace', 'patron', 70, 54, 54, 40);
});

scene('station', 90, 72, () => {
  floor('asphalt', 58, 29, 90, 40); floor('sidewalk', 58, 26, 90, 29); floor('sidewalk', 0, 40, 90, 43); floor('concrete', 58, 7, 90, 13); floor('gravel', 58, 0, 90, 7, -1); floor('concrete', 52.2, 13, 90, 26); floor('concrete', 0, 43, 90, 72);
  street(41, 41, 14); street(27.4, 27.4, 14, 58);
  block({ x0: 58, z0: 14.5, x1: 88, z1: 25.5, wall: 'brick', a: ['waiting+3', 'diner+2', 'police>police*2'.replace('police>', 'office>'), 'cell+1'], in: ['~b0', 'e', 'w'], label: 'Пригородные кассы' });
  block({ x0: 3, z0: 45, x1: 40, z1: 69, wall: 'brick', a: ['bar+3', 'shop+2', 'lobby+2'], b: ['kitchen', 'bedroom+1', 'bedroom>patron*2', 'laundry'], in: ['~a0', 'a1', 'a2', 'e'], label: 'Привокзальная гостиница' });
  block({ x0: 48, z0: 45, x1: 87, z1: 69, wall: 'metal', inner: 'concrete', cor: 'concrete', a: ['garage+1', 'workshop', 'storage>inquisition*2'], b: ['storage', 'bunk>inquisition', 'armory!', 'boiler'], in: ['a0', 'a2', 'w'], label: 'Депо', group: 'depot' });
  yard(60, 8, 88, 12, 3, 'bench trash vending', 1); yard(41, 46, 47, 70, 4, 'trash dumpster pallet bike', 1.2); yard(4, 41, 88, 42.4, 6, 'kiosk bench trash bike plant hydrant', 1); yard(59, 31, 88, 39, 3, 'car car puddle'); civs(5, 2, 40.4, 88, 42.6); civs(4, 8, 14, 32, 25); civs(3, 59, 7.5, 88, 12.5);
  line('alt', 'zoya', 66, 10, 180);
});

scene('opera', 80, 72, () => {
  floor('asphalt', 50, 34, 80, 42); floor('sidewalk', 50, 31, 80, 34); floor('sidewalk', 0, 42, 80, 45); floor('concrete', 42.2, 2, 80, 31); floor('concrete', 0, 45, 80, 72); street(43, 43, 14); street(32.4, 32.4, 13, 50);
  block({ x0: 46, z0: 4, x1: 78, z1: 28, wall: 'stone', a: ['dressing+1', 'dressing+2', 'props>patron*2', 'bath'], b: ['gallery+2', 'salon+2', 'archive!', 'office>guard'], in: ['~b0', 'w', 'e'], label: 'Артистический корпус' });
  block({ x0: 3, z0: 47, x1: 38, z1: 69, wall: 'brick', a: ['diner+3', 'gallery+1', 'shop+1'], b: ['kitchen', 'cellar>ratghoul*2', 'storage', 'bath'], in: ['~a0', 'a1', 'a2', 'e'], label: 'Кафе «Антракт»' });
  block({ x0: 45, z0: 47, x1: 77, z1: 69, wall: 'gothic', a: ['library+1', 'salon', 'lobby+2'], b: ['bedroom', 'crypt>hound', 'armory!'], in: ['a0', 'a2', 'w'], label: 'Дом Тореадоров', group: 'house' });
  yard(39, 48, 44, 70, 3, 'trash dumpster plant', 1.2); yard(4, 43, 78, 44.5, 7, 'bench plant kiosk bench trash fountain', .9); yard(52, 35, 78, 41, 3, 'car car puddle'); civs(6, 2, 42.4, 78, 44.6); civs(5, 10, 24, 40, 30); civs(3, 10, 11, 30, 22);
});

scene('pavilion', 80, 68, () => {
  floor('asphalt', 50, 28, 80, 38); floor('asphalt', 0, 38, 80, 68); floor('asphalt', 42.2, 2, 80, 28); street(39, 39, 14);
  block({ x0: 46, z0: 4, x1: 78, z1: 26, wall: 'brick', a: ['props', 'dressing+2', 'props>patron*2'], b: ['lobby+2', 'server!', 'office+1'], in: ['b0', 'w'], label: 'Павильон №4' });
  block({ x0: 3, z0: 42, x1: 38, z1: 65, wall: 'metal', a: ['garage', 'workshop+1', 'props>cultist'], b: ['storage>cultist*2', 'laundry', 'archive!', 'cell'], in: ['a0', 'e'], label: 'Цех декораций', group: 'crew' });
  block({ x0: 46, z0: 42, x1: 77, z1: 65, wall: 'brick', a: ['diner+3', 'waiting+2'], b: ['kitchen', 'bunk>patron', 'dressing+1'], in: ['~a0', 'w'], label: 'Столовая киностудии' });
  yard(52, 29, 78, 40, 4, 'car crate softbox pallet', 1.6); yard(39, 43, 45, 66, 4, 'mannequin trash dumpster pallet', 1.2); civs(3, 10, 30, 78, 40); civs(2, 10, 18, 30, 26);
});

scene('aurora', 80, 64, () => {
  floor('dirt', 48, 26, 80, 36); floor('dirt', 0, 36, 80, 64); cut(40, 16.3, 2); hall(40.15, 16.3, 45, 16.3, 'concrete', 'concrete', 0);
  block({ x0: 45, z0: 8, x1: 78, z1: 24.6, wall: 'concrete', inner: 'concrete', cor: 'metal', a: ['cell', 'lab', 'armory>hunter!'], b: ['bunk>inquisition*2', 'server', 'chapel>inquisition'], in: ['~w'], label: 'Крыло Б', group: 'wingb' });
  block({ x0: 4, z0: 42, x1: 36, z1: 61, wall: 'concrete', inner: 'concrete', cor: 'concrete', a: ['garage>inquisition', 'bunk>hunter'], b: ['kitchen', 'boiler', 'storage'], in: ['a0', 'e'], label: 'Казарма', group: 'barrack' });
  block({ x0: 46, z0: 40, x1: 76, z1: 61, wall: 'metal', inner: 'metal', cor: 'metal', a: ['workshop', 'archive!'], b: ['cell', 'surgery>surgeon', 'storage'], in: ['a0', 'w'], label: 'Полевая лаборатория', group: 'field' });
  yard(44, 28, 78, 38, 6, 'crate fence antenna generator pallet rubble', 1.6); yard(37, 40, 45, 62, 4, 'rubble bush deadtree crate', 1.4); lamp(60, 3, 33, '.6 .7 .5', 8); lamp(20, 3, 38, '.6 .7 .5', 8); foe('gate', 'inquisition', 52, 34, 70, 31); foe('gate', 'inquisition', 40, 38, 30, 38);
});

scene('crypt', 72, 78, () => {
  cut(32, 12, 1.5); hall(32.15, 12, 36, 12, 'stone', 'stone', 0); cut(28, 36, 1.5); hall(28.15, 36, 33, 36, 'stone', 'stone', 0); cut(15, 44, 1.5); hall(15, 44.15, 15, 50, 'stone', 'stone', 0);
  block({ x0: 36, z0: 3, x1: 70, z1: 21, wall: 'stone', inner: 'stone', cor: 'stone', a: ['crypt>elders', 'library', 'crypt'], b: ['cellar>ratghoul*2', 'chapel', 'armory!'], in: ['~w'], label: 'Галерея предков' });
  block({ x0: 33, z0: 26, x1: 70, z1: 46, wall: 'stone', inner: 'stone', cor: 'stone', a: ['crypt', 'crypt>gargoyle', 'archive!'], b: ['cell>ratghoul', 'cellar', 'crypt>elders*2'], in: ['~w'], label: 'Костница', group: 'bones' });
  block({ x0: 5, z0: 50, x1: 60, z1: 75, wall: 'stone', inner: 'stone', cor: 'stone', a: ['cave>ratghoul', 'crypt', 'chapel>cultist*2', 'cellar'], b: ['cell', 'cave', 'surgery!', 'crypt>gargoyle', 'library'], in: ['~a0@15'], label: 'Нижний ярус', group: 'low' });
});

scene('flat', 76, 66, () => {
  floor('asphalt', 44, 27, 76, 36); floor('sidewalk', 44, 24, 76, 27); floor('sidewalk', 0, 36, 76, 39); floor('concrete', 36.2, 2, 76, 24); floor('concrete', 0, 39, 76, 66); street(37, 37, 14); street(25.4, 25.4, 13, 44);
  block({ x0: 40, z0: 3, x1: 74, z1: 22, wall: 'brick', a: ['bedroom+1', 'kitchen+1', 'bedroom>patron*2', 'bath'], b: ['lobby+1', 'lounge+2', 'laundry+1', 'office'], in: ['~b0', 'b2'], label: 'Четвёртый подъезд' });
  block({ x0: 3, z0: 41, x1: 36, z1: 63, wall: 'brick', a: ['shop+3', 'diner+2', 'shop+1'], b: ['storage>anarch', 'kitchen', 'office', 'bath'], in: ['~a0', 'a1', 'a2', 'e'], label: 'Магазин «Ночной»' });
  block({ x0: 43, z0: 41, x1: 73, z1: 63, wall: 'plaster', a: ['lobby+1', 'lounge+1', 'bedroom'], b: ['boiler>starveling', 'cellar', 'bedroom>anarch*2'], in: ['a0', 'w'], label: 'Общежитие' });
  yard(37, 42, 42, 64, 4, 'trash dumpster bike pallet', 1.2); yard(4, 37, 74, 38.5, 6, 'bench kiosk trash plant bike hydrant', .9); yard(46, 28, 74, 35, 3, 'car car puddle'); civs(5, 2, 36.4, 74, 38.6); civs(2, 45, 24.4, 74, 26.6);
});

scene('morgue', 78, 60, () => {
  floor('asphalt', 12.2, 28.3, 78, 40); floor('asphalt', 0, 32, 12.2, 40); floor('sidewalk', 0, 40, 78, 42); floor('concrete', 45.3, 2, 78, 28.3); floor('concrete', 0, 42, 78, 60); street(41, 41, 14);
  block({ x0: 48, z0: 4, x1: 76, z1: 26, wall: 'plaster', a: ['surgery', 'ward>risen*2', 'lab!'], b: ['waiting+2', 'office+1', 'archive>risen'], in: ['b0', 'w'], label: 'Судебная экспертиза', group: 'dead' });
  block({ x0: 3, z0: 43.5, x1: 38, z1: 58, wall: 'brick', a: ['chapel+2', 'shop+1', 'garage>orderly*2'], in: ['~a0', 'a1', 'e'], label: 'Ритуальные услуги' });
  block({ x0: 44, z0: 43.5, x1: 75, z1: 58, wall: 'concrete', a: ['boiler>risen', 'storage', 'bunk+1'], in: ['a0', 'a2'], label: 'Крематорий', group: 'ash' });
  yard(14, 30, 76, 39, 6, 'car gurney trash car dumpster puddle', 1.8); civs(4, 2, 38, 76, 41.6);
});

scene('refuge', 78, 64, () => {
  floor('dirt', 46, 24, 78, 36); floor('dirt', 0, 36, 78, 64); floor('grass', 46, 0, 78, 24); floor('grass', 40, 40, 46, 62);
  block({ x0: 50, z0: 5, x1: 76, z1: 23, wall: 'stone', inner: 'planks', cor: 'planks', a: ['bedroom+2', 'ward+2', 'chapel'], b: ['kitchen+1', 'waiting+2', 'laundry+1'], in: ['~b0', 'b2'], label: 'Странноприимный дом' });
  block({ x0: 4, z0: 42, x1: 38, z1: 61, wall: 'ruin', inner: 'planks', cor: 'dirt', a: ['garage', 'workshop+1', 'bunk+2'], b: ['storage', 'cellar>hunter*2', 'crypt'], in: ['a0', 'e'], label: 'Старая мастерская' });
  yard(42, 40, 76, 62, 16, 'tomb tomb deadtree tomb statue tomb bush tomb pyre', 1.8); lamp(60, 3, 50, '.4 .5 .8', 9); foe('graves', 'hunter', 66, 52, 52, 44); foe('graves', 'hunter', 70, 44, 62, 58); yard(20, 27, 76, 38, 6, 'bench pyre crate fence bush car', 1.8); civs(4, 10, 26, 74, 38); civs(3, 10, 8, 38, 22);
});

scene('womb', 92, 78, () => {
  const g = L(), swap = (a, b) => { const i = g.indexOf(a); if (i < 0) throw new Error('womb ' + a); g[i] = b; }; swap('ring 47 22 5.6 ws', 'ring 47 22 5.6 wse'); swap('ring 47 38 5 n', 'ring 47 38 5 nse'); swap('ring 9 38 5 n', 'ring 9 38 5 ns');
  const room = (x, z, r, open, c) => { floor('gut', x - r + .4, z - r + .4, x + r - .4, z + r - .4); line('ring', x, z, r, open); lamp(x, 2.2, z, c || '1 .3 .25', r + 3, 3); }, way = (x0, z0, x1, z1) => { const ax = z0 === z1; ax ? floor('gut', x0 - 1.4, z0 - 2, x1 + 1.4, z0 + 2) : floor('gut', x0 - 2, z0 - 1.4, x0 + 2, z1 + 1.4); line('gut', x0, z0, x1, z1); };
  room(67, 22, 6.5, 'wes'); room(83, 22, 6, 'ws', '.8 .2 .6'); room(67, 40, 6, 'nwse', '.9 .5 .2'); room(83, 42, 6.5, 'ns'); room(83, 62, 7, 'nw', '.5 .6 .4'); room(66, 62, 6.5, 'nwe'); room(47, 60, 6.5, 'nwe', '.8 .2 .5'); room(28, 61, 7, 'we'); room(9, 60, 6, 'ne', '1 .4 .2');
  way(53.2, 22, 59.8, 22); way(74.2, 22, 76.4, 22); way(67, 29.2, 67, 33.4); way(83, 28.6, 83, 34.8); way(52.6, 38, 60.4, 38); way(67, 46.6, 67, 55); way(83, 49.2, 83, 54.4); way(73.2, 62, 75.4, 62); way(54.2, 61, 58.8, 61); way(47, 43.6, 47, 52.8); way(35.6, 60, 39.8, 60); way(15.6, 60, 20.4, 60); way(9, 43.6, 9, 53.4);
  for (const [x, z] of [[67, 22], [83, 22], [83, 42], [66, 62], [47, 60], [28, 61], [9, 60], [83, 62]]) { yard(x - 4, z - 4, x + 4, z + 4, 3, 'cyst cord eyes', 1.7); } for (const [x, z, q] of [[56.5, 22, 90], [67, 31.5, 0], [56, 38, 90], [47, 48, 0], [67, 51, 0], [9, 48, 0]]) put('ribs', x, z, q);
  [[70, 25], [86, 45], [63, 65], [31, 64], [6, 62]].forEach(([x, z], i) => line('obj', 's_womb' + (5 + i), 'cyst', x, z, 0, '| Вздутие'));
  foe('brood3', 'fleshling', 65, 20, 67, 38); foe('brood4', 'fleshling', 83, 40, 83, 24); foe('brood4', 'cultist', 81, 44, 83, 60); foe('brood5', 'fleshling', 28, 59, 45, 60); foe('brood5', 'cultist', 26, 62, 11, 60); foe('brood6', 'fleshling', 66, 60, 81, 62);
});

// ---------------------------------------------------------------- where the last choice of the night leads

scene('court', 92, 76, () => {
  floor('asphalt', 0, 62, 92, 76); floor('sidewalk', 0, 59, 92, 62); floor('stone', 8, 46, 84, 59); floor('grass', 0, 0, 8, 59); floor('grass', 84, 0, 92, 59); street(61, 61, 14);
  floor('carpet', 34, 22, 58, 46); floor('stone', 34, 4, 58, 22); floor('carpet', 43.5, 9, 48.5, 22, .01); floor('stone', 40, 4, 52, 9, .4);
  wall('gothic', 34, 4, 58, 4, 6, 0); wall('gothic', 34, 22, 58, 22, 5, 0, [[46, 1.5]]); wall('gothic', 34, 46, 58, 46, 6, 0, [[46, 1.5]]);
  line('door court_gate metal 46 46 x | Дворец Принца'); line('door court_throne wood 46 22 x | Тронный зал'); for (const p of [[46, 46], [46, 22]]) put('rug', p[0], p[1] + (p[1] === 46 ? 3 : 4), 0);
  block({ x0: 8, z0: 4, x1: 34, z1: 46, ax: 'z', wall: 'gothic', cor: 'carpet', a: ['library', 'bedroom>court', 'armory!', 'kitchen+2'], b: ['salon+1', 'gallery>court*2', 'office', 'lobby>court'], in: ['~b3', 'b1'], label: 'Западное крыло', group: 'west', h: 5 });
  block({ x0: 58, z0: 4, x1: 84, z1: 46, ax: 'z', wall: 'gothic', cor: 'carpet', a: ['chapel', 'salon>court*2', 'gallery', 'dressing+1'], b: ['crypt>hound', 'archive!', 'bedroom', 'cellar>gargoyle'], in: ['~a3', 'a1'], label: 'Восточное крыло', group: 'east', h: 5 });
  put('throne', 46, 6, 0); for (const x of [38, 54]) for (const z of [10, 15, 19, 27, 34, 41]) put('pillar', x, z, 0); for (const x of [41, 51]) { put('candles', x, 6, 0); put('statue', x, 25, 0); put('statue', x, 43.6, 180); } for (const z of [30, 38]) for (const x of [36, 56]) put('painting', x === 36 ? 34.25 : 57.75, z, x === 36 ? 90 : -90);
  lamp(46, 4, 8, '1 .3 .25', 10); lamp(46, 4, 17, '.9 .6 .35', 9); for (const z of [27, 34, 41]) lamp(46, 4, z, '1 .7 .4', 9);
  put('fountain', 46, 53, 0); yard(10, 48, 82, 58, 14, 'plant statue bench plant lamp hedge hedge', 1.8); yard(14, 65, 90, 74, 5, 'car car puddle car', 2);
  line('npc prince prince 46 8.6 0 | Принц'); foe('west', 'court', 30, 52, 60, 52); foe('hallway', 'court', 42, 36, 50, 28); foe('hallway', 'court', 50, 40, 42, 30); foe('thronehall', 'court', 41, 13, 41, 19); foe('thronehall', 'hound', 51, 13, 51, 19); civs(3, 4, 59.4, 88, 61.6);
}, `size 92 76
spawn 6 69
rain
fog .06 .03 .06 13 30
ambient .26 .21 .25
moon .3 .22 .36
exit exit_court car 4 73 90 | Машина котерии
`);

scene('pier', 108, 60, () => {
  line('deco water -20 -20 130 80 -1'); floor('asphalt', 0, 0, 22, 60); floor('planks', 22, 0, 108, 60);
  block({ x0: 26, z0: 4, x1: 58, z1: 24, wall: 'metal', inner: 'concrete', cor: 'concrete', a: ['storage>hunt*2', 'garage', 'office'], b: ['storage', 'bunk>hunt', 'boiler'], in: ['w', 'e', 'b0'], label: 'Склад рыбзавода', group: 'fish' });
  block({ x0: 26, z0: 36, x1: 58, z1: 56, wall: 'brick', a: ['bar+3', 'kitchen+1', 'shop+1'], b: ['bedroom', 'storage>hunt*2', 'armory!'], in: ['~a0', 'a2', 'e'], label: 'Кабак «Якорь»', group: 'inn' });
  block({ x0: 66, z0: 30, x1: 94, z1: 50, wall: 'metal', inner: 'concrete', cor: 'metal', a: ['workshop>hunt', 'storage'], b: ['boiler', 'cell', 'office>hunt'], in: ['a0', 'w', 'e'], label: 'Эллинг', group: 'slip' });
  yard(24, 25, 100, 29.5, 6, 'crate barrel pallet crate', 1.6); yard(62, 3, 98, 27, 10, 'container pallet container crate barrel crane container', 2); yard(3, 3, 21, 50, 7, 'car trash car dumpster lamp kiosk', 2); street(30.5, 30.5, 14, 60); lamp(40, 4, 30, '.6 .7 .9', 9); lamp(82, 4, 14, '.6 .7 .9', 10); lamp(101, 3, 28, '.9 .7 .4', 8);
  foe('dock', 'hunt', 72, 26, 90, 8); foe('dock', 'hunt', 86, 27, 68, 10); foe('dock', 'boss', 97, 26, 97, 36); civs(3, 4, 4, 20, 50); line('prop boat 104.5 20 0');
}, `size 108 60
spawn 5 54
rain
fog .05 .07 .11 12 30
ambient .22 .24 .3
moon .3 .36 .5
exit exit_pier boat 104.5 32 0 | Катер
`);

scene('den', 88, 72, () => {
  floor('asphalt', 0, 0, 88, 72); floor('concrete', 26, 8, 78, 46, .01);
  wall('metal', 26, 8, 78, 8, 7, 0); wall('metal', 26, 46, 78, 46, 7, 0, [[40, 5], [66, 3]]); wall('metal', 26, 8, 26, 46, 7, 0, [[34, 3]]); wall('metal', 78, 8, 78, 46, 7, 0);
  for (const x of [38, 52, 66]) for (const z of [18, 30, 40]) put('pillar', x, z, 0);
  for (const [x, z] of [[33, 24], [45, 35], [59, 24], [72, 35]]) { put('car', x, z, 90 * ((x + z) % 2)); lamp(x, 4.5, z, '1 .7 .35', 9); }
  put('counter', 33, 11, 0); put('counter', 35.2, 11, 0); put('fridge', 37.2, 9, 0); put('speaker', 29, 10, 20); put('dj', 31, 14, 90); put('piano', 28, 18, 90);
  for (const s of [-1, 1]) { put('tires', 52 + s * 2.6, 11, 0); put('tires', 52 + s * 3.8, 12.4, 0); put('pyre', 52 + s * 6, 14, 0); lamp(52 + s * 6, 1.6, 14, '1.5 .6 .2', 7, 1); put('graffiti', 52 + s * 5, 8.25, 0); }
  put('throne', 52, 9.6, 0); lamp(52, 4, 13, '1 .3 .2', 11); yard(28, 20, 76, 44, 12, 'workbench tires barrel couch crate generator tires table', 1.8);
  block({ x0: 4, z0: 6, x1: 21, z1: 44, ax: 'z', wall: 'brick', cor: 'concrete', a: ['bunk>hunt', 'kitchen', 'armory!'], b: ['bar>hunt', 'garage', 'storage>hunt'], in: ['~b1', 'b2'], label: 'Клуб мотоциклистов', group: 'west' });
  block({ x0: 48, z0: 54, x1: 84, z1: 69, wall: 'metal', inner: 'concrete', cor: 'concrete', a: ['workshop', 'garage>hunt', 'storage'], b: ['boiler', 'cell', 'bunk>hunt'], in: ['~a0', 'w'], label: 'Разборка', group: 'scrap' });
  yard(4, 47, 45, 58, 12, 'bike bike car bike tires pyre bike dumpster', 1.9); yard(28, 48, 84, 52.5, 6, 'bike pallet bike trash bike barrel', 1.6); street(60.5, 60.5, 14, 4, 46);
  foe('gate', 'hunt', 40, 50, 30, 52); foe('gate', 'hunt', 45, 49, 60, 50); foe('floor', 'hunt', 45, 26, 64, 36); foe('floor', 'hunt', 60, 34, 42, 24); foe('dais', 'hunt', 47, 17, 57, 17); foe('dais', 'boss', 52, 19, 52, 24);
  line('npc baron baron 52 11.6 0 | Барон Рэйвен');
}, `size 88 72
spawn 7 66
rain
fog .07 .035 .025 13 30
ambient .27 .21 .19
moon .28 .22 .3
exit exit_den car 4 69 90 | Машина котерии
`);

scene('bridge', 132, 40, () => {
  line('deco water -20 -20 160 60 -7'); floor('asphalt', 0, 6, 132, 34); floor('sidewalk', 0, 6, 132, 9, .15); floor('sidewalk', 0, 31, 132, 34, .15); for (let x = 4; x < 130; x += 6) floor('white', x, 19.9, x + 3, 20.1, .015);
  for (const z of [6, 34]) { wall('metal', 0, z, 132, z, 1.2, 0); for (const x of [22, 50, 78, 106]) { line('box concrete', x - 1, z === 6 ? 4 : 34.2, x + 1, z === 6 ? 5.8 : 36, 13); } }
  for (let x = 9; x < 130; x += 14) for (const z of [8, 32]) { put('lamp', x, z, 0); lamp(x, 3.6, z, '.9 .6 .3', 7, x % 3 === 0 ? 1 : 0); }
  for (const [x, z, a] of [[18, 14, 80], [21, 26, 100], [30, 22, 60], [37, 12, 95], [41, 28, 20], [55, 15, 110], [60, 25, 75], [72, 13, 90], [76, 27, 40], [90, 21, 85], [97, 12, 120], [100, 28, 90]]) put('car', x, z, a);
  for (const [x, z, a] of [[48, 21, 0], [68, 20, 12], [84, 12, 90], [86, 29, 90], [110, 14, 4]]) put('container', x, z, a);
  for (const [x, z] of [[34, 18], [64, 11], [93, 27], [106, 22]]) { put('pyre', x, z, 0); lamp(x, 1.6, z, '1.5 .6 .2', 7, 1); }
  yard(14, 10, 126, 30, 16, 'crate barrel tires fence pallet rubble', 1.8);
  foe('front', 'hunt', 28, 16, 28, 27); foe('front', 'hunt', 33, 25, 44, 14); foe('middle', 'hunt', 57, 20, 66, 28); foe('middle', 'hunt', 64, 15, 54, 28); foe('middle', 'hunt', 70, 29, 80, 18); foe('back', 'hunt', 88, 17, 96, 24); foe('back', 'hunt', 95, 18, 86, 24); foe('last', 'boss', 116, 20, 116, 26);
}, `size 132 40
spawn 6 20
rain
fog .05 .06 .1 13 31
ambient .22 .23 .29
moon .32 .36 .5
exit exit_bridge car 126 20 90 | Заведённая машина
`);

// ---------------------------------------------------------------- where they are caught between two places: the same empty street every time
scene('street', 92, 44, () => {
  floor('asphalt', 0, 14, 92, 30); floor('sidewalk', 0, 10, 92, 14, .15); floor('sidewalk', 0, 30, 92, 34, .15); floor('asphalt', 34, 0, 41, 10); floor('asphalt', 56, 34, 63, 44); for (let x = 3; x < 90; x += 6) floor('white', x, 21.9, x + 3, 22.1, .015);
  // dead fronts with nobody at the windows, an alley on either side
  for (const [a, b, t, h] of [[0, 14, 'brick', 7], [14, 24, 'concrete', 9], [24, 34, 'brick', 6], [41, 55, 'concrete', 8], [55, 70, 'brick', 7], [70, 82, 'concrete', 6], [82, 92, 'brick', 9]]) line('box ' + t, a, 6, b, 10, h);
  for (const [a, b, t, h] of [[0, 16, 'concrete', 2.6], [16, 30, 'brick', 2.8], [30, 44, 'concrete', 2.6], [44, 56, 'brick', 2.8], [63, 78, 'concrete', 2.6], [78, 92, 'brick', 2.8]]) line('box ' + t, a, 34, b, 38, h);
  line('box brick', 34, 0, 41, .4, 5); line('box brick', 56, 43.6, 63, 44, 2.6);
  for (let x = 4; x < 92; x += 5) if (x < 33 || x > 42) put('window', x, 10.06, 0);
  for (let x = 8; x < 90; x += 14) for (const z of [13.3, 30.7]) { put('lamp', x, z, 0); lamp(x, 3.6, z, '.85 .62 .34', 7.5, x % 4 === 0 ? 1 : 0); }
  put('car', 47, 18.6, 84); put('car', 49, 25.4, 100); lamp(45.4, 1.2, 22, '.9 .15 .12', 7, 1); // across the road
  for (const [x, z, a] of [[20, 16, 90], [30, 28, 90], [66, 16, 90], [76, 28, 90], [84, 16, 90]]) put('car', x, z, a);
  put('container', 36, 5, 0); put('dumpster', 60.5, 40, 90); put('phonebooth', 26, 11.4, 0); put('kiosk', 71, 32, 180); put('hydrant', 52, 13.2, 0);
  yard(3, 11, 90, 13, 8, 'bench trash plant crate', 1.6); yard(3, 31, 90, 33, 8, 'trash bench crate barrel', 1.6); yard(35, 2, 40, 9, 2, 'trash pallet'); yard(57, 35, 62, 42, 2, 'trash crate');
}, `size 92 44
spawn 7 22
rain
fog .05 .055 .09 12 30
ambient .21 .22 .29
moon .28 .32 .47
exit exit_street car 87 22 90 | Машина котерии
`);

// ---------------------------------------------------------------- nowhere on earth: the road to the one by the barrel
scene('hearth', 68, 148, () => {
  // round meadows of dead ground and the necks between them, joined into rows so that nothing lies upon anything
  const blobs = [[34, 137, 9], [20, 114, 11], [44, 93, 12], [22, 70, 12], [34, 28, 24]], necks = [[34, 137, 20, 114, 4], [20, 114, 44, 93, 4], [44, 93, 22, 70, 4], [22, 70, 34, 46, 4.5]];
  const inside = (x, z) => blobs.some(([a, b, r]) => Math.hypot(x - a, z - b) < r) || necks.some(([a, b, c, e, w]) => { const l = (c - a) ** 2 + (e - b) ** 2, t = Math.max(0, Math.min(1, ((x - a) * (c - a) + (z - b) * (e - b)) / l)); return Math.hypot(x - a - t * (c - a), z - b - t * (e - b)) < w; });
  for (let z = 0; z < 148; z += 1) for (let x = 0, from = -1; x <= 68; x += 1) { const on = x < 68 && inside(x + .5, z + .5); if (on && from < 0) from = x; if (!on && from >= 0) { floor('mire', from, z, x, z + 1); from = -1; } }
  const stake = (x, z, a, k = 1) => { taken().push([x, z, .5, .5]); line('prop stake', x, z, a, k); };
  // the avenue: they stand on both sides and look at the road
  for (let i = 0; i < 9; i++) for (const s of [-1, 1]) { const t = i / 8, x = 34 - 14 * t, z = 131 - 13 * t; const px = x + s * 3.1, pz = z + s * 2.6; if (inside(px, pz)) stake(px, pz, s > 0 ? -60 : 120, .9 + (i % 3) * .12); }
  for (const [cx, cz, r, n] of [[20, 114, 9.6, 13], [44, 93, 10.6, 12], [22, 70, 10.6, 12], [34, 28, 22.4, 22]]) for (let i = 0; i < n; i++) { const a = i / n * 6.283 + rnd2(i, cx) * .3, x = cx + Math.sin(a) * r, z = cz + Math.cos(a) * r; if (necks.some(([p, q, c, e, w]) => { const l = (c - p) ** 2 + (e - q) ** 2, t = Math.max(0, Math.min(1, ((x - p) * (c - p) + (z - q) * (e - q)) / l)); return Math.hypot(x - p - t * (c - p), z - q - t * (e - q)) < w + .4; })) continue; stake(x, z, a * 57.3 + 180, .85 + rnd2(i, cz) * .5); }
  // far out in the oil
  for (let i = 0; i < 34; i++) { const x = rnd2(i, 5) * 68, z = rnd2(i, 9) * 146 + 1; if (!inside(x, z) && !inside(x + 1.5, z) && !inside(x - 1.5, z) && !inside(x, z + 1.5) && !inside(x, z - 1.5)) line(i % 3 ? 'prop stake' : 'prop spire', x, z, rnd2(i, 3) * 360, .9 + rnd2(i, 4) * .9, -.5); }
  yard(12, 106, 28, 122, 6, 'pyre barrel rubble slick', 2.2); yard(35, 85, 53, 101, 11, 'pyre barrel slick chair rubble barrel slick', 2); yard(13, 62, 31, 78, 9, 'cyst slick rubble cyst', 2.2);
  for (const [x, z] of [[24, 108], [14, 116], [38, 88], [50, 97], [47, 86], [18, 64], [28, 74], [30, 60], [25, 54]]) line('prop slick', x, z, rnd2(x, z) * 360, 1.4 + rnd2(z, x));
  for (const [x, z, q] of [[27, 125.5, 32], [32, 103.5, 48], [33, 81.5, -44], [28, 57, 24]]) line('prop ribs', x, z, q, 1.25);
  lamp(34, 3, 137, '.35 .8 .3', 12); lamp(20, 3, 114, '.4 .9 .35', 11); lamp(44, 3, 93, '.5 .9 .3', 11, 1); lamp(22, 3, 70, '.9 .25 .2', 12, 1); lamp(28, 3, 55, '.4 .8 .3', 9);
  // his own place: a hollow ring of oil, and what has been left about it
  taken().push([34, 30, 8.6, 8.6]); line('prop oilring', 34, 30, 0); line('npc barrelman watcher 34 17 0 | Бочкогрей'); line('prop watcher 34 17 0'); taken().push([34, 17.6, 2.4, 2.4]);
  lamp(34, 2, 18.4, '2 .8 .22', 10, 1); lamp(34, 3.5, 31, '.3 .8 .3', 13);
  for (let i = 0; i < 15; i++) { const a = rnd2(i, 21) * 6.283, r = 11 + rnd2(i, 22) * 9, x = 34 + Math.sin(a) * r, z = 28 + Math.cos(a) * r; if (Math.hypot(x - 34, z - 17) > 5 && free2(x, z)) { taken().push([x, z, .7, .7]); line('prop', i % 4 === 3 ? 'fallen' : 'chair', x, z, rnd2(i, 23) * 360); } }
  yard(14, 9, 54, 48, 12, 'pyre barrel pyre barrel barrel', 2.6); for (let i = 0; i < 13; i++) { const a = rnd2(i, 31) * 6.283, r = 8 + rnd2(i, 32) * 13; line('prop slick', 34 + Math.sin(a) * r, 28 + Math.cos(a) * r, i * 47, 1 + rnd2(i, 33) * 1.6); }
  for (const [x, z] of [[24, 22], [45, 24], [26, 39], [43, 38]]) if (free2(x, z)) stake(x, z, Math.atan2(34 - x, 17 - z) * 57.3, 1.25);
  foe('stakes', 'staker', 17, 111, 24, 117); foe('stakes', 'staker', 23, 116, 15, 112); foe('field', 'tar', 44, 90, 49, 96); foe('field', 'tar', 40, 96, 45, 88); foe('field', 'staker', 48, 92, 40, 90); foe('weaver', 'weaver', 22, 68, 22, 72); foe('weaver', 'tar', 18, 73, 27, 67);
  line('zone hearth_stakes 14 118 34 130'); line('zone hearth_field 33 82 56 101'); line('zone hearth_weaver 12 72 38 84'); line('zone hearth_ring 24 44 44 52');
}, `size 68 148
spawn 34 138
fog .036 .1 .034 15 42
ambient .27 .35 .2
moon .22 .4 .14
`);
function rnd2(a, b) { const v = Math.sin(a * 127.1 + b * 311.7) * 43758.5453; return v - Math.floor(v); }
function free2(x, z) { return taken().every(t => Math.abs(t[0] - x) >= t[2] + .6 || Math.abs(t[1] - z) >= t[3] + .6); }
