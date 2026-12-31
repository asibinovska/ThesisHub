/* ПРОТОТИП D: податоци и делови што ги делат сите страници. Состојбата е во адресата и во меморија. */
(() => {
  const { esc, icon, get, put, toast, plural, initials } = P, D = DATA;
  Object.assign(D.AREAS, { 11: 'Информациски системи', 12: 'Роботика', 13: 'Теорија на кодирање', 17: 'Веројатност и статистика', 18: 'Биоинформатика', 20: 'Мултимедијални системи', 22: 'Компјутерска графика' });
  const area = id => D.AREAS[id];

  /* ---- луѓе: 5 измислени тест-ментори и 23 јавни профили ---- */
  const PEOPLE = {};
  for (const id of [2, 3, 4, 5, 6]) PEOPLE[id] = { id, ...D.MENTORS[id], areas: id === 6 ? [1, 5] : D.MENTORS[id].areas };
  for (const p of PROFILES) PEOPLE[p.id] = p;
  const raw = Object.fromEntries(TOPICS.map(t => [t.id, t]));
  for (const t of D.TOPICS) { t.mid = raw[t.id].m; t.rel = (raw[t.id].rel || []).map(i => PEOPLE[i]).filter(Boolean); }
  const SUBJECTS = { 31: 'Основи на веб дизајн', 35: 'Интернет програмирање на клиентска страна', 59: 'Интернет програмирање на клиентска страна', 39: 'Дизајн на интеракцијата човек-компјутер', 51: 'Дизајн на интеракцијата човек-компјутер' };

  /* ---- состојби: истите правила од апликацијата, со посебно име за секој настан ---- */
  const S = D.STATES, last = k => S[k].events;
  const mr = { ...S.completed.events[7] };
  S.resubmitted = { ...S.submitted, label: 'Повторно поднесено', version: 2, events: last('accepted').slice(0, 4), head: 'Изменетата верзија чека разгледување', next: 'Илина Ветрова ја доби верзија 2. Сега не треба да правиш ништо.' };
  S.waiting.label = 'Чека потврда од менторот';
  S.mentorReady = { ...S.accepted, label: 'Чека твоја потврда', turn: 'student', events: [...last('accepted'), { ...mr, when: '18.03.2026 09:30' }], head: 'Останува уште твојата потврда', next: 'Менторот ја потврди подготвеноста. Кога ќе потврдиш и ти, прелиминарната согласност завршува.', actions: ['ready', 'cancel'] };
  S.submitted.next = 'Илина Ветрова го доби предлогот. Сега не треба да правиш ништо.';
  S.completed.next = 'Делот во ThesisHub е завршен. Официјалната пријава се прави на факултетот, според постапката на ФИНКИ.';
  D.ACTIONS.ready.to = 'waiting';
  const REQ = { submitted: 'Поднесено', review: 'Во разгледување', revision: 'Потребни се измени', resubmitted: 'Повторно поднесено', accepted: 'Прифатено', waiting: 'Студентот потврди', mentorReady: 'Менторот потврди', completed: 'Завршена согласност', rejected: 'Одбиено', withdrawn: 'Повлечено', cancelled: 'Откажана согласност' };
  const toneIcon = { info: 'clock', warn: 'edit', good: 'check', done: 'flag', bad: 'x', mute: 'undo' };
  const status = (label, tone) => `<span class="status ${tone}">${icon(toneIcon[tone] || 'clock', 15)}${esc(label)}</span>`;
  const avail = t => `<span class="avail ${t.idea ? 'idea' : t.open ? 'open' : 'busy'}">${P.kind(t)}</span>`;

  /* ---- бодување како во RecommendationService, со времето ---- */
  const LV = Object.keys(D.LEVELS);
  function match(a) {
    const max = (a.area ? 35 : 0) + (a.tech ? 25 : 0) + (a.kind ? 20 : 0) + (a.time ? 10 : 0) + (a.level ? 10 : 0);
    return D.TOPICS.map(t => {
      const why = []; let n = 0;
      if (a.area && t.a === +a.area) { n += 35; why.push('иста област'); }
      if (a.tech && t.tags.includes(a.tech)) { n += 25; why.push(a.tech); }
      if (a.kind && t.k === a.kind) { n += 20; why.push(t.kind.toLowerCase()); }
      else if (a.kind && (t.k === 'MIXED' || a.kind === 'MIXED')) { n += 10; why.push('делумно сроден тип'); }
      if (a.time) { const d = t.n - a.time; n += d <= 0 ? 10 : d === 1 ? 5 : 0; if (d <= 0) why.push('во рокот'); }
      if (a.level) { const g = Math.abs(LV.indexOf(a.level) - LV.indexOf(t.d)); n += Math.max(0, 10 - g * 5); if (!g) why.push(t.level.toLowerCase() + ' ниво'); }
      return { t, score: max ? Math.round(n / max * 100) : 0, why };
    }).filter(x => x.score > 0).sort((x, y) => y.score - x.score || x.t.id - y.t.id);
  }
  const grade = n => n >= 90 ? 'Одлично совпаѓање' : n >= 75 ? 'Силно совпаѓање' : n >= 60 ? 'Добро совпаѓање' : n >= 40 ? 'Делумно совпаѓање' : 'Слабо совпаѓање';

  /* ---- книга ---- */
  const titleClass = t => !t ? 'none' : t.length > 52 ? 'l' : t.length > 30 ? 'm' : '';
  const book = (title, name, size = '') => `<div class="stage ${size}" role="img" aria-label="Укоричена дипломска работа: ${esc(title || 'уште без наслов')}"><div class="book" aria-hidden="true"><div class="b-back"></div><div class="b-pages"></div><div class="b-spine"><span>${esc(title || 'Дипломска работа')}</span></div><div class="b-front">${P.cap('#e3c68c', '#e3c68c', 60)}<span class="b-kind">Дипломска работа</span><strong lang="mk" class="b-title ${titleClass(title)}">${esc(title || 'Твојот наслов')}</strong><span class="b-name">${esc(name)}</span></div></div></div>`;
  function retitle(root, title) {
    const s = root.querySelector('.stage'); s.classList.add('swap');
    setTimeout(() => { const b = s.querySelector('.b-title'); b.className = 'b-title ' + titleClass(title); b.textContent = title; s.querySelector('.b-spine span').textContent = title; s.setAttribute('aria-label', 'Укоричена дипломска работа: ' + title); s.classList.remove('swap'); }, matchMedia('(prefers-reduced-motion:reduce)').matches ? 0 : 200);
  }

  /* ---- листа за избор: combobox со тастатура (стрелки, Home, End, букви, Enter, Esc) ---- */
  let uid = 0;
  function pick(name, map, cur, all, label) {
    const id = 'p' + (++uid), items = [...(all == null ? [] : [['', all]]), ...(Array.isArray(map) ? map.map(v => [v, v]) : Object.entries(map))];
    const now = items.find(x => x[0] === String(cur ?? '')) || items[0];
    return `<div class="pick" data-pick="${name}"><button type="button" role="combobox" id="${id}" aria-haspopup="listbox" aria-expanded="false" aria-controls="${id}l" aria-labelledby="${id}n ${id}v"><span id="${id}v">${esc(now[1])}</span>${icon('down', 17)}</button><span class="sr" id="${id}n">${esc(label)}</span><ul role="listbox" id="${id}l" aria-label="${esc(label)}" hidden>${items.map(([v, l], i) => `<li role="option" id="${id}o${i}" data-v="${esc(v)}" aria-selected="${v === now[0]}">${esc(l)}${icon('check', 17)}</li>`).join('')}</ul><input type="hidden" name="${name}" value="${esc(now[0])}"></div>`;
  }
  const field = (label, inner, o = {}) => `<div class="f ${o.cls || ''}"${o.name ? ` data-f="${o.name}"` : ''}><span class="lab">${label}</span>${inner}</div>`;
  const input = (name, label, o = {}) => `<div class="f ${o.cls || ''}" data-f="${name}"><label for="i-${name}">${label}${o.opt ? ' <span class="opt">(изборно)</span>' : ''}</label>${o.hint ? `<span class="hint" id="h-${name}">${o.hint}</span>` : ''}${o.area ? `<textarea class="in" id="i-${name}" name="${name}" rows="${o.rows || 4}" autocomplete="off"${o.hint ? ` aria-describedby="h-${name}"` : ''}>${esc(o.value || '')}</textarea>` : `<input class="in" id="i-${name}" name="${name}" type="${o.type || 'text'}" autocomplete="${o.ac || 'off'}"${/email|index/.test(name) ? ' spellcheck="false"' : ''}${o.mode ? ` inputmode="${o.mode}"` : ''}${o.hint ? ` aria-describedby="h-${name}"` : ''} value="${esc(o.value || '')}"${o.ph ? ` placeholder="${esc(o.ph)}"` : ''}>`}</div>`;
  function close(p) { p.querySelector('ul').hidden = true; const b = p.querySelector('button'); b.setAttribute('aria-expanded', false); b.removeAttribute('aria-activedescendant'); }
  function mark(p, i) { const l = [...p.querySelectorAll('li')]; i = Math.max(0, Math.min(l.length - 1, i)); l.forEach((x, k) => x.classList.toggle('on', k === i)); l[i].scrollIntoView({ block: 'nearest' }); p.querySelector('button').setAttribute('aria-activedescendant', l[i].id); }
  function open(p) {
    document.querySelectorAll('.pick [aria-expanded=true]').forEach(b => close(b.parentElement));
    const u = p.querySelector('ul'); u.hidden = false; p.querySelector('button').setAttribute('aria-expanded', true);
    p.classList.remove('right'); p.classList.toggle('right', u.getBoundingClientRect().right > innerWidth - 12);
    mark(p, [...u.children].findIndex(x => x.getAttribute('aria-selected') === 'true'));
  }
  function choose(p, li) {
    p.querySelectorAll('li').forEach(x => x.setAttribute('aria-selected', x === li)); p.querySelector('button span').textContent = li.textContent; const h = p.querySelector('input'); h.value = li.dataset.v; close(p);
    h.dispatchEvent(new Event('change', { bubbles: true }));
  }
  let typed = '', tt;
  document.addEventListener('keydown', e => {
    const b = e.target.closest?.('.pick>button'); if (!b) return; const p = b.parentElement, l = [...p.querySelectorAll('li')], isOpen = b.getAttribute('aria-expanded') === 'true', at = l.findIndex(x => x.classList.contains('on'));
    const go = { ArrowDown: at + 1, ArrowUp: at - 1, Home: 0, End: l.length - 1, PageDown: at + 6, PageUp: at - 6 }[e.key];
    if (go != null) { e.preventDefault(); isOpen ? mark(p, go) : open(p); }
    else if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); isOpen ? choose(p, l[at]) : open(p); }
    else if (e.key === 'Escape' && isOpen) { e.preventDefault(); e.stopPropagation(); close(p); }
    else if (e.key === 'Tab' && isOpen) close(p);
    else if (e.key.length === 1 && !e.metaKey && !e.ctrlKey) { if (!isOpen) open(p); typed += e.key.toLowerCase(); clearTimeout(tt); tt = setTimeout(() => typed = '', 600); const i = l.findIndex(x => x.textContent.toLowerCase().startsWith(typed)); if (i >= 0) mark(p, i); }
  }, true);
  document.addEventListener('click', e => {
    const b = e.target.closest('.pick>button'), li = e.target.closest('.pick li');
    if (li) { const p = li.closest('.pick'); choose(p, li); p.querySelector('button').focus(); return; }
    document.querySelectorAll('.pick [aria-expanded=true]').forEach(x => x !== b && close(x.parentElement));
    if (b) b.getAttribute('aria-expanded') === 'true' ? close(b.parentElement) : open(b.parentElement);
    const m = e.target.closest('[data-menu]');
    document.querySelectorAll('[data-menu][aria-expanded=true]').forEach(x => { if (x !== m) { x.setAttribute('aria-expanded', false); x.nextElementSibling.hidden = true; } });
    if (m) { const on = m.getAttribute('aria-expanded') !== 'true'; m.setAttribute('aria-expanded', on); m.nextElementSibling.hidden = !on; }
  });
  document.addEventListener('keydown', e => { if (e.key !== 'Escape') return; const m = document.querySelector('[data-menu][aria-expanded=true]'); if (m) { m.setAttribute('aria-expanded', false); m.nextElementSibling.hidden = true; m.focus(); } });

  /* ---- дијалог и проверка на форма ---- */
  function dialog(html, cls = '', onOk) {
    const from = document.activeElement, d = document.createElement('dialog'); d.className = cls; d.setAttribute('aria-labelledby', 'dt'); d.innerHTML = html; document.body.append(d); d.showModal();
    d.addEventListener('click', e => { if (e.target === d || e.target.closest('[data-close]')) d.close(); if (e.target.closest('[data-ok]')) { if (onOk && onOk(d) === false) return; d.close(); } });
    d.addEventListener('close', () => { d.remove(); from?.isConnected && from.focus(); }); return d;
  }
  const confirm = (o, done) => dialog(`<h2 id="dt">${esc(o.title)}</h2><p>${esc(o.text)}</p>${o.reason ? input('reason', o.reason, { area: true, rows: 3 }) : ''}<div class="end"><button type="button" class="btn plain" data-close>${o.no || 'Затвори'}</button><button type="button" class="btn main ${o.danger ? 'danger' : ''}" data-ok>${esc(o.yes)}</button></div>`, '', d => { if (o.reason && !check(d, { reason: v => v.trim() ? '' : 'Напиши причина. Другата страна ќе ја види.' })) return false; done(d.querySelector('textarea')?.value); });
  function setErr(f, text) { f.classList.toggle('err', !!text); f.querySelector('.msg-err')?.remove(); const c = f.querySelector('.in,.pick>button'); if (c) { c.dataset.hint ??= c.getAttribute('aria-describedby') || ''; text ? c.setAttribute('aria-invalid', 'true') : c.removeAttribute('aria-invalid'); const by = [c.dataset.hint, text && 'e-' + f.dataset.f].filter(Boolean).join(' '); by ? c.setAttribute('aria-describedby', by) : c.removeAttribute('aria-describedby'); } if (text) { f.insertAdjacentHTML('beforeend', `<span class="msg-err" id="e-${f.dataset.f}">${icon('x', 17)}${esc(text)}</span>`); } }
  function check(root, rules) {
    let first, ok = true; for (const [n, rule] of Object.entries(rules)) { const f = root.querySelector(`[data-f="${n}"]`); if (!f) continue; const t = rule(f.querySelector('input,textarea').value); setErr(f, t); if (t) ok = false; if (t && !first) first = f.querySelector('.in,.pick>button,input[type=radio]'); }
    first?.focus(); return ok;
  }
  document.addEventListener('input', e => { const f = e.target.closest?.('.f.err'); if (f) setErr(f, ''); });
  document.addEventListener('change', e => { const f = e.target.closest?.('.f.err'); if (f) setErr(f, ''); });
  const msg = (tone, title, text, ic) => `<div class="msg ${tone}"${tone === 'bad' ? ' role="alert"' : ''}>${icon(ic || { good: 'check', bad: 'x', warn: 'edit' }[tone] || 'doc', 20)}<div><b>${title}</b>${text || ''}</div></div>`;
  const empty = (title, text, actions, ic = 'search') => `<div class="empty">${icon(ic, 30)}<h2>${title}</h2><p>${text}</p><div class="row">${actions}</div></div>`;

  /* ---- рамка на страницата ---- */
  const page = document.body.dataset.page, role = document.body.dataset.role || (get('as') === 'student' ? 'student' : 'guest');
  const u = href => role === 'student' && !document.body.dataset.role ? href + (href.includes('?') ? '&' : '?') + 'as=student' : href;
  const pub = href => role === 'student' ? href + (href.includes('?') ? '&' : '?') + 'as=student' : href;
  const brand = `<a class="brand" href="index.html" translate="no">${P.cap('#102a4c', '#c59a48', 34)}ThesisHub</a>`, brandLight = `<a class="brand" href="index.html" translate="no">${P.cap('#ffffff', '#e3c68c', 32)}ThesisHub</a>`;
  const NAV = [['index.html', 'Почетна', 'home'], ['catalog.html', 'Дипломски теми', 'catalog topic'], ['mentors.html', 'Ментори', 'mentors mentor'], ['match.html', 'Thesis Match', 'match'], ['builder.html', 'Thesis Builder', 'builder'], ['about.html', 'За платформата', 'about']];
  const top = () => `<a class="skip" href="#main">Премини на содржината</a><header class="top"><div class="wrap">${brand}<button type="button" class="btn plain burger" aria-expanded="false" aria-controls="nav">${icon('menu')}Мени</button><nav class="nav" id="nav" aria-label="Главна навигација">${NAV.map(([h, l, k]) => `<a href="${pub(h)}"${k.split(' ').includes(page) ? ' aria-current="page"' : ''}>${l}</a>`).join('')}<div class="acct">${role === 'student'
    ? `<button type="button" class="who" data-menu aria-expanded="false" aria-haspopup="true"><span class="mono sm" aria-hidden="true">${initials(D.STUDENT.name)}</span>${D.STUDENT.name}${icon('down', 16)}</button><div class="menu" hidden><a href="dashboard.html">${icon('home')}Контролна табла</a><a href="request.html">${icon('doc')}Мој предлог</a><a href="dashboard.html?state=draft">${icon('edit')}Нацрти</a><hr><a href="index.html">${icon('out')}Одјави се</a></div>`
    : `<a class="btn text" href="login.html">Најава</a><a class="btn main" href="register.html">Регистрација</a>`}</div></nav></div></header>`;
  const foot = `<footer><div class="wrap"><div>${brandLight}<p>Независен студентски проект, инспириран од академската средина на ФИНКИ. Не е официјален информациски систем на факултетот.</p><p>Ангела Сибиновска, 233033</p></div><ul><li><a href="catalog.html">Дипломски теми</a></li><li><a href="mentors.html">Ментори</a></li><li><a href="about.html">За платформата</a></li></ul><ul><li><a href="https://finki.ukim.mk/procedura-za-diplomska-rabota/" target="_blank" rel="noopener">Постапка за дипломска работа на ФИНКИ</a></li><li><a href="mentor-dashboard.html">Менторски простор</a></li><li><a href="admin.html">Администрација</a></li></ul></div></footer>`;
  const RAIL = { mentor: ['Менторски простор', 'Илина Ветрова', [['mentor-dashboard.html', 'Преглед', 'home'], ['mentor-requests.html', 'Студентски предлози', 'doc'], ['mentor-topics.html', 'Мои теми', 'list'], ['mentor-agreements.html', 'Согласности', 'flag']]],
    admin: ['Администрација', 'Ана Димова', [['admin.html', 'Преглед', 'home'], ['admin-users.html', 'Корисници', 'people'], ['admin-catalog.html', 'Академски каталог', 'grid']]] };
  const OWN = { 'mentor-review': 'mentor-requests', 'mentor-topic-form': 'mentor-topics' };
  function shell(body) {
    const el = document.getElementById('app');
    if (role === 'mentor' || role === 'admin') {
      const [r, name, links] = RAIL[role], cur = (OWN[page] || page) + '.html';
      el.innerHTML = `<a class="skip" href="#main">Премини на содржината</a><div class="wsbar">${brandLight}<button type="button" class="btn plain railbtn" aria-expanded="false" aria-controls="rail">${icon('menu')}Мени</button></div><div class="ws"><aside class="rail" id="rail" aria-label="${r}">${brandLight}<p class="role">${r}</p><nav aria-label="${r}">${links.map(([h, l, i]) => `<a href="${h}"${h === cur ? ' aria-current="page"' : ''}>${icon(i)}${l}${h === 'mentor-requests.html' ? `<b><span class="sr">чекаат одлука: </span>${D.QUEUE.filter(x => x.g === 'mine').length}</b>` : ''}</a>`).join('')}</nav><div class="foot"><div class="me"><span class="mono sm" aria-hidden="true">${initials(name)}</span>${name}</div><a href="index.html">${icon('compass')}Јавен каталог</a><a href="login.html">${icon('out')}Одјави се</a></div></aside><main id="main" tabindex="-1">${body}</main></div>`;
      const rail = el.querySelector('.rail'), btn = el.querySelector('.railbtn'); let veil;
      const set = on => { rail.classList.toggle('open', on); btn.setAttribute('aria-expanded', on); veil?.remove(); if (on) { veil = document.createElement('button'); veil.className = 'veil'; veil.setAttribute('aria-label', 'Затвори мени'); veil.onclick = () => set(false); document.body.append(veil); rail.querySelector('nav a').focus(); } else btn.focus(); };
      btn.onclick = () => set(!rail.classList.contains('open')); addEventListener('keydown', e => e.key === 'Escape' && rail.classList.contains('open') && set(false));
    } else {
      el.innerHTML = top() + `<main id="main" tabindex="-1" class="${/dashboard|request|builder/.test(page) ? '' : 'public'}">${body}</main>` + foot;
      const b = el.querySelector('.burger'); b.onclick = () => { const on = el.querySelector('.top').classList.toggle('open'); b.setAttribute('aria-expanded', on); };
      addEventListener('keydown', e => { if (e.key === 'Escape' && el.querySelector('.top.open')) { b.click(); b.focus(); } });
    }
    return el.querySelector('main');
  }
  // Јазичиња со стрелки.
  document.addEventListener('keydown', e => { const t = e.target.closest?.('[role=tab]'); if (!t || !/Arrow(Left|Right)/.test(e.key)) return; const l = [...t.parentElement.children], n = l[(l.indexOf(t) + (e.key === 'ArrowRight' ? 1 : -1) + l.length) % l.length]; n.click(); (n.isConnected ? n : document.getElementById(n.id))?.focus(); });

  /* ---- менторски предлози: синтетички студенти од тест-базата ---- */
  D.QUEUE = [
    { id: 1, st: 'Мила Лазарова', ix: '290007', title: 'Портал за академско планирање', a: 1, kind: 'Апликација за тема', when: '12.03.2026', v: 2, label: 'Повторно поднесено', tone: 'info', g: 'mine', act: 'Отвори' },
    { id: 2, st: 'Сара Томова', ix: '290009', title: 'Портал за академско планирање', a: 1, kind: 'Апликација за тема', when: '05.03.2026', v: 1, label: 'Поднесено', tone: 'info', g: 'mine', act: 'Отвори' },
    { id: 3, st: 'Вера Никова', ix: '290012', title: 'Размена на учебници', a: 1, kind: 'Сопствен предлог', when: '22.03.2026', v: 1, label: 'Поднесено', tone: 'info', g: 'mine', act: 'Отвори' },
    { id: 4, st: 'Виктор Колев', ix: '290010', title: 'Архива на студентски проекти', a: 2, kind: 'Апликација за тема', when: '10.03.2026', v: 1, label: 'Побарани се измени', tone: 'warn', g: 'theirs', act: 'Погледни' },
    { id: 5, st: 'Иван Данов', ix: '290008', title: 'Платформа за студентски клубови', a: 1, kind: 'Апликација за тема', when: '03.03.2026', v: 1, label: 'Чека твоја потврда', tone: 'good', g: 'agree', act: 'Отвори' },
    { id: 6, st: 'Мила Лазарова', ix: '290007', title: 'Каталог на универзитетска библиотека', a: 2, kind: 'Апликација за тема', when: '01.03.2026', v: 1, label: 'Одбиено', tone: 'bad', g: 'done', act: 'Погледни' }
  ];
  window.C = { esc, icon, get, put, toast, plural, initials, area, PEOPLE, SUBJECTS, S, REQ, status, avail, match, grade, book, retitle, pick, field, input, dialog, confirm, check, setErr, msg, empty, shell, page, role, u, pub, D };

  /* ---- лента кога страницата е отворена самостојно ---- */
  const STATES = { request: [REQ, 'revision'], dashboard: [{ new: 'Нов студент', draft: 'Зачуван нацрт', submitted: 'Поднесен предлог', revision: 'Побарани измени', accepted: 'Прифатен предлог', completed: 'Завршена согласност' }, 'revision'], builder: null };
  window.addEventListener('DOMContentLoaded', () => {
    if (window.self !== window.top || get('clean')) return; const st = STATES[page], n = document.createElement('div'); n.className = 'proto-bar';
    n.innerHTML = `<a href="../index.html?concept=d&page=${page}">Прототип: споредба</a>` + (st ? `<label>Состојба <select name="proto-state">${Object.entries(st[0]).map(([v, l]) => `<option value="${v}"${(get('state') || st[1]) === v ? ' selected' : ''}>${l}</option>`).join('')}</select></label>` : '');
    n.querySelector('select')?.addEventListener('change', e => { put({ state: e.target.value }); location.reload(); }); document.body.append(n);
  });
})();
