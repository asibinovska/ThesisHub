/* ПРОТОТИП: заеднички синтетички податоци. Нема врска со апликацијата и ништо не се зачувува. */
(() => {
  const AREAS = { 1: 'Веб програмирање', 2: 'Бази на податоци', 3: 'Наука за податоци', 4: 'Вештачка интелигенција',
    5: 'Софтверско инженерство', 6: 'Интеракција човек-компјутер', 7: 'Мобилни апликации', 8: 'Компјутерски мрежи',
    9: 'Машинско учење', 10: 'Сајбер безбедност', 14: 'Обработка на природен јазик', 15: 'Податочно рударење',
    16: 'Образовни технологии', 19: 'Дистрибуирани системи', 21: 'Обработка на слики' };
  // Тест-ментори (измислени) и дел од јавните академски профили, со области од базата.
  const MENTORS = {
    2: { name: 'Илина Ветрова', degree: 'Тест-сметка', areas: [1, 2], demo: true },
    3: { name: 'Бојан Миров', degree: 'Тест-сметка', areas: [3, 4], demo: true },
    4: { name: 'Елена Зорова', degree: 'Тест-сметка', areas: [5, 6], demo: true },
    5: { name: 'Марко Брегов', degree: 'Тест-сметка', areas: [7, 8], demo: true },
    6: { name: 'Теа Јаснова', degree: 'Тест-сметка', areas: [1], demo: true, busy: true },
    15: { name: 'Вангел Ајановски', degree: 'Редовен професор, д-р', areas: [2] },
    16: { name: 'Иван Китановски', degree: 'Вонреден професор, д-р', areas: [1, 3, 4, 5, 6, 9, 15, 21] },
    17: { name: 'Бојана Котеска', degree: 'Вонреден професор, д-р', areas: [3, 5, 9] },
    18: { name: 'Ефтим Здравевски', degree: 'Вонреден професор, д-р', areas: [2, 3, 4, 9] },
    19: { name: 'Ѓорѓи Маџаров', degree: 'Редовен професор, д-р', areas: [4, 5, 9] },
    20: { name: 'Горан Велинов', degree: 'Редовен професор, д-р', areas: [2, 3] },
    21: { name: 'Игор Мишковски', degree: 'Редовен професор, д-р', areas: [7, 8] },
    22: { name: 'Ивица Димитровски', degree: 'Редовен професор, д-р', areas: [4, 6, 9] },
    23: { name: 'Панче Рибарски', degree: 'Вонреден професор, д-р', areas: [5, 10] },
    24: { name: 'Петре Ламески', degree: 'Вонреден професор, д-р', areas: [3, 4, 7, 9] },
    25: { name: 'Соња Филипоска', degree: 'Редовен професор, д-р', areas: [8, 10] },
    26: { name: 'Владимир Здравески', degree: 'Вонреден професор, д-р', areas: [1, 8] },
    28: { name: 'Дејан Спасов', degree: 'Редовен професор, д-р', areas: [8] },
    29: { name: 'Димитар Трајанов', degree: 'Редовен професор, д-р', areas: [3, 7, 9, 14] },
    30: { name: 'Емил Станков', degree: 'Вонреден професор, д-р', areas: [4, 5, 15] },
    31: { name: 'Гоце Арменски', degree: 'Редовен професор, д-р', areas: [1, 5, 16] },
    32: { name: 'Иван Чорбев', degree: 'Редовен професор, д-р', areas: [1, 5, 9] },
    33: { name: 'Катерина Здравкова', degree: 'Редовен професор, д-р', areas: [4, 14, 16] },
    36: { name: 'Ристе Стојанов', degree: 'Вонреден професор, д-р', areas: [8, 19] },
    37: { name: 'Соња Гиевска', degree: 'Редовен професор, д-р', areas: [6] }
  };
  const LEVELS = { BEGINNER: 'Почетно', INTERMEDIATE: 'Средно', ADVANCED: 'Напредно' };
  const KINDS = { PRACTICAL: 'Практична', RESEARCH: 'Истражувачка', THEORETICAL: 'Теоретска', MIXED: 'Комбинирана' };
  const TOPICS = window.TOPICS.map(t => ({ ...t, idea: t.s === 'IDEA', area: AREAS[t.a], level: LEVELS[t.d], kind: KINDS[t.k],
    months: t.n + (t.n === 1 ? '\u00a0месец' : '\u00a0месеци'), tags: t.tech.split(',').map(x => x.trim()),
    mentor: t.m ? MENTORS[t.m] : null, open: t.s !== 'IDEA' && !MENTORS[t.m]?.busy, related: (t.rel || []).map(id => MENTORS[id]).filter(Boolean) }));
  // Вистинските теми за бази и веб се први за да се видат двата вида веднаш.
  const byId = id => TOPICS.find(t => t.id === Number(id));

  const STUDENT = { name: 'Мила Лазарова', first: 'Мила', index: '290007', program: 'Примена на информациски технологии' };
  const MENTOR = MENTORS[2];
  const DRAFT = { title: 'Платформа за размена на книги', saved: '31.12.2026', step: 2, steps: 3 };

  // Секој вид настан има свое име. Во апликацијата сега три од нив се прикажуваат како „Прифатено“.
  const EVENTS = {
    submitted: { title: 'Предлогот е поднесен', who: 'student', tone: 'info', icon: 'send' },
    review: { title: 'Менторот почна со разгледување', who: 'mentor', tone: 'info', icon: 'eye' },
    revision: { title: 'Менторот побара измени', who: 'mentor', tone: 'warn', icon: 'edit' },
    resubmitted: { title: 'Поднесена е изменета верзија', who: 'student', tone: 'info', icon: 'redo' },
    accepted: { title: 'Менторот го прифати предлогот', who: 'mentor', tone: 'good', icon: 'check' },
    studentReady: { title: 'Студентот потврди подготвеност', who: 'student', tone: 'good', icon: 'user' },
    mentorReady: { title: 'Менторот потврди подготвеност', who: 'mentor', tone: 'good', icon: 'user' },
    completed: { title: 'Прелиминарната согласност е завршена', who: 'both', tone: 'done', icon: 'flag' },
    cancelled: { title: 'Согласноста е откажана', who: 'mentor', tone: 'bad', icon: 'x' },
    rejected: { title: 'Менторот го одби предлогот', who: 'mentor', tone: 'bad', icon: 'x' },
    withdrawn: { title: 'Студентот го повлече предлогот', who: 'student', tone: 'mute', icon: 'undo' }
  };
  const E = (type, when, text, extra) => ({ type, when, text, ...EVENTS[type], ...extra });
  const NOTE = 'Прецизирај како ќе го мериш успехот на откривањето преклопени термини и додади барем два тест-распореди.';
  const s1 = E('submitted', '04.03.2026 10:20', 'Верзија 1 е испратена до менторот.');
  const s2 = E('review', '06.03.2026 09:05');
  const s3 = E('revision', '09.03.2026 14:40', NOTE);
  const s4 = E('resubmitted', '12.03.2026 18:15', 'Верзија 2 содржи план за мерење и три тест-распореди.');
  const s5 = E('review', '13.03.2026 11:30');
  const s6 = E('accepted', '16.03.2026 12:10', 'Постигната е прелиминарна согласност. Темата е резервирана.');
  const s7 = E('studentReady', '18.03.2026 16:45');
  const s8 = E('mentorReady', '19.03.2026 09:30');
  const s9 = E('completed', '19.03.2026 09:30', 'Двете страни потврдија. Согласноста повеќе не може да се менува.');

  // stage: 1 поднесување, 2 разгледување, 3 согласност, 4 завршено. turn: кој е на потег.
  const STATES = {
    submitted: { label: 'Поднесено', tone: 'info', stage: 1, turn: 'mentor', version: 1, events: [s1],
      head: 'Чека да го отвори менторот', next: 'Илина Ветрова треба да почне со разгледување. Сега не треба да правиш ништо.', actions: ['withdraw'] },
    review: { label: 'Во разгледување', tone: 'info', stage: 2, turn: 'mentor', version: 1, events: [s1, s2],
      head: 'Менторот го разгледува предлогот', next: 'Илина Ветрова ќе прифати, ќе одбие или ќе побара измени.', actions: ['withdraw'] },
    revision: { label: 'Потребни се измени', tone: 'warn', stage: 2, turn: 'student', version: 1, events: [s1, s2, s3], note: NOTE,
      head: 'Измени го предлогот', next: 'Менторот остави забелешка. Дополни го предлогот и поднеси нова верзија.', actions: ['resubmit', 'withdraw'] },
    accepted: { label: 'Прифатено, чека потврди', tone: 'good', stage: 3, turn: 'both', version: 2, events: [s1, s2, s3, s4, s5, s6],
      head: 'Потврди ја подготвеноста', next: 'Провери дали темата и обемот се договорени. Согласноста завршува кога ќе потврдите и ти и менторот.', actions: ['ready', 'cancel'] },
    waiting: { label: 'Чека потврда од менторот', tone: 'good', stage: 3, turn: 'mentor', version: 2, events: [s1, s2, s3, s4, s5, s6, s7],
      head: 'Останува уште потврда од менторот', next: 'Ти потврди. Илина Ветрова треба да ја потврди својата подготвеност.', actions: ['cancel'] },
    completed: { label: 'Завршена согласност', tone: 'done', stage: 4, turn: 'student', version: 2, events: [s1, s2, s3, s4, s5, s6, s7, s8, s9],
      head: 'Продолжи со официјалната пријава', next: 'Делот во ThesisHub заврши. Официјалната пријава се прави на факултетот, според постапката на ФИНКИ.', actions: ['official'] },
    cancelled: { label: 'Откажана согласност', tone: 'bad', stage: 3, turn: 'student', closed: true, version: 2,
      events: [s1, s2, s3, s4, s5, s6, E('cancelled', '20.03.2026 13:00', 'Причина: темата ќе се работи во друг обем.')],
      head: 'Избери како да продолжиш', next: 'Темата е повторно слободна. Предлогот можеш да го искористиш како основа за нов нацрт.', actions: ['copy', 'browse'] },
    rejected: { label: 'Одбиено', tone: 'bad', stage: 2, turn: 'student', closed: true, version: 1,
      events: [s1, s2, E('rejected', '09.03.2026 14:40', 'Причина: обемот е преголем за планираните три месеци.')],
      head: 'Избери како да продолжиш', next: 'Прочитај ја причината, па прилагоди го предлогот или избери друга тема.', actions: ['copy', 'browse'] },
    withdrawn: { label: 'Повлечено', tone: 'mute', stage: 1, turn: 'student', closed: true, version: 1,
      events: [s1, E('withdrawn', '05.03.2026 08:50', 'Менторот повеќе не го разгледува предлогот.')],
      head: 'Предлогот е повлечен', next: 'Можеш да го искористиш како основа за нов нацрт.', actions: ['copy', 'browse'] }
  };
  const ACTIONS = {
    withdraw: { label: 'Повлечи предлог', kind: 'quiet', to: 'withdrawn', ask: 'Да се повлече предлогот?', why: 'Менторот ќе престане со разгледување. Ова не може да се врати.', yes: 'Повлечи' },
    resubmit: { label: 'Измени и поднеси', kind: 'main', form: true },
    ready: { label: 'Потврди подготвеност', kind: 'main', to: 'waiting', ask: 'Да се потврди подготвеноста?', why: 'Менторот ќе ја види твојата потврда. Ова не е официјална пријава.', yes: 'Потврди' },
    cancel: { label: 'Откажи согласност', kind: 'quiet', to: 'cancelled', ask: 'Да се откаже согласноста?', why: 'Темата ќе стане слободна. Затворените предлози нема повторно да се отворат.', yes: 'Откажи согласност' },
    official: { label: 'Постапка на ФИНКИ', kind: 'main', href: 'https://finki.ukim.mk/procedura-za-diplomska-rabota/' },
    copy: { label: 'Направи нов нацрт', kind: 'main', toast: 'Во апликацијата ова отвора нов нацрт со истиот текст.' },
    browse: { label: 'Најди друга тема', kind: 'plain', href: 'catalog.html' }
  };
  const PROPOSAL = { topic: byId(1), motivation: 'Сакам да ја применам темата на пример со реални правила за преклопување.',
    experience: 'Имам изработено семестрален проект со Java и HTML.' };

  /* Исти тежини како во RecommendationService: област 35, технологии 25, тип 20, ниво 10 (време е изоставено). */
  function match(answers) {
    const max = (answers.area ? 35 : 0) + (answers.tech ? 25 : 0) + (answers.kind ? 20 : 0) + (answers.level ? 10 : 0);
    return TOPICS.map(t => {
      const why = []; let got = 0;
      if (answers.area && t.a === Number(answers.area)) { got += 35; why.push('иста област'); }
      if (answers.tech && t.tags.includes(answers.tech)) { got += 25; why.push('користи ' + answers.tech); }
      if (answers.kind && t.k === answers.kind) { got += 20; why.push(t.kind.toLowerCase() + ' работа'); }
      if (answers.level && t.d === answers.level) { got += 10; why.push(t.level.toLowerCase() + ' ниво'); }
      return { topic: t, score: max ? Math.round(got / max * 100) : 0, why };
    }).filter(r => r.score > 0).sort((a, b) => b.score - a.score || a.topic.id - b.topic.id);
  }

  window.DATA = { AREAS, MENTORS, LEVELS, KINDS, TOPICS, STUDENT, MENTOR, DRAFT, STATES, ACTIONS, PROPOSAL, EVENTS, byId, match };
})();
