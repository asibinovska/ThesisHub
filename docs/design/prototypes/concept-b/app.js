/* ПРОТОТИП, концепт B: премиум минимален. Работен простор: странична лента, збиени редови, панел со детали, брза команда. */
(() => {
  const { esc, icon, cap, get, put, find, saved, options, plural, act, button, saveButton, bar } = P;
  const D = DATA, page = document.body.dataset.page, app = document.getElementById('app');
  const guest = page === 'home' || page === 'catalog' && get('guest') === '1', fresh = get('student') === 'new';
  // Состојбата се чита од обликот и од текстот, не само од бојата.
  const glyph = (tone, stage = 1) => {
    const c = { info: '#2b62a0', warn: '#a86400', good: '#2c7a4b', done: '#2c7a4b', bad: '#b03a3a', mute: '#6d717a' }[tone];
    const inner = { 1: '<path d="M8 8V4a4 4 0 0 1 4 4Z"/>', 2: '<path d="M8 4a4 4 0 0 1 0 8Z"/>', 3: '<path d="M8 8V4a4 4 0 1 1-4 4Z"/>', 4: '<circle cx="8" cy="8" r="4"/>' }[stage];
    return `<svg class="gl" width="16" height="16" viewBox="0 0 16 16" aria-hidden="true"><circle cx="8" cy="8" r="6.5" fill="none" stroke="${c}" stroke-width="1.5"/>${tone === 'bad' || tone === 'mute' ? `<path d="m5.7 5.7 4.6 4.6m0-4.6-4.6 4.6" stroke="${c}" stroke-width="1.5"/>` : `<g fill="${c}">${inner}</g>`}</svg>`;
  };
  const items = guest ? [['index.html', 'home', 'home', 'Почетна'], ['catalog.html?guest=1', 'catalog', 'list', 'Теми', D.TOPICS.length], ['index.html#profili', '', 'people', 'Ментори', 23], ['index.html#pocni', '', 'compass', 'Thesis Match']]
    : [['dashboard.html', 'dashboard', 'home', 'Преглед'], ['request.html?state=revision', 'request', 'doc', 'Предлози', fresh ? 0 : 1], ['catalog.html', 'catalog', 'list', 'Теми', D.TOPICS.length], ['index.html#profili', '', 'people', 'Ментори', 23], ['index.html#pocni', '', 'compass', 'Thesis Match']];
  const side = `<aside class="side" id="side"><a class="brand" href="index.html" translate="no">${cap(undefined, undefined, 26)}ThesisHub</a>
    <button type="button" class="quick" data-cmd>${icon('search', 16)}Пребарај<kbd>⌘ K</kbd></button>
    <nav aria-label="Главна навигација">${items.map(([h, k, i, l, n]) => `<a href="${h}"${k === page ? ' aria-current="page"' : ''}>${icon(i, 18)}${l}${n ? `<b>${n}</b>` : ''}</a>`).join('')}</nav>
    ${guest || fresh ? '' : `<h2>Зачувани</h2><nav aria-label="Зачувани теми">${[...saved].map(D.byId).filter(Boolean).map(t => `<a href="catalog.html?t=${t.id}">${icon('save', 16)}<span>${esc(t.t)}</span></a>`).join('')}</nav>`}
    <div class="low">${guest ? '<a class="btn main" href="dashboard.html?student=new">Регистрација</a><a class="btn plain" href="dashboard.html">Најава</a>' : `<p class="me"><strong>${D.STUDENT.name}</strong>${D.STUDENT.index}</p>`}
    <p class="note">Независен студентски проект. Не е официјален систем на ФИНКИ.</p></div></aside>`;
  const tabs = `<nav class="bottom" aria-label="Брза навигација">${items.slice(0, 3).map(([h, k, i, l]) => `<a href="${h}"${k === page ? ' aria-current="page"' : ''}>${icon(i, 21)}${l}</a>`).join('')}<button type="button" data-cmd>${icon('search', 21)}Пребарај</button><button type="button" data-menu aria-expanded="false" aria-controls="side">${icon('menu', 21)}Мени</button></nav>`;
  const top = (crumb, right = '') => `<div class="topbar"><p>${crumb}</p><div>${right}</div></div>`;
  const legal = `<footer>ThesisHub е независен студентски проект и не претставува официјален информациски систем на ФИНКИ. <a href="https://finki.ukim.mk/procedura-za-diplomska-rabota/" target="_blank" rel="noopener">Официјална постапка</a> <span>Ангела Сибиновска, 233033</span></footer>`;

  // ---------- Почетна ----------
  const line = t => `<li><a href="catalog.html?guest=1&t=${t.id}"><strong>${esc(t.t)}</strong><span>${t.area}</span><span>${t.idea ? 'Идеја' : t.open ? 'Отворена' : 'Зафатена'}</span></a></li>`;
  function home() {
    const steps = [['Избери тема', 'Ти', 'Каталог или Thesis Match', 'catalog.html?guest=1'], ['Подготви предлог', 'Ти', 'Thesis Builder', 'dashboard.html?student=new'], ['Договори се за предлогот', 'Ти и менторот', 'Предлози', 'request.html?state=review'], ['Пријави ја темата', 'Ти, на факултетот', 'Надвор од ThesisHub', 'https://finki.ukim.mk/procedura-za-diplomska-rabota/']];
    const ment = [16, 18, 19, 25, 33].map(i => D.MENTORS[i]);
    return `<a class="brand mob" href="index.html" translate="no">${cap(undefined, undefined, 26)}ThesisHub</a><div class="doc"><h1>Работен простор за твојата дипломска, од прва идеја до договор со ментор</h1>
      <p class="lead">Најди тема, спореди академски интереси и подготви предлог пред официјалната пријава на факултетот.</p>
      <section id="pocni"><form class="start" id="start"><label for="idea">Што сакаш да истражуваш?</label><div><input id="idea" name="idea" autocomplete="off" placeholder="На пр. SQL, мрежи, пристапност…"><button class="btn main">Почни нацрт</button></div></form>
      <div id="hits" aria-live="polite"></div></section>
      <section><h2>Како тече процесот</h2><table class="proc"><thead><tr><th>Чекор</th><th>Кој работи</th><th>Каде</th></tr></thead><tbody>${steps.map((s, i) => `<tr${i === 3 ? ' class="ext"' : ''}><td><b>${i + 1}</b>${s[0]}</td><td>${s[1]}</td><td><a href="${s[3]}"${i === 3 ? ' target="_blank" rel="noopener"' : ''}>${s[2]}</a></td></tr>`).join('')}</tbody></table></section>
      <section id="profili"><h2>Академски профили</h2><p class="hint">Јавни податоци. Достапноста за менторство не е потврдена и се договара директно.</p><ul class="prof">${ment.map(m => `<li><strong>${m.name}</strong><span>${m.degree}</span><span>${m.areas.slice(0, 3).map(a => D.AREAS[a]).join(', ')}</span></li>`).join('')}</ul></section>${legal}</div>`;
  }
  function homeEvents() {
    const i = document.getElementById('idea'), h = document.getElementById('hits');
    const show = () => { const q = i.value.trim(), r = find({ q }); const list = q ? r : D.TOPICS.filter(t => [1, 6, 29, 41, 48].includes(t.id));
      h.innerHTML = `<p class="hint">${q ? r.length ? `${plural(r.length, 'слична тема', 'слични теми')} во каталогот` : 'Нема слична тема. Ова може да биде твоја сопствена идеја.' : 'Од каталогот'}</p><ul class="lines">${list.slice(0, 5).map(line).join('')}</ul>` + (r.length > 5 || !q ? `<a href="catalog.html?guest=1${q ? '&q=' + encodeURIComponent(q) : ''}">Прикажи ги сите ${r.length || D.TOPICS.length}</a>` : ''); };
    i.addEventListener('input', show); show();
    document.getElementById('start').addEventListener('submit', e => { e.preventDefault(); location.href = 'dashboard.html?student=new' + (i.value.trim() ? '&title=' + encodeURIComponent(i.value.trim()) : ''); });
  }

  // ---------- Каталог ----------
  const f = { q: get('q'), area: get('area'), level: get('level'), kind: get('kind'), type: get('type') }; let sel = Number(get('t')) || 0, group = get('group') === '1';
  function catalog() {
    const pick = (n, l, map) => `<label class="pick"><span>${l}</span><select name="${n}">${options(map, f[n], 'Сите')}</select></label>`;
    return `${top('Теми', `<button type="button" class="btn plain sm" id="group" aria-pressed="${group}">${icon('grid', 16)}По област</button>`)}
      <h1 class="sr">Дипломски теми</h1><form class="tools" id="filters" role="search"><label class="find">${icon('search', 16)}<span class="sr">Пребарај теми</span><input type="search" name="q" autocomplete="off" placeholder="Филтрирај по збор…" value="${esc(f.q)}"></label>
      ${pick('type', 'Вид', { open: 'Отворени теми', idea: 'Илустративни идеи' })}${pick('area', 'Област', D.AREAS)}${pick('level', 'Ниво', D.LEVELS)}${pick('kind', 'Тип', D.KINDS)}<button type="button" class="btn quiet" id="clear" hidden>Исчисти филтри</button></form>
      <div class="split"><div class="listing"><p class="hint" id="total" aria-live="polite"></p><div class="cols-h" aria-hidden="true"><span>Тема</span><span>Област</span><span>Ниво</span><span>Траење</span></div><div id="rows"></div></div><section class="pane" id="pane" aria-label="Детали за темата" tabindex="-1"></section></div>`;
  }
  const row = t => `<li><button type="button" class="tr" data-t="${t.id}" aria-pressed="${t.id === sel}"><span class="t"><i class="ring${t.idea ? '' : t.open ? ' full' : ' busy'}"></i><strong>${esc(t.t)}</strong></span><span>${t.area}</span><span>${t.level}</span><span>${t.months}</span></button></li>`;
  function draw() {
    const all = find(f); if (!all.some(t => t.id === sel) && matchMedia('(min-width:1100px)').matches) sel = all[0]?.id || 0;
    document.getElementById('total').innerHTML = `${plural(all.length, 'тема', 'теми')} <span class="key"><i class="ring full"></i>отворена, со ментор <i class="ring"></i>илустративна идеја <i class="ring busy"></i>не прима барања</span>`;
    const by = {}; if (group) all.forEach(t => (by[t.area] ??= []).push(t)); else by[''] = all;
    document.getElementById('rows').innerHTML = all.length ? Object.entries(by).map(([k, l]) => `${k ? `<h2 class="g">${k}<span>${l.length}</span></h2>` : ''}<ul class="table">${l.map(row).join('')}</ul>`).join('') : '<div class="empty"><h2>Нема теми за овој избор</h2><p>Смени филтер или започни нацрт со сопствена идеја.</p><a class="btn main" href="dashboard.html?student=new">Почни нацрт</a></div>';
    document.getElementById('clear').hidden = !Object.values(f).some(Boolean);
    document.querySelectorAll('.pick').forEach(p => p.classList.toggle('on', !!p.querySelector('select').value));
    pane(); put({ ...f, t: sel || '', group: group ? 1 : '' });
  }
  function pane() {
    const p = document.getElementById('pane'), t = D.byId(sel); p.classList.toggle('open', !!t);
    if (!t) { p.innerHTML = '<p class="hint">Избери тема за да ги видиш деталите.</p>'; return; }
    p.innerHTML = `<div class="p-top"><button type="button" class="btn plain sm back" data-close>${icon('chevron', 16)}Назад кон листата</button>${saveButton(t, true)}</div><h2>${esc(t.t)}</h2><p>${esc(t.sum)}</p>
      <dl class="props"><div><dt>Вид</dt><dd>${P.kind(t)}</dd></div><div><dt>Област</dt><dd>${t.area}</dd></div><div><dt>Тип</dt><dd>${t.kind}</dd></div><div><dt>Ниво</dt><dd>${t.level}</dd></div><div><dt>Траење</dt><dd>${t.months}</dd></div><div><dt>Технологии</dt><dd>${esc(t.tags.join(', '))}</dd></div><div><dt>${t.idea ? 'Сродни интереси' : 'Ментор'}</dt><dd>${t.idea ? t.related.map(m => m.name).join(', ') : t.mentor.name + ' (тест-сметка)'}</dd></div></dl>
      <h3>Цел</h3><p>${esc(t.goal)}</p><h3>Предзнаења</h3><p>${esc(t.req)}</p><h3>Очекуван резултат</h3><p>${esc(t.out)}</p>
      <div class="p-act"><a class="btn main" href="${t.open ? 'request.html?state=submitted' : 'dashboard.html?student=new&title=' + encodeURIComponent(t.t)}">${t.open ? 'Аплицирај за темата' : 'Почни нацрт од идејата'}</a>${t.idea ? '<p class="hint">Идејата нема ментор. Во нацртот сам избираш кому да се обратиш.</p>' : ''}</div>`;
  }
  function catalogEvents() {
    const form = document.getElementById('filters');
    form.addEventListener('input', () => { const d = new FormData(form); for (const k in f) f[k] = d.get(k) || ''; draw(); }); form.addEventListener('submit', e => e.preventDefault());
    const choose = (id, focus) => { sel = id; document.querySelectorAll('.tr').forEach(b => { const on = Number(b.dataset.t) === id; b.setAttribute('aria-pressed', on); if (on && focus) b.focus(); }); pane(); put({ t: sel || '' }); };
    app.addEventListener('click', e => {
      const r = e.target.closest('.tr'); if (r) { choose(Number(r.dataset.t)); if (!matchMedia('(min-width:1100px)').matches) document.getElementById('pane').focus(); }
      if (e.target.closest('[data-close]')) { const last = sel; choose(0); document.querySelector(`[data-t="${last}"]`)?.focus(); }
      if (e.target.closest('#clear')) { form.reset(); for (const k in f) { f[k] = ''; form[k].value = ''; } draw(); form.q.focus(); }
      const g = e.target.closest('#group'); if (g) { group = !group; g.setAttribute('aria-pressed', group); draw(); }
    });
    app.addEventListener('keydown', e => { if (!e.target.matches('.tr') || !/Arrow(Up|Down)/.test(e.key)) return; e.preventDefault(); const a = [...document.querySelectorAll('.tr')], n = a[a.indexOf(e.target) + (e.key === 'ArrowDown' ? 1 : -1)]; if (n) choose(Number(n.dataset.t), true); });
    draw();
  }

  // ---------- Предлог ----------
  let state = D.STATES[get('state', 'revision')] ? get('state', 'revision') : 'revision', tab = 'all';
  const who = e => e.who === 'student' ? D.STUDENT.name : e.who === 'mentor' ? D.MENTOR.name : 'Двете страни';
  const STAGES = ['Поднесување', 'Разгледување', 'Согласност', 'Официјална пријава'];
  function request() {
    const s = D.STATES[state], t = D.PROPOSAL.topic;
    const ev = s.events.filter(e => tab === 'all' || (tab === 'mentor' ? e.who === 'mentor' : e.who === 'student')).slice().reverse();
    return `${top(`<a href="dashboard.html">Преглед</a> / <span>${esc(t.t)}</span>`)}
    <div class="issue"><div class="i-main"><h1>${esc(t.t)}</h1><p class="lead">${esc(t.sum)}</p>
      <section class="next ${s.tone}"><h2>${s.head}</h2><p>${esc(s.next)}</p>${s.note ? `<blockquote><strong>${D.MENTOR.name}</strong>${esc(s.note)}</blockquote>` : ''}<div class="row">${s.actions.map(a => button(a)).join('')}</div></section>
      <div class="act-h"><h2>Активност</h2><div class="seg" role="group" aria-label="Филтрирај активност">${[['all', 'Сè'], ['mentor', 'Од менторот'], ['student', 'Од тебе']].map(([v, l]) => `<button type="button" data-seg="${v}" aria-pressed="${tab === v}">${l}</button>`).join('')}</div></div>
      <ol class="feed">${ev.map(e => `<li class="${e.tone}">${icon(e.icon, 16)}<div><p><strong>${e.title}</strong><span>${who(e)}</span><time>${e.when}</time></p>${e.text ? `<p class="body">${esc(e.text)}</p>` : ''}</div></li>`).join('')}</ol>${ev.length ? '' : '<p class="hint">Нема активност од оваа страна.</p>'}
      <details class="ver"><summary>${icon('chevron', 16)}Поднесена верзија ${s.version}</summary><dl class="props"><div><dt>Цел</dt><dd>${esc(t.goal)}</dd></div><div><dt>Резултат</dt><dd>${esc(t.out)}</dd></div><div><dt>Мотивација</dt><dd>${esc(D.PROPOSAL.motivation)}</dd></div><div><dt>Предзнаења</dt><dd>${esc(D.PROPOSAL.experience)}</dd></div></dl></details></div>
    <aside class="i-side" aria-label="Својства"><dl class="props"><div><dt>Статус</dt><dd>${glyph(s.tone, s.stage)}${s.label}</dd></div><div><dt>На потег</dt><dd>${s.closed ? 'Никој, затворено' : { student: 'Ти', mentor: D.MENTOR.name, both: 'Ти и менторот' }[s.turn]}</dd></div><div><dt>Ментор</dt><dd>${D.MENTOR.name}</dd></div><div><dt>Поднесено</dt><dd>${s.events[0].when.slice(0, 10)}</dd></div><div><dt>Верзија</dt><dd>${s.version}</dd></div><div><dt>Област</dt><dd>${t.area}</dd></div>
      ${state === 'accepted' || state === 'waiting' ? `<div><dt>Твоја потврда</dt><dd>${state === 'waiting' ? 'Дадена' : 'Чека'}</dd></div><div><dt>Од менторот</dt><dd>Чека</dd></div>` : ''}</dl>
      <h2>Фаза ${s.stage} од 4</h2><ol class="stages">${STAGES.map((l, i) => { const k = i + 1, c = s.closed && k === s.stage ? 'stop' : k < s.stage ? 'done' : k === s.stage ? 'now' : ''; return `<li class="${c}"${c === 'now' ? ' aria-current="step"' : ''}>${l}${c === 'stop' ? ', прекинато' : c === 'done' ? '<span class="sr">, завршено</span>' : ''}</li>`; }).join('')}</ol><p class="hint">Последната фаза е на факултетот, надвор од ThesisHub.</p></aside></div>`;
  }

  // ---------- Контролна табла ----------
  function dashboard() {
    const s = D.STATES.revision, t = D.PROPOSAL.topic, sv = [...saved].map(D.byId).filter(Boolean);
    const r = (g, href, title, meta, right) => `<li><a href="${href}">${g}<strong>${esc(title)}</strong><span>${meta}</span><em>${right}</em></a></li>`;
    const sec = (h, n, rows) => `<section><h2>${h}<span>${n}</span></h2><ul class="inbox">${rows}</ul></section>`;
    if (fresh) {
      const title = get('title');
      return `${top('Преглед')}<div class="doc"><h1>Започни го првиот нацрт</h1><p class="lead">Доволен е работен наслов. Менторот нема да види ништо додека не поднесеш.</p>
      <form class="start" id="draft"><label for="ttl">Работен наслов</label><div><input id="ttl" name="ttl" autocomplete="off" aria-describedby="ttl-e" placeholder="Без наслов…" value="${esc(title)}"><button class="btn main">Зачувај нацрт</button></div><p id="ttl-e" class="err" role="alert"></p></form>
      <section><h2>Пред да поднесеш</h2><ul class="checks">${[['Избери област и технологии', 'catalog.html', 'Отвори теми'], ['Опиши проблем, цел и резултат', '#ttl', 'Во нацртот'], ['Избери ментор со сродни интереси', 'index.html#profili', 'Отвори ментори']].map((c, i) => `<li><label><input type="checkbox"> ${c[0]}</label><a href="${c[1]}">${c[2]}</a></li>`).join('')}</ul></section>
      <section><h2>Предлози</h2><p class="hint">Тука ќе го следиш статусот кога ќе поднесеш предлог.</p></section></div>`;
    }
    return `${top('Преглед', `<a class="btn plain sm" href="dashboard.html?student=new">${icon('plus', 16)}Нов предлог</a>`)}<div class="doc wide"><h1>Една работа чека на тебе</h1>
      <section class="focus"><div>${glyph(s.tone, s.stage)}<span>${s.label}</span></div><h2><a href="request.html?state=revision">${esc(t.t)}</a></h2><p><strong>${D.MENTOR.name}:</strong> ${esc(s.note)}</p><div class="row"><a class="btn main" href="request.html?state=revision">Измени и поднеси</a><span class="hint">Фаза ${s.stage} од 4, ${STAGES[s.stage - 1].toLowerCase()}</span></div></section>
      ${sec('Нацрти', 1, r(icon('edit', 16), 'dashboard.html?student=new&title=' + encodeURIComponent(D.DRAFT.title), D.DRAFT.title, `Чекор ${D.DRAFT.step} од ${D.DRAFT.steps}`, D.DRAFT.saved))}
      ${sec('Зачувани теми', sv.length, sv.map(x => r(icon('save', 16), 'catalog.html?t=' + x.id, x.t, x.area, x.level)).join(''))}
      ${sec('Зачувани ментори', 1, r(icon('user', 16), 'index.html#profili', D.MENTORS[16].name, D.MENTORS[16].degree, 'Јавен профил'))}
      ${sec('Затворени предлози', 2, r(glyph('bad'), 'request.html?state=rejected', 'Каталог на универзитетска библиотека', D.MENTOR.name, 'Одбиено') + r(glyph('mute'), 'request.html?state=withdrawn', 'Движење на градските автобуси', D.MENTORS[3].name, 'Повлечено'))}</div>`;
  }

  // ---------- Брза команда ----------
  function command() {
    const d = document.createElement('dialog'); d.className = 'cmd'; d.setAttribute('aria-label', 'Брзо пребарување');
    const pages = [['Преглед', 'dashboard.html'], ['Мојот предлог', 'request.html?state=revision'], ['Сите теми', 'catalog.html'], ['Нов предлог', 'dashboard.html?student=new']];
    d.innerHTML = `<label class="find">${icon('search', 18)}<span class="sr">Тема, ментор или страница</span><input autocomplete="off" placeholder="Тема, ментор или страница…"></label><ul></ul><p class="hint">Стрелки за избор, Enter за отворање, Esc за затворање</p>`;
    const i = d.querySelector('input'), u = d.querySelector('ul');
    const show = () => { const q = i.value.trim(); const m = q ? Object.values(D.MENTORS).filter(x => x.name.toLowerCase().includes(q.toLowerCase())).slice(0, 3) : [];
      const l = [...pages.filter(p => p[0].toLowerCase().includes(q.toLowerCase())).map(p => [p[0], 'Страница', p[1]]), ...m.map(x => [x.name, 'Ментор', 'catalog.html?q=' + encodeURIComponent(x.name)]), ...(q ? find({ q }).slice(0, 6).map(t => [t.t, t.area, 'catalog.html?t=' + t.id]) : [])];
      u.innerHTML = l.map(x => `<li><a href="${x[2]}"><strong>${esc(x[0])}</strong><span>${x[1]}</span></a></li>`).join('') || '<li class="hint">Нема резултат. Пробај друг збор.</li>'; };
    i.addEventListener('input', show); show();
    d.addEventListener('keydown', e => { const a = [i, ...u.querySelectorAll('a')], n = a.indexOf(document.activeElement); if (e.key === 'ArrowDown' || e.key === 'ArrowUp') { e.preventDefault(); a[Math.max(0, Math.min(a.length - 1, n + (e.key === 'ArrowDown' ? 1 : -1)))].focus(); } if (e.key === 'Enter' && document.activeElement === i) { e.preventDefault(); u.querySelector('a')?.click(); } });
    d.addEventListener('click', e => { if (e.target === d) d.close(); }); d.addEventListener('close', () => d.remove());
    document.body.append(d); d.showModal(); i.focus();
  }

  const views = { home, catalog, request, dashboard };
  function render() { app.innerHTML = `<a class="skip" href="#main">Премини на содржината</a><div class="shell">${side}<div class="scrim" data-menu-close></div><main id="main" tabindex="-1" class="v-${page}">${views[page]()}</main></div>${tabs}`; }
  render();
  const menu = on => { document.getElementById('side').classList.toggle('open', on); app.querySelector('[data-menu]').setAttribute('aria-expanded', on); if (on) document.querySelector('.side nav a').focus(); };
  app.addEventListener('click', e => {
    if (e.target.closest('[data-cmd]')) { menu(false); command(); }
    if (e.target.closest('[data-menu]')) menu(!document.getElementById('side').classList.contains('open'));
    if (e.target.closest('[data-menu-close]') || e.target.closest('.side nav a')) menu(false);
    const a = e.target.closest('[data-act]'); if (a) act(a.dataset.act, n => { state = n; put({ state: n }); render(); document.getElementById('main').focus(); });
    const g = e.target.closest('[data-seg]'); if (g) { tab = g.dataset.seg; render(); document.querySelector(`[data-seg=${tab}]`).focus(); }
  });
  document.addEventListener('keydown', e => { if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); if (!document.querySelector('dialog[open]')) command(); } if (e.key === 'Escape') menu(false); });
  if (page === 'home') homeEvents(); if (page === 'catalog') catalogEvents();
  document.getElementById('draft')?.addEventListener('submit', e => { e.preventDefault(); const ok = !!e.target.ttl.value.trim(); document.getElementById('ttl-e').textContent = ok ? '' : 'Внеси работен наслов, на пример „Интерактивно вежбање SQL“.'; e.target.ttl.setAttribute('aria-invalid', !ok); ok ? P.toast('Нацртот е зачуван.') : e.target.ttl.focus(); });
  bar();
})();
