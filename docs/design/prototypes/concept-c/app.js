/* ПРОТОТИП, концепт C: академско откривање. Thesis Match е реченица, областите се мапа, предлогот е разговор меѓу две страни. */
(() => {
  const { esc, icon, cap, get, put, find, saved, options, plural, initials, act, button, saveButton, bar } = P;
  const D = DATA, page = document.body.dataset.page, app = document.getElementById('app');
  const logged = page === 'request' || page === 'dashboard', fresh = get('student') === 'new';
  const TECH = ['Java', 'Python', 'JavaScript', 'PostgreSQL', 'React', 'HTML', 'Docker', 'Figma', 'Kotlin'].filter(x => D.TOPICS.some(t => t.tags.includes(x)));
  const LV = { BEGINNER: 'почетно', INTERMEDIATE: 'средно', ADVANCED: 'напредно' }, KD = { PRACTICAL: 'практична', RESEARCH: 'истражувачка', THEORETICAL: 'теоретска', MIXED: 'комбинирана' };
  const count = {}; D.TOPICS.forEach(t => count[t.a] = (count[t.a] || 0) + 1);

  const header = `<a class="skip" href="#main">Премини на содржината</a><header class="top"><a class="brand" href="index.html" translate="no">${cap()}<span>ThesisHub</span></a>
    <form class="gsearch" action="catalog.html" role="search">${icon('search', 19)}<label class="sr" for="gs">Пребарај теми и ментори</label><input id="gs" type="search" name="q" autocomplete="off" placeholder="Тема, технологија или ментор…" value="${esc(get('q'))}"></form>
    <nav aria-label="Главна навигација">${[['index.html#mapa', '', 'Истражи'], ['catalog.html', 'catalog', 'Теми'], logged ? ['dashboard.html', 'dashboard', 'Мојот пат'] : ['dashboard.html?student=new', '', 'Најава']].map(([h, k, l]) => `<a href="${h}"${k === page ? ' aria-current="page"' : ''}>${l}</a>`).join('')}</nav>
    <button type="button" class="burger" aria-haspopup="dialog" aria-label="Отвори мени">${icon('menu', 24)}</button></header>`;
  const footer = `<footer><p><strong>ThesisHub е независен студентски проект.</strong> Инспириран е од академската средина на ФИНКИ и не претставува официјален информациски систем на факултетот.</p><p><a href="https://finki.ukim.mk/procedura-za-diplomska-rabota/" target="_blank" rel="noopener">Официјална постапка за дипломска работа ${icon('out', 15)}</a><br>Ангела Сибиновска, 233033</p></footer>`;

  // ---------- Реченица ----------
  const m = { area: get('area'), tech: get('tech'), kind: get('kind'), level: get('level') };
  const techs = Object.fromEntries(TECH.map(x => [x, x]));
  const slot = (n, label, map, any) => `<label class="slot${m[n] ? ' on' : ''}"><span class="sr">${label}</span><select name="${n}">${options(map, m[n], any)}</select></label>`;
  const sentence = `<form id="sentence" class="sentence">Ме интересира ${slot('area', 'Област', D.AREAS, 'која било област')}, сакам да користам ${slot('tech', 'Технологија', techs, 'која било технологија')} и да работам ${slot('kind', 'Тип на работа', KD, 'каква било')} тема на ${slot('level', 'Ниво', LV, 'кое било')} ниво.</form>`;
  const any = () => Object.values(m).some(Boolean);
  const card = (r, big) => { const t = r.topic; return `<article class="card${t.idea ? ' idea' : t.open ? '' : ' busy'}">
    <div class="c-top"><span class="kind">${P.kind(t)}</span>${saveButton(t)}</div>
    <h3><button type="button" data-open="${t.id}">${esc(t.t)}</button></h3><p>${esc(t.sum)}</p>
    ${r.score ? `<div class="fit"><meter min="0" max="100" value="${r.score}" aria-label="Совпаѓање">${r.score}%</meter><b>${r.score}%</b><span>${r.why.join(', ')}</span></div>` : `<p class="meta">${t.area}, ${t.level.toLowerCase()} ниво, ${t.months}</p>`}
    <p class="by">${t.idea ? (t.related.length ? `${icon('people', 17)}${plural(t.related.length, 'професор', 'професори')} со сродни интереси` : '') : `${icon('user', 17)}${t.mentor.name}, тест-сметка`}</p></article>`; };

  // ---------- Мапа на области (врски од јавните профили) ----------
  const POS = { 5: [50, 47], 1: [31, 38], 2: [28, 66], 3: [53, 76], 4: [70, 60], 9: [73, 31], 6: [48, 17], 7: [90, 45], 8: [11, 50], 10: [13, 20], 14: [90, 75], 15: [74, 86], 16: [30, 13], 19: [10, 82], 21: [90, 14] };
  const pub = Object.values(D.MENTORS).filter(x => !x.demo), links = [];
  const ids = Object.keys(POS).map(Number);
  ids.forEach((a, i) => ids.slice(i + 1).forEach(b => { const n = pub.filter(x => x.areas.includes(a) && x.areas.includes(b)).length; if (n > 1) links.push([a, b, n]); }));
  let area = Number(m.area) || 5;
  const map = () => `<div class="map" id="map"><svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">${links.map(([a, b, n]) => `<line x1="${POS[a][0]}" y1="${POS[a][1]}" x2="${POS[b][0]}" y2="${POS[b][1]}" data-l="${a} ${b}" stroke-width="${n}" vector-effect="non-scaling-stroke"/>`).join('')}</svg>
    ${ids.map(a => `<button type="button" data-area="${a}" style="left:${POS[a][0]}%;top:${POS[a][1]}%;--s:${count[a]}" aria-label="${D.AREAS[a]}, ${plural(count[a], 'тема', 'теми')}"><b>${count[a]}</b><span>${D.AREAS[a]}</span></button>`).join('')}</div>`;
  function areaPanel() {
    const ts = D.TOPICS.filter(t => t.a === area), ps = pub.filter(x => x.areas.includes(area)), near = links.filter(l => l[0] === area || l[1] === area).sort((a, b) => b[2] - a[2]).slice(0, 3).map(l => l[0] === area ? l[1] : l[0]);
    document.querySelectorAll('[data-area]').forEach(b => b.setAttribute('aria-pressed', Number(b.dataset.area) === area));
    document.querySelectorAll('[data-l]').forEach(l => l.classList.toggle('on', l.dataset.l.split(' ').includes(String(area))));
    document.getElementById('panel').innerHTML = `<h3>${D.AREAS[area]}</h3><h4>Теми и идеи</h4><ul>${ts.slice(0, 4).map(t => `<li><button type="button" data-open="${t.id}">${esc(t.t)}</button></li>`).join('')}</ul>
      <h4>Професори што ја наведуваат областа</h4><ul class="who">${ps.slice(0, 4).map(x => `<li><i aria-hidden="true">${initials(x.name)}</i>${x.name}</li>`).join('')}</ul>${ps.length > 4 ? `<p class="meta">И уште ${ps.length - 4}</p>` : ''}
      ${near.length ? `<h4>Блиски области</h4><p class="near">${near.map(a => `<button type="button" data-area-go="${a}">${D.AREAS[a]}</button>`).join('')}</p>` : ''}<a class="btn main" href="catalog.html?area=${area}">Види ги темите</a>`;
  }
  function home() {
    return `<section class="hero"><h1>Кажи што те интересира. Ќе ти покажеме каде да почнеш.</h1>${sentence}<p class="rule">Thesis Match споредува според јасни правила: област, технологии, тип и ниво. Не користи вештачка интелигенција.</p></section>
      <section class="results"><div class="r-h"><h2 id="r-t" aria-live="polite"></h2><a id="r-all" href="catalog.html">Сите теми</a></div><div class="cards" id="cards"></div></section>
      <section class="explore" id="mapa"><h2>Мапа на областите</h2><p class="lead">Бројот покажува колку теми и идеи има.<span class="wide"> Линијата поврзува области што ги наведуваат барем двајца исти професори.</span></p><div class="mapwrap">${map()}<div class="panel" id="panel" aria-live="polite"></div></div></section>
      <section class="after"><h2>Кога ќе најдеш тема</h2><div class="after-g"><div><h3>Подготви предлог</h3><p>Опиши проблем, цел и очекуван резултат. Нацртот го гледаш само ти.</p><a href="dashboard.html?student=new">Почни предлог</a></div><div><h3>Разговарај со ментор</h3><p>Менторот може да прифати, да одбие или да побара измени. Јавните профили се контактираат директно.</p><a href="request.html?state=revision">Погледни пример</a></div><div><h3>Пријави ја на факултетот</h3><p>Официјалната пријава се прави надвор од ThesisHub, според постапката на ФИНКИ.</p><a href="https://finki.ukim.mk/procedura-za-diplomska-rabota/" target="_blank" rel="noopener">Отвори ја постапката</a></div></div></section>`;
  }
  function homeDraw() {
    const r = any() ? D.match(m) : [1, 29, 48].map(D.byId).map(t => ({ topic: t, score: 0 }));
    document.getElementById('r-t').textContent = any() ? (r.length ? 'Најблиску до твојот избор' : 'Нема совпаѓање. Смени еден дел од реченицата.') : 'Три примери за почеток';
    document.getElementById('cards').innerHTML = r.slice(0, 3).map(x => card(x)).join('');
    const q = new URLSearchParams(Object.entries(m).filter(x => x[1])); document.getElementById('r-all').href = 'catalog.html' + (any() ? '?' + q : ''); document.getElementById('r-all').textContent = any() && r.length > 3 ? `Прикажи ги сите ${r.length}` : 'Сите теми';
  }

  // ---------- Каталог ----------
  let shown = 12, type = get('type'), q = get('q');
  function catalog() {
    return `<section class="hero slim"><h1>Дипломски теми</h1>${sentence}</section><div class="cat"><div class="strip" role="group" aria-label="Области"><button type="button" data-chip="">Сите области <b>${D.TOPICS.length}</b></button>${ids.sort((a, b) => count[b] - count[a]).map(a => `<button type="button" data-chip="${a}">${D.AREAS[a]} <b>${count[a]}</b></button>`).join('')}</div>
      <div class="bar"><p id="total" aria-live="polite"></p><div class="seg" role="group" aria-label="Вид на тема">${[['', 'Сите'], ['open', 'Отворени'], ['idea', 'Идеи']].map(([v, l]) => `<button type="button" data-type="${v}">${l}</button>`).join('')}</div></div><div id="active" class="active"></div><h2 class="sr">Резултати</h2><div class="cards" id="cards"></div><div class="more"><button type="button" class="btn plain" id="next">Прикажи уште</button></div></div>`;
  }
  function catDraw() {
    const base = new Set(find({ q, type }).map(t => t.id)); let r = any() ? D.match(m).filter(x => base.has(x.topic.id)) : find({ q, type }).map(t => ({ topic: t, score: 0 }));
    if (m.area) r = r.filter(x => x.topic.a === Number(m.area));
    document.getElementById('total').textContent = r.length ? `${plural(r.length, 'тема', 'теми')}${any() ? ', подредени според совпаѓање' : ''}` : '';
    document.getElementById('cards').innerHTML = r.length ? r.slice(0, shown).map(x => card(x)).join('') : '<div class="empty"><h2>Нема теми за овој избор</h2><p>Смени дел од реченицата или опиши ја сопствената идеја.</p><button type="button" class="btn main" data-reset>Почни одново</button></div>';
    document.getElementById('next').hidden = r.length <= shown;
    document.querySelectorAll('[data-type]').forEach(b => b.setAttribute('aria-pressed', b.dataset.type === type)); document.querySelectorAll('[data-chip]').forEach(b => b.setAttribute('aria-pressed', b.dataset.chip === String(m.area)));
    const on = [['q', q && `„${q}“`], ['area', D.AREAS[m.area]], ['tech', m.tech], ['kind', D.KINDS[m.kind]], ['level', D.LEVELS[m.level]]].filter(x => x[1]);
    document.getElementById('active').innerHTML = on.map(([k, l]) => `<button type="button" data-off="${k}" aria-label="Тргни: ${esc(l)}">${esc(l)}${icon('x', 15)}</button>`).join('') + (on.length > 1 ? '<button type="button" class="all" data-reset>Почни одново</button>' : '');
  }
  function sync() { for (const k in m) { const s = document.querySelector(`#sentence [name=${k}]`); if (s) { s.value = m[k]; s.parentElement.classList.toggle('on', !!m[k]); } } put({ ...m, q, type }); page === 'home' ? homeDraw() : catDraw(); }

  // ---------- Детали ----------
  function open(id) {
    const t = D.byId(id), d = document.createElement('dialog'); d.className = 'sheet'; d.setAttribute('aria-labelledby', 'sh');
    d.innerHTML = `<div class="sh-top"><span class="kind">${P.kind(t)}</span><button type="button" class="x" aria-label="Затвори" data-x>${icon('x', 22)}</button></div><h2 id="sh" tabindex="-1">${esc(t.t)}</h2><p>${esc(t.sum)}</p>
      <dl><div><dt>Област</dt><dd>${t.area}</dd></div><div><dt>Обем</dt><dd>${t.level} ниво, ${t.months}</dd></div><div><dt>Технологии</dt><dd>${esc(t.tags.join(', '))}</dd></div><div><dt>Цел</dt><dd>${esc(t.goal)}</dd></div><div><dt>Предзнаења</dt><dd>${esc(t.req)}</dd></div><div><dt>Резултат</dt><dd>${esc(t.out)}</dd></div></dl>
      <h3>${t.idea ? 'Кому да се обратиш' : 'Ментор'}</h3><ul class="who">${(t.idea ? t.related : [t.mentor]).map(x => `<li><i aria-hidden="true">${initials(x.name)}</i><span>${x.name}<small>${x.degree}</small></span></li>`).join('')}</ul>${t.idea ? '<p class="meta">Професорите имаат сродни интереси. Достапноста за менторство не е потврдена.</p>' : ''}
      <div class="sh-act"><a class="btn main" href="${t.open ? 'request.html?state=submitted' : 'dashboard.html?student=new'}">${t.open ? 'Аплицирај за темата' : 'Почни предлог од идејата'}</a>${saveButton(t, true)}</div>`;
    d.addEventListener('click', e => { if (e.target === d || e.target.closest('[data-x]')) d.close(); }); d.addEventListener('close', () => d.remove()); document.body.append(d); d.showModal(); d.querySelector('#sh').focus();
  }
  function menu() {
    const d = document.createElement('dialog'); d.className = 'fullmenu'; d.setAttribute('aria-label', 'Мени');
    d.innerHTML = `<div class="sh-top"><span class="brand">${cap('#17365d', '#8a5c10')}ThesisHub</span><button type="button" class="x" aria-label="Затвори" data-x>${icon('x', 24)}</button></div><nav aria-label="Мени">${[['index.html', 'Почетна'], ['index.html#mapa', 'Истражи области'], ['catalog.html', 'Дипломски теми'], ['dashboard.html', 'Мојот пат'], ['request.html?state=revision', 'Мојот предлог']].map(x => `<a href="${x[0]}">${x[1]}</a>`).join('')}</nav>`;
    d.addEventListener('click', e => { if (e.target.closest('[data-x],nav a')) d.close(); }); d.addEventListener('close', () => d.remove()); document.body.append(d); d.showModal();
  }

  // ---------- Предлог ----------
  let state = D.STATES[get('state', 'revision')] ? get('state', 'revision') : 'revision';
  const PATH = ['Поднесување', 'Разгледување', 'Согласност', 'Официјална пријава'];
  const path = s => `<ol class="path">${PATH.map((l, i) => { const k = i + 1, c = s.closed && k === s.stage ? 'stop' : k < s.stage ? 'done' : k === s.stage ? 'now' : ''; return `<li class="${c}${i === 3 ? ' ext' : ''}"${c === 'now' ? ' aria-current="step"' : ''}><i>${c === 'done' ? icon('check', 18) : c === 'stop' ? icon('x', 18) : ''}</i>${l}${c === 'done' ? '<span class="sr">, завршено</span>' : c === 'stop' ? '<small>Прекинато</small>' : c === 'now' ? '<small>Тука си</small>' : i === 3 ? '<small>На факултетот</small>' : ''}</li>`; }).join('')}</ol>`;
  function request() {
    const s = D.STATES[state], t = D.PROPOSAL.topic, last = s.events.length - 1;
    return `<div class="page"><a class="back" href="dashboard.html">${icon('chevron', 17)}Мојот пат</a><div class="q-h"><div><h1>${esc(t.t)}</h1><p class="lead">${esc(t.sum)}</p></div><span class="tag ${s.tone}">${s.label}</span></div>${path(s)}
      <div class="talk-wrap"><section class="talk" aria-label="Тек на предлогот"><div class="sides"><span><i aria-hidden="true">${initials(D.STUDENT.name)}</i>Ти</span><span>${D.MENTOR.name}<i aria-hidden="true">${initials(D.MENTOR.name)}</i></span></div>
        <ol>${s.events.map((e, i) => `<li class="${e.who} ${e.tone}${i === last ? ' last' : ''}"><div>${icon(e.icon, 18)}<h2>${e.title}</h2><time>${e.when}</time>${e.text ? `<p>${esc(e.text)}</p>` : ''}</div></li>`).join('')}</ol>
        <div class="do ${s.closed ? 'closed' : s.turn}"><h2>${s.head}</h2><p>${esc(s.next)}</p><div class="row">${s.actions.map(a => button(a)).join('')}</div></div></section>
      <aside><h2>Во предлогот</h2><dl><div><dt>Ментор</dt><dd>${D.MENTOR.name}, тест-сметка</dd></div><div><dt>Поднесено</dt><dd>${s.events[0].when.slice(0, 10)}, верзија ${s.version}</dd></div><div><dt>Цел</dt><dd>${esc(t.goal)}</dd></div><div><dt>Резултат</dt><dd>${esc(t.out)}</dd></div><div><dt>Мотивација</dt><dd>${esc(D.PROPOSAL.motivation)}</dd></div></dl><p class="meta">Согласноста во ThesisHub е прелиминарна и не ја заменува официјалната пријава.</p></aside></div></div>`;
  }

  // ---------- Контролна табла ----------
  function dashboard() {
    const s = D.STATES.revision, t = D.PROPOSAL.topic, sv = [...saved].map(D.byId).filter(Boolean);
    const prof = fresh ? {} : { area: 1, tech: 'Java' }, rec = D.match(prof).filter(r => r.topic.id !== 1 && (r.topic.open || r.topic.idea)).slice(0, 3);
    const li = (cls, title, sub, body) => `<li class="${cls}"${cls === 'now' ? ' aria-current="step"' : ''}><i>${cls === 'done' ? icon('check', 20) : ''}</i><div><h2>${title}</h2><p class="meta">${sub}</p>${body || ''}</div></li>`;
    const savedList = `<section><h2>Зачувани теми</h2><ul class="list">${sv.map(x => `<li><button type="button" data-open="${x.id}">${esc(x.t)}</button>${saveButton(x)}</li>`).join('')}</ul><h2>Зачувани ментори</h2><ul class="who"><li><i aria-hidden="true">ИК</i><span>${D.MENTORS[16].name}<small>Јавен профил, се контактира директно</small></span></li></ul></section>`;
    const steps = fresh ? li('now', 'Најди тема', 'Почни од она што ти е интересно.', `<div class="task"><p>Состави ја реченицата и ќе добиеш теми со објаснување зошто ти одговараат.</p><div class="row"><a class="btn main" href="index.html">Најди тема</a><a class="btn plain" href="catalog.html">Разгледај ги сите</a></div></div>`) + li('', 'Подготви предлог', 'Проблем, цел и очекуван резултат.') + li('', 'Договори се со ментор', 'Менторот прифаќа, одбива или бара измени.') + li('ext', 'Пријави ја на факултетот', 'Надвор од ThesisHub.')
      : li('done', 'Најди тема', `Избрана: ${esc(t.t)}`) + li('done', 'Подготви предлог', `Верзија ${s.version} е поднесена на ${s.events[0].when.slice(0, 10)}`) + li('now', 'Договори се со ментор', `${D.MENTOR.name} побара измени на 09.03.2026`, `<div class="task"><blockquote>${esc(s.note)}</blockquote><div class="row"><a class="btn main" href="request.html?state=revision">Измени и поднеси</a><a class="btn plain" href="request.html?state=revision">Отвори го разговорот</a></div></div>`) + li('ext', 'Пријави ја на факултетот', 'Надвор од ThesisHub, откако ќе се договорите.');
    return `<div class="page"><h1>${fresh ? 'Твојот пат почнува тука' : 'Следно: измени го предлогот'}</h1><div class="dash"><ol class="journey">${steps}</ol><aside>${fresh ? `<section><h2>Немаш зачувани теми</h2><p>Означи тема додека разгледуваш и ќе те чека тука.</p></section>` : `<section><h2>Нацрт</h2><p><a href="catalog.html">${D.DRAFT.title}</a><br><span class="meta">Чекор ${D.DRAFT.step} од ${D.DRAFT.steps}, зачувано на ${D.DRAFT.saved}</span></p></section>${savedList}<section><h2>Затворени предлози</h2><ul class="list"><li><a href="request.html?state=rejected">Каталог на универзитетска библиотека</a><span class="tag bad">Одбиено</span></li><li><a href="request.html?state=withdrawn">Движење на градските автобуси</a><span class="tag mute">Повлечено</span></li></ul></section>`}</aside></div>
      ${fresh ? '' : `<section class="rec"><div class="r-h"><h2>Според твоите интереси</h2><a href="index.html?area=1&tech=Java">Смени интереси</a></div><p class="lead">Веб програмирање и Java</p><div class="cards">${rec.map(r => card(r)).join('')}</div></section>`}</div>`;
  }

  const views = { home, catalog, request, dashboard };
  function render() { app.innerHTML = header + `<main id="main" tabindex="-1">${views[page]()}</main>` + footer; }
  render(); if (page === 'home') { homeDraw(); areaPanel(); } if (page === 'catalog') catDraw();
  app.addEventListener('change', e => { if (e.target.closest('#sentence')) { m[e.target.name] = e.target.value; shown = 12; sync(); if (page === 'home' && e.target.name === 'area' && m.area) { area = Number(m.area); areaPanel(); } } });
  app.addEventListener('submit', e => { if (page === 'catalog' && e.target.matches('.gsearch')) { e.preventDefault(); q = e.target.q.value.trim(); sync(); } if (e.target.id === 'sentence') e.preventDefault(); });
  if (page === 'catalog') document.getElementById('gs').addEventListener('input', e => { q = e.target.value.trim(); shown = 12; sync(); });
  app.addEventListener('click', e => {
    const on = s => e.target.closest(s); let x;
    if ((x = on('[data-open]'))) open(x.dataset.open);
    if ((x = on('[data-area]'))) { area = Number(x.dataset.area); areaPanel(); }
    if ((x = on('[data-area-go]'))) { area = Number(x.dataset.areaGo); areaPanel(); document.querySelector(`[data-area="${area}"]`).focus(); }
    if ((x = on('[data-chip]'))) { m.area = x.dataset.chip; shown = 12; sync(); }
    if ((x = on('[data-type]'))) { type = x.dataset.type; shown = 12; sync(); }
    if ((x = on('[data-off]'))) { if (x.dataset.off === 'q') { q = ''; document.getElementById('gs').value = ''; } else m[x.dataset.off] = ''; sync(); document.querySelector('#active button')?.focus(); }
    if (on('[data-reset]')) { for (const k in m) m[k] = ''; q = type = ''; document.getElementById('gs').value = ''; sync(); document.querySelector('#sentence select').focus(); }
    if (on('#next')) { const at = shown; shown += 12; catDraw(); document.querySelectorAll('.card h3 button')[at]?.focus(); }
    if (on('.burger')) menu();
    if ((x = on('[data-act]'))) act(x.dataset.act, n => { state = n; put({ state: n }); render(); document.getElementById('main').focus(); });
  });
  bar();
})();
