/* ПРОТОТИП: ситни помошни функции. Распоредот и стилот се посебни за секој концепт. */
(() => {
  const esc = s => String(s ?? '').replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const PATHS = {
    search: '<circle cx="11" cy="11" r="6.5"/><path d="m16 16 4.5 4.5"/>', menu: '<path d="M4 7h16M4 12h16M4 17h16"/>',
    x: '<path d="m6 6 12 12M18 6 6 18"/>', check: '<path d="m5 12.5 4.5 4.5L19 7.5"/>', chevron: '<path d="m9 6 6 6-6 6"/>',
    down: '<path d="m6 9 6 6 6-6"/>', send: '<path d="M12 19V6M6.5 11 12 5.5 17.5 11"/>', user: '<circle cx="12" cy="8" r="3.5"/><path d="M5 20c.6-4 3.4-6 7-6s6.4 2 7 6"/>',
    eye: '<path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z"/><circle cx="12" cy="12" r="2.5"/>',
    edit: '<path d="M5 19h3.5L19 8.5 15.5 5 5 15.5Z"/><path d="m13 7.5 3.5 3.5"/>', redo: '<path d="M19 12a7 7 0 1 1-2-5"/><path d="M19.5 4v4.5H15"/>',
    undo: '<path d="M8 5 4 9l4 4"/><path d="M4 9h10a5.5 5.5 0 0 1 0 11h-3"/>', flag: '<path d="M6 21V4M6 5h11l-2.5 4L17 13H6"/>',
    save: '<path d="M7 4h10v16l-5-4-5 4Z"/>', filter: '<path d="M4 7h16M7 12h10M10 17h4"/>', home: '<path d="M4 11 12 4.5 20 11v8.5h-5.5V14h-5v5.5H4Z"/>',
    list: '<path d="M8.5 7H20M8.5 12H20M8.5 17H20M4 7h.5M4 12h.5M4 17h.5"/>', doc: '<path d="M6 3.5h8l4 4v13H6Z"/><path d="M14 3.5v4h4M9 12.5h6M9 16h6"/>',
    grid: '<path d="M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z"/>', clock: '<circle cx="12" cy="12" r="8"/><path d="M12 7.5V12l3 2"/>',
    compass: '<circle cx="12" cy="12" r="8.5"/><path d="m15.5 8.5-2 5-5 2 2-5Z"/>', out: '<path d="M9 5H5v14h14v-4M13 5h6v6M19 5l-8.5 8.5"/>', plus: '<path d="M12 5v14M5 12h14"/>',
    people: '<circle cx="9" cy="8.5" r="3"/><path d="M3 19c.4-3.3 2.7-5 6-5s5.6 1.7 6 5M15.5 5.800a3 3 0 0 1 0 5.400M17.5 14.5c2 .6 3.200 2.100 3.5 4.5"/>'
  };
  const icon = (n, size = 20) => `<svg class="ic" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${PATHS[n] || ''}</svg>`;
  const cap = (navy = '#17365d', gold = '#bf8832', w = 34) => `<svg width="${w}" height="${Math.round(w * .77)}" viewBox="0 0 48 37" aria-hidden="true"><path fill="${navy}" d="M1 12 24 1l23 11-23 11zM10 20l14 7 14-7v11l-14 7-14-7z"/><path stroke="${gold}" stroke-width="3" fill="none" d="M24 12h18v17"/></svg>`;
  const params = new URLSearchParams(location.search);
  const get = (k, d = '') => params.get(k) ?? d;
  function put(changes) {
    for (const [k, v] of Object.entries(changes)) v === '' || v == null ? params.delete(k) : params.set(k, v);
    try { history.replaceState(null, '', location.pathname + (params.size ? '?' + params : '')); } catch (e) { /* file:// */ }
  }
  const norm = s => s.toLocaleLowerCase('mk');
  function find(f) {
    const q = norm(f.q || '').trim();
    return DATA.TOPICS.filter(t => (!q || norm([t.t, t.sum, t.area, t.tech, t.mentor?.name || '', ...t.related.map(m => m.name)].join(' ')).includes(q))
      && (!f.area || t.a === Number(f.area)) && (!f.level || t.d === f.level) && (!f.kind || t.k === f.kind)
      && (!f.type || (f.type === 'open' ? t.open : t.idea)) && (!f.tech || t.tags.includes(f.tech)));
  }
  // Три состојби: отворена тема, тема чиј ментор моментално не прима барања и илустративна идеја.
  const kind = t => t.idea ? 'Илустративна идеја' : t.open ? 'Отворена тема' : 'Менторот не прима барања';
  const saved = new Set([29, 34]);
  const options = (map, cur, all) => `<option value="">${all}</option>` + Object.entries(map).map(([v, l]) => `<option value="${v}"${String(cur) === v ? ' selected' : ''}>${esc(l)}</option>`).join('');
  const plural = (n, one, many) => `${n} ${n % 10 === 1 && n % 100 !== 11 ? one : many}`;
  const initials = n => n.split(' ').map(x => x[0]).slice(0, 2).join('');

  let live;
  function toast(text) {
    if (!live) { live = document.createElement('div'); live.className = 'toast'; live.setAttribute('role', 'status'); document.body.append(live); }
    live.textContent = text; live.classList.add('on'); clearTimeout(live.t); live.t = setTimeout(() => live.classList.remove('on'), 4200);
  }
  function ask(a, done) {
    const d = document.createElement('dialog'); d.className = 'ask'; d.setAttribute('aria-labelledby', 'ask-t');
    d.innerHTML = a.form
      ? `<form method="dialog"><h2 id="ask-t">Измени и поднеси</h2><p>${esc(DATA.STATES.revision.note)}</p><label for="ask-m">Мотивација и план за мерење</label><textarea id="ask-m" name="motivation" rows="5" autocomplete="off" required>${esc(DATA.PROPOSAL.motivation)}</textarea><div class="ask-row"><button value="no" formnovalidate class="btn">Затвори</button><button value="yes" class="btn main">Поднеси верзија 2</button></div></form>`
      : `<form method="dialog"><h2 id="ask-t">${esc(a.ask)}</h2><p>${esc(a.why)}</p><div class="ask-row"><button value="no" class="btn">Затвори</button><button value="yes" class="btn main">${esc(a.yes)}</button></div></form>`;
    document.body.append(d); d.showModal();
    d.addEventListener('close', () => { const ok = d.returnValue === 'yes'; d.remove(); if (ok) done(); });
  }
  /* Копчињата со data-act ја менуваат состојбата само во меморија. */
  function act(name, setState) {
    const a = DATA.ACTIONS[name];
    if (a.toast) return toast(a.toast);
    ask(a, () => { setState(a.form ? 'review2' : a.to); toast(a.form ? 'Изменетата верзија е поднесена.' : 'Состојбата е ажурирана.'); });
  }
  function button(name, cls = {}) {
    const a = DATA.ACTIONS[name]; const c = 'btn ' + (cls[a.kind] ?? a.kind);
    return a.href ? `<a class="${c}" href="${a.href}"${a.href.startsWith('http') ? ' target="_blank" rel="noopener"' : ''}>${a.label}${a.href.startsWith('http') ? icon('out', 16) : ''}</a>` : `<button type="button" class="${c}" data-act="${name}">${a.label}</button>`;
  }
  // По повторно поднесување историјата останува, а новата верзија чека ментор.
  const full = DATA.STATES.accepted.events;
  DATA.STATES.review2 = { ...DATA.STATES.submitted, label: 'Повторно поднесено', version: 2, events: full.slice(0, 4), head: 'Чека повторно разгледување', next: 'Илина Ветрова ја доби верзија 2. Сега не треба да правиш ништо.' };

  function saveButton(t, text) {
    const on = saved.has(t.id);
    return `<button type="button" class="save${on ? ' on' : ''}" data-save="${t.id}" aria-pressed="${on}" ${text ? '' : `aria-label="Зачувај: ${esc(t.t)}"`}>${icon('save', 18)}${text ? `<span>${on ? 'Зачувана' : 'Зачувај'}</span>` : ''}</button>`;
  }
  document.addEventListener('click', e => {
    const b = e.target.closest('[data-save]'); if (!b) return;
    const id = Number(b.dataset.save), on = !saved.has(id); on ? saved.add(id) : saved.delete(id);
    document.querySelectorAll(`[data-save="${id}"]`).forEach(x => { x.classList.toggle('on', on); x.setAttribute('aria-pressed', on); const s = x.querySelector('span'); if (s) s.textContent = on ? 'Зачувана' : 'Зачувај'; });
    toast(on ? 'Темата е зачувана.' : 'Темата е тргната од зачуваните.');
  });
  /* Мала лента само кога прототипот е отворен самостојно, не во споредбата. */
  function bar() {
    if (window.self !== window.top || params.has('clean')) return;
    const page = document.body.dataset.page, pick = page === 'request'
      ? ['state', { submitted: 'Поднесено', review: 'Во разгледување', revision: 'Потребни измени', accepted: 'Прифатено', completed: 'Завршена', cancelled: 'Откажана', rejected: 'Одбиено', withdrawn: 'Повлечено' }]
      : page === 'dashboard' ? ['student', { active: 'Активен предлог', new: 'Без започнат процес' }] : null;
    const n = document.createElement('div'); n.className = 'proto-bar';
    n.innerHTML = `<a href="../index.html">Прототип: сите концепти</a>` + (pick ? `<label>Состојба <select>${Object.entries(pick[1]).map(([v, l]) => `<option value="${v}"${get(pick[0]) === v ? ' selected' : ''}>${l}</option>`).join('')}</select></label>` : '');
    n.querySelector('select')?.addEventListener('change', e => { params.set(pick[0], e.target.value); location.search = params; });
    document.body.append(n);
  }
  // Ѝ кажува на споредбената страница што е отворено (рамката може да се менува со кликање внатре).
  if (window.self !== window.top) window.parent.postMessage({ proto: true, page: document.body.dataset.page, state: get('state'), student: get('student') }, '*');
  window.P = { kind, esc, icon, cap, get, put, find, saved, options, plural, initials, toast, act, button, saveButton, bar };
})();
