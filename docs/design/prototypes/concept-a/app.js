/* ПРОТОТИП, концепт A: модерна академија. Мотив: укоричената дипломска работа. */
(() => {
  const { esc, icon, cap, get, put, find, saved, options, plural, initials, act, button, saveButton, bar } = P;
  const D = DATA, page = document.body.dataset.page, app = document.getElementById('app');
  const logged = page === 'request' || page === 'dashboard';
  const cover = (title, size = '', name = '') => `<div class="cover ${size}" role="img" aria-label="Корица на дипломска работа: ${esc(title || 'без наслов')}">
    <span class="cv-top">Дипломска работа</span>
    ${title ? `<strong>${esc(title)}</strong>` : '<i></i><i></i><i class="short"></i>'}
    <span class="cv-name">${esc(name) || '&nbsp;'}</span></div>`;
  const nav = [['index.html', 'home', 'Почетна'], ['catalog.html', 'catalog', 'Теми'], ['index.html#mentori', '', 'Ментори'], ['index.html#pocetok', '', 'Thesis Match'], ['index.html#tek', '', 'Како функционира']];
  const header = `<a class="skip" href="#main">Премини на содржината</a>
  <div class="strip"><div class="wrap"><span>Независен студентски проект. Официјалната пријава се прави на факултетот.</span></div></div>
  <header class="top"><div class="wrap">
    <a class="brand" href="index.html" translate="no">${cap()}<span>ThesisHub</span></a>
    <button class="burger" aria-expanded="false" aria-controls="nav">${icon('menu')}<span>Мени</span></button>
    <nav id="nav" aria-label="Главна навигација">${nav.map(([h, k, l]) => `<a href="${h}"${k === page ? ' aria-current="page"' : ''}>${l}</a>`).join('')}
      <span class="acct">${logged ? `<a class="btn plain" href="dashboard.html"${page === 'dashboard' ? ' aria-current="page"' : ''}>${icon('user', 18)}${D.STUDENT.name}</a>` : '<a href="dashboard.html?student=new">Најава</a><a class="btn main" href="dashboard.html?student=new">Регистрација</a>'}</span></nav>
  </div></header>`;
  const footer = `<footer><div class="wrap"><div><a class="brand" href="index.html" translate="no">${cap('#fff', '#d3a457')}<span>ThesisHub</span></a><p>Независен студентски проект, инспириран од академската средина на ФИНКИ. Не е официјален информациски систем на факултетот.</p></div>
    <ul><li><a href="catalog.html">Дипломски теми</a></li><li><a href="index.html#mentori">Ментори</a></li><li><a href="index.html#tek">Како функционира</a></li></ul>
    <ul><li><a href="https://finki.ukim.mk/procedura-za-diplomska-rabota/" target="_blank" rel="noopener">Постапка за дипломска на ФИНКИ ${icon('out', 15)}</a></li><li>Ангела Сибиновска, 233033</li></ul></div></footer>`;

  // ---------- Почетна ----------
  function home() {
    const picks = [29, 34, 41, 48].map(D.byId).filter(Boolean).concat(D.TOPICS.filter(t => t.idea)).filter((t, i, a) => a.indexOf(t) === i).slice(0, 4);
    const count = {}; D.TOPICS.forEach(t => count[t.a] = (count[t.a] || 0) + 1);
    const areas = Object.entries(D.AREAS).filter(([k]) => count[k]).sort((a, b) => a[1].localeCompare(b[1], 'mk'));
    const starts = [['Знам која област ме интересира', 'Разгледај теми по област, ниво и технологија.', 'catalog.html', 'Каталог на теми'],
      ['Не знам од каде да почнам', 'Одговори на неколку прашања и види кои теми ти одговараат, со објаснување зошто.', 'catalog.html?area=1', 'Thesis Match'],
      ['Барам ментор', 'Прочитај ги академските интереси на 23 професори.', '#mentori', 'Академски профили'],
      ['Имам сопствена идеја', 'Опиши ја во три чекори и подготви предлог за прв разговор.', 'dashboard.html?student=new', 'Thesis Builder']];
    return `<section class="hero"><div class="wrap">
      <div class="hero-t"><h1>Најди тема и ментор за твојата дипломска работа</h1>
        <p class="lead">Разгледај идеи, запознај ги интересите на професорите и подготви предлог пред официјалната пријава.</p>
        <div class="row"><a class="btn main big" href="catalog.html">Разгледај теми</a><a class="btn plain big" href="#mentori">Најди ментор</a></div>
        <fieldset class="picks"><legend>Како би изгледала насловната?</legend>${picks.map((t, i) => `<label><input type="radio" name="pick" value="${t.id}"${i ? '' : ' checked'}><span>${esc(t.t)}</span></label>`).join('')}</fieldset></div>
      <div class="desk" id="desk" aria-live="polite">${cover(picks[0].t, 'xl', 'Твоето име')}</div>
    </div></section>
    <section class="wrap two" id="pocetok"><h2>Од каде почнуваш?</h2><ul class="starts">${starts.map(s => `<li><a href="${s[2]}"><strong>${s[0]}</strong><span>${s[1]}</span><em>${s[3]}${icon('chevron', 18)}</em></a></li>`).join('')}</ul></section>
    <section class="index"><div class="wrap two"><div><h2>Индекс на области</h2><p>Бројот покажува колку теми и идеи има во секоја област.</p></div>
      <ul>${areas.map(([k, l]) => `<li><a href="catalog.html?area=${k}"><span>${l}</span><i></i><b>${count[k]}</b></a></li>`).join('')}</ul></div></section>
    <section class="wrap" id="mentori"><div class="head"><h2>Запознај ги академските профили</h2><p>Профилите се јавни и информативни. Достапноста за менторство се договара директно со професорот.</p></div>
      <ul class="people">${[16, 17, 22, 37].map(i => D.MENTORS[i]).map(m => `<li><span class="mono" aria-hidden="true">${initials(m.name)}</span><div><h3>${m.name}</h3><p>${m.degree}</p><p class="ar">${m.areas.slice(0, 3).map(a => D.AREAS[a]).join(', ')}${m.areas.length > 3 ? ` и уште ${m.areas.length - 3}` : ''}</p></div></li>`).join('')}</ul></section>
    <section class="wrap" id="tek"><h2>Од идеја до официјална пријава</h2><ol class="route">
      ${[['Избери тема', 'Од каталогот или по сопствена идеја.'], ['Подготви предлог', 'Проблем, цел и очекуван резултат.'], ['Договори се со ментор', 'Менторот прифаќа, одбива или бара измени.'], ['Пријави ја на факултетот', 'Според официјалната постапка на ФИНКИ.']].map((s, i) => `<li class="${i === 3 ? 'off' : ''}"><b>${i + 1}</b><h3>${s[0]}</h3><p>${s[1]}</p></li>`).join('')}</ol>
      <p class="edge">Првите три чекори се во ThesisHub. Последниот е надвор од него.</p></section>`;
  }

  // ---------- Каталог ----------
  const f = { q: get('q'), area: get('area'), level: get('level'), kind: get('kind'), type: get('type') }; let shown = 12;
  function catalog() {
    return `<div class="wrap page"><h1>Дипломски теми</h1><p class="lead">Отворените теми имаат ментор што прима апликации. Илустративните идеи се појдовна точка за сопствен предлог.</p>
    <div class="cat"><form class="filters" id="filters" role="search">
      <label for="q">Пребарај</label><div class="field">${icon('search', 18)}<input id="q" type="search" name="q" autocomplete="off" placeholder="На пр. SQL…" value="${esc(f.q)}"></div>
      <button type="button" class="btn plain more" aria-expanded="false" aria-controls="more">${icon('filter', 18)}Филтри<span id="fcount"></span></button>
      <div id="more"><label for="area">Област</label><select id="area" name="area">${options(D.AREAS, f.area, 'Сите области')}</select>
      <fieldset><legend>Ниво</legend>${[['', 'Сите'], ...Object.entries(D.LEVELS)].map(([v, l]) => `<label class="radio"><input type="radio" name="level" value="${v}"${f.level === v ? ' checked' : ''}>${l}</label>`).join('')}</fieldset>
      <fieldset><legend>Тип на работа</legend>${[['', 'Сите'], ...Object.entries(D.KINDS)].map(([v, l]) => `<label class="radio"><input type="radio" name="kind" value="${v}"${f.kind === v ? ' checked' : ''}>${l}</label>`).join('')}</fieldset></div></form>
      <div><div class="tabs" role="group" aria-label="Вид на тема">${[['', 'Сите'], ['open', 'Отворени теми'], ['idea', 'Илустративни идеи']].map(([v, l]) => `<button type="button" data-type="${v}">${l} <span></span></button>`).join('')}</div>
      <div id="active" class="active"></div><p id="total" class="total" aria-live="polite"></p><div id="rows"></div></div></div></div>`;
  }
  const entry = t => `<li class="entry"><details><summary><span class="e-main"><span class="kind ${t.idea ? 'idea' : t.open ? 'open' : 'busy'}">${P.kind(t)}</span><strong>${esc(t.t)}</strong><span class="sum">${esc(t.sum)}</span></span>
      <span class="e-area">${t.area}</span><span class="e-meta">${t.level}<br>${t.months}</span>${icon('down')}</summary>
      <div class="e-more"><dl><div><dt>Цел</dt><dd>${esc(t.goal)}</dd></div><div><dt>Предзнаења</dt><dd>${esc(t.req)}</dd></div><div><dt>Резултат</dt><dd>${esc(t.out)}</dd></div><div><dt>Технологии</dt><dd>${esc(t.tags.join(', '))}</dd></div>
      <div><dt>${t.idea ? 'Професори со сродни интереси' : 'Ментор'}</dt><dd>${t.idea ? t.related.map(m => m.name).join(', ') : t.mentor.name + ' (тест-сметка)'}</dd></div></dl>
      <div class="row"><a class="btn main" href="${t.open ? 'request.html?state=submitted' : 'dashboard.html?student=new'}">${t.open ? 'Аплицирај за темата' : 'Искористи како идеја'}</a></div></div></details>${saveButton(t)}</li>`;
  function draw() {
    const all = find(f), base = { ...f, type: '' };
    document.getElementById('total').textContent = all.length ? `${plural(all.length, 'резултат', 'резултати')}, прикажани ${Math.min(shown, all.length)}` : '';
    document.getElementById('rows').innerHTML = all.length ? `<ul class="entries">${all.slice(0, shown).map(entry).join('')}</ul>${all.length > shown ? '<button type="button" class="btn plain wide" id="next">Прикажи уште 12</button>' : ''}`
      : '<div class="empty"><h2>Нема теми за овој избор</h2><p>Тргни еден филтер или подготви предлог по сопствена идеја.</p><button type="button" class="btn main" data-clear="all">Исчисти филтри</button></div>';
    document.querySelectorAll('[data-type]').forEach(b => { b.setAttribute('aria-pressed', b.dataset.type === f.type); b.querySelector('span').textContent = find({ ...base, type: b.dataset.type }).length; });
    const on = [['q', f.q && `„${f.q}“`], ['area', D.AREAS[f.area]], ['level', D.LEVELS[f.level]], ['kind', D.KINDS[f.kind]]].filter(x => x[1]);
    document.getElementById('active').innerHTML = on.map(([k, l]) => `<button type="button" data-clear="${k}" aria-label="Тргни филтер: ${esc(l)}">${esc(l)}${icon('x', 15)}</button>`).join('') + (on.length > 1 ? '<button type="button" class="all" data-clear="all">Исчисти сè</button>' : '');
    document.getElementById('fcount').textContent = on.filter(x => x[0] !== 'q').length ? ` (${on.filter(x => x[0] !== 'q').length})` : '';
    put(f);
  }
  function catalogEvents() {
    const form = document.getElementById('filters');
    const read = () => { const d = new FormData(form); for (const k of ['q', 'area', 'level', 'kind']) f[k] = d.get(k) || ''; shown = 12; draw(); };
    form.addEventListener('input', read); form.addEventListener('submit', e => e.preventDefault());
    const more = form.querySelector('.more'); more.addEventListener('click', () => more.setAttribute('aria-expanded', form.classList.toggle('open')));
    app.addEventListener('click', e => {
      const t = e.target.closest('[data-type]'), c = e.target.closest('[data-clear]');
      if (t) { f.type = t.dataset.type; shown = 12; draw(); }
      if (e.target.closest('#next')) { const at = shown; shown += 12; draw(); document.querySelectorAll('.entries summary')[at]?.focus(); }
      if (c) { const k = c.dataset.clear; if (k === 'all') for (const x in f) f[x] = ''; else f[k] = '';
        form.q.value = f.q; form.area.value = f.area; for (const n of ['level', 'kind']) form.querySelector(`[name=${n}][value="${f[n]}"]`).checked = true; draw(); form.q.focus(); }
    });
    draw();
  }

  // ---------- Предлог ----------
  let state = D.STATES[get('state', 'revision')] ? get('state', 'revision') : 'revision', tab = 'tek';
  const TURN = { student: 'Ти си на потег', mentor: 'На потег е менторот', both: 'На потег сте двајцата' };
  function steps(s) {
    const n = ['Поднесување', 'Разгледување', 'Согласност', 'Официјална пријава'];
    return `<ol class="steps">${n.map((l, i) => { const k = i + 1, c = s.closed && k === s.stage ? 'stop' : k < s.stage ? 'done' : k === s.stage ? 'now' : '';
      return `<li class="${c}"${c === 'now' ? ' aria-current="step"' : ''}><span>${c === 'done' ? icon('check', 16) : c === 'stop' ? icon('x', 16) : k}</span>${l}${c === 'done' ? '<em class="sr">, завршено</em>' : c === 'stop' ? '<em class="sr">, прекинато</em>' : ''}</li>`; }).join('')}</ol>`;
  }
  const who = e => e.who === 'student' ? D.STUDENT.name : e.who === 'mentor' ? D.MENTOR.name : 'Двете страни';
  function request() {
    const s = D.STATES[state], t = D.PROPOSAL.topic;
    return `<div class="wrap page"><a class="back" href="dashboard.html">${icon('chevron', 16)}Мои предлози</a>
    <div class="r-head"><div><span class="status ${s.tone}">${s.label}</span><h1>${esc(t.t)}</h1><p class="lead">${esc(t.sum)}</p></div></div>
    <dl class="facts"><div><dt>Ментор</dt><dd>${D.MENTOR.name}<small>Тест-сметка</small></dd></div><div><dt>Поднесено</dt><dd>${s.events[0].when.slice(0, 10)}</dd></div><div><dt>Тековна верзија</dt><dd>${s.version}</dd></div><div><dt>Област</dt><dd>${t.area}</dd></div></dl>
    <div class="req"><div>
      <section class="turn ${s.tone}" aria-labelledby="turn-t"><p>${s.closed ? 'Предлогот е затворен' : TURN[s.turn]}</p><h2 id="turn-t">${s.head}</h2><div>${esc(s.next)}</div>
        ${s.note ? `<blockquote><b>Забелешка од менторот</b>${esc(s.note)}</blockquote>` : ''}<div class="row">${s.actions.map(a => button(a)).join('')}</div>
        ${state === 'accepted' || state === 'waiting' ? `<ul class="conf"><li class="${state === 'waiting' ? 'ok' : ''}">${icon(state === 'waiting' ? 'check' : 'clock', 18)}${D.STUDENT.name}: ${state === 'waiting' ? 'потврдено' : 'чека потврда'}</li><li>${icon('clock', 18)}${D.MENTOR.name}: чека потврда</li></ul>` : ''}</section>
      <div class="tabs" role="tablist" aria-label="Содржина на предлогот"><button role="tab" id="t1" aria-controls="p1" aria-selected="${tab === 'tek'}" tabindex="${tab === 'tek' ? 0 : -1}" data-tab="tek">Тек</button><button role="tab" id="t2" aria-controls="p2" aria-selected="${tab === 'doc'}" tabindex="${tab === 'doc' ? 0 : -1}" data-tab="doc">Поднесена верзија</button></div>
      <section role="tabpanel" id="p1" aria-labelledby="t1"${tab === 'tek' ? '' : ' hidden'}><ol class="time">${[...s.events].reverse().map(e => `<li class="${e.tone}"><span>${icon(e.icon, 16)}</span><div><h3>${e.title}</h3><p class="w">${who(e)}, ${e.when}</p>${e.text ? `<p>${esc(e.text)}</p>` : ''}</div></li>`).join('')}</ol></section>
      <section role="tabpanel" id="p2" aria-labelledby="t2"${tab === 'doc' ? '' : ' hidden'}><dl class="sheet"><div><dt>Цел</dt><dd>${esc(t.goal)}</dd></div><div><dt>Очекуван резултат</dt><dd>${esc(t.out)}</dd></div><div><dt>Технологии</dt><dd>${esc(t.tags.join(', '))}</dd></div><div><dt>Мотивација</dt><dd>${esc(D.PROPOSAL.motivation)}</dd></div><div><dt>Предзнаења</dt><dd>${esc(D.PROPOSAL.experience)}</dd></div></dl></section>
    </div><aside>${cover(t.t, 'md', D.STUDENT.name)}<h2>Каде си во процесот</h2>${steps(s)}<p class="small">Согласноста во ThesisHub не е официјално одобрение од факултетот.</p></aside></div></div>`;
  }

  // ---------- Контролна табла ----------
  function dashboard() {
    const fresh = get('student') === 'new', t = D.PROPOSAL.topic, s = D.STATES[state = 'revision'];
    const list = [...saved].map(D.byId).filter(Boolean);
    const savedBlock = `<section><h2>Зачувани теми</h2>${!fresh && list.length ? `<ul class="plainlist">${list.map(x => `<li><a href="catalog.html?q=${encodeURIComponent(x.t)}">${esc(x.t)}</a><span>${x.area}, ${x.level.toLowerCase()} ниво</span>${saveButton(x)}</li>`).join('')}</ul>` : '<p class="none">Означи тема во каталогот за да ја најдеш тука.</p>'}</section>`;
    if (fresh) return `<div class="wrap page"><section class="blank"><div>${cover('', 'lg', D.STUDENT.name)}</div><div><h1>Твојата дипломска уште нема наслов</h1><p class="lead">Избери како ти е најлесно да почнеш. Ништо не се испраќа до ментор додека не поднесеш предлог.</p>
      <ul class="starts"><li><a href="catalog.html"><strong>Разгледај теми</strong><span>Отворени теми и илустративни идеи по област.</span><em>Каталог${icon('chevron', 18)}</em></a></li><li><a href="catalog.html?area=1"><strong>Провери што ти одговара</strong><span>Кратки прашања за интереси, технологии и ниво.</span><em>Thesis Match${icon('chevron', 18)}</em></a></li><li><a href="request.html?state=submitted"><strong>Опиши сопствена идеја</strong><span>Нацртот можеш да го зачуваш и да продолжиш подоцна.</span><em>Thesis Builder${icon('chevron', 18)}</em></a></li></ul></div></section>
      <div class="cols">${savedBlock}<section><h2>Пред да се јавиш на ментор</h2><ul class="tips"><li>Опиши го проблемот во две реченици.</li><li>Наброј што веќе знаеш.</li><li>Предложи како ќе го провериш резултатот.</li></ul></section></div></div>`;
    return `<div class="wrap page"><h1>Здраво, ${D.STUDENT.first}</h1>
      <section class="current"><div class="c-cover">${cover(t.t, 'md', D.STUDENT.name)}</div><div><span class="status ${s.tone}">${s.label}</span><h2><a href="request.html?state=revision">${esc(t.t)}</a></h2><p>Ментор ${D.MENTOR.name}. Верзија ${s.version}, поднесена на ${s.events[0].when.slice(0, 10)}.</p>
        <blockquote><b>Забелешка од менторот</b>${esc(s.note)}</blockquote><div class="row"><a class="btn main" href="request.html?state=revision">Измени и поднеси</a><a class="btn plain" href="request.html?state=revision">Види го текот</a></div></div>
        <div class="c-steps"><h3>Каде си во процесот</h3>${steps(s)}</div></section>
      <div class="cols"><div><section><h2>Нацрти</h2><ul class="plainlist"><li><a href="catalog.html">${D.DRAFT.title}</a><span>Чекор ${D.DRAFT.step} од ${D.DRAFT.steps}, зачувано на ${D.DRAFT.saved}</span></li></ul><a class="btn plain" href="catalog.html">Нов предлог</a></section>${savedBlock}</div>
      <div><section><h2>Претходни предлози</h2><ul class="plainlist"><li><a href="request.html?state=withdrawn">Движење на градските автобуси</a><span>${D.MENTORS[3].name}</span><span class="status mute">Повлечено</span></li><li><a href="request.html?state=rejected">Каталог на универзитетска библиотека</a><span>${D.MENTOR.name}</span><span class="status bad">Одбиено</span></li></ul></section>
      <section><h2>Зачувани ментори</h2><ul class="plainlist"><li><a href="index.html#mentori">${D.MENTORS[16].name}</a><span>${D.MENTORS[16].degree}. Јавен профил, се контактира директно.</span></li></ul></section></div></div></div>`;
  }

  // ---------- Приказ ----------
  const views = { home, catalog, request, dashboard };
  function render() { app.innerHTML = header + `<main id="main" tabindex="-1">${views[page]()}</main>` + footer; }
  render();
  app.addEventListener('click', e => {
    const b = e.target.closest('.burger'); if (b) b.setAttribute('aria-expanded', document.getElementById('nav').classList.toggle('open'));
    const a = e.target.closest('[data-act]'); if (a) act(a.dataset.act, n => { state = n; put({ state: n }); render(); document.getElementById('main').focus(); });
    const t = e.target.closest('[data-tab]'); if (t) { tab = t.dataset.tab; render(); document.querySelector(`[data-tab=${tab}]`).focus(); }
  });
  app.addEventListener('keydown', e => { if (e.target.matches('[role=tab]') && /Arrow(Left|Right)/.test(e.key)) { tab = tab === 'tek' ? 'doc' : 'tek'; render(); document.querySelector(`[data-tab=${tab}]`).focus(); } });
  app.addEventListener('change', e => { if (e.target.name === 'pick') document.getElementById('desk').innerHTML = cover(D.byId(e.target.value).t, 'xl', 'Твоето име'); });
  if (page === 'catalog') catalogEvents();
  bar();
})();
