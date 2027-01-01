/* ThesisHub: помошни функции. Без JavaScript формите, филтрите и листите работат преку обични барања. */
const one = (selector, root = document) => root.querySelector(selector);
const all = (selector, root = document) => [...root.querySelectorAll(selector)];

/* ---------- навигација ---------- */
const menu = one('.mobile');

function toggleMenu(open) {
    one('#' + menu.getAttribute('aria-controls')).classList.toggle('open', open);
    menu.setAttribute('aria-expanded', open);
}

if (menu) {
    menu.onclick = () => toggleMenu(menu.getAttribute('aria-expanded') !== 'true');
}

document.addEventListener('keydown', event => {
    if (event.key !== 'Escape') {
        return;
    }
    const account = one('.who[open]');
    if (account) {
        account.open = false;
        one('summary', account).focus();
    } else if (menu?.getAttribute('aria-expanded') === 'true') {
        toggleMenu(false);
        menu.focus();
    }
});

document.addEventListener('click', event => {
    const account = one('.who[open]');
    if (account && !account.contains(event.target)) {
        account.open = false;
    }
});

// Најдолгата адреса што се совпаѓа е тековната: /topics/5 припаѓа на „Дипломски теми“.
const here = all('.nav a,.rail a')
    .filter(link => link.pathname === location.pathname || link.pathname !== '/' &&
        location.pathname.startsWith(link.pathname + '/'))
    .sort((a, b) => b.pathname.length - a.pathname.length)[0];
here?.setAttribute('aria-current', 'page');

/* ---------- полиња ---------- */
all('.showPass').forEach(button => {
    button.onclick = () => {
        const show = button.textContent.startsWith('Прикажи');
        all('[name=password],[name=confirm],[name=current]', button.form)
            .forEach(input => input.type = show ? 'text' : 'password');
        button.textContent = show ? 'Сокриј лозинка' : 'Прикажи лозинка';
    };
});

all('input,textarea,select').forEach(input => {
    input.addEventListener('invalid',
        () => input.setCustomValidity(input.validity.valueMissing ? 'Пополни го ова поле.' :
            input.type === 'email' ? 'Внеси валидна електронска адреса.' :
                input.type === 'password' ? 'Внеси најмалку 8 знаци.' : 'Провери го форматот на внесената вредност.'));
    input.addEventListener('input', () => input.setCustomValidity(''));
});

/* ---------- AI помошник за опис: полето се менува само со „Примени“ ---------- */
const AI_UNAVAILABLE = 'AI помошникот моментално не е достапен. Можеш да продолжиш со рачно уредување.';

async function improveText(box, field) {
    const part = name => one('[data-ai=' + name + ']', box);
    part('consent').hidden = true;
    part('ask').disabled = field.readOnly = true;
    part('status').textContent = 'Се подобрува текстот...';
    try {
        const response = await fetch('/ai/improve', {
            method: 'POST', signal: AbortSignal.timeout(40000),
            body: new URLSearchParams({text: field.value, consent: true, _csrf: field.form.elements._csrf.value})
        });
        const answer = await response.json();
        part('status').textContent = answer.text ? '' : answer.message || AI_UNAVAILABLE;
        if (answer.text) {
            part('text').textContent = answer.text;
            part('result').hidden = false;
            part('result').focus({preventScroll: true});
        }
    } catch {
        part('status').textContent = AI_UNAVAILABLE;
    } finally {
        part('ask').disabled = field.readOnly = false;
    }
}

all('.ai').forEach(box => {
    const field = box.closest('form').elements[box.dataset.field];
    const part = name => one('[data-ai=' + name + ']', box);
    let agreed = false;
    const close = name => {
        part(name).hidden = true;
        part('ask').focus();
    };
    part('ask').onclick = () => {
        part('result').hidden = true;
        part('status').textContent = field.value.trim() ? '' : 'Најпрво внеси опис што сакаш да го подобриш.';
        if (!field.value.trim()) {
            return field.focus();
        }
        if (box.dataset.demo) { // готовиот пример е веќе во страницата, па ништо не се испраќа
            part('result').hidden = false;
            return part('result').focus({preventScroll: true});
        }
        if (agreed) {
            return improveText(box, field);
        }
        part('consent').hidden = false;
        part('consent').focus({preventScroll: true});
    };
    if (!box.dataset.demo) {
        part('send').onclick = () => {
            if (part('ask').disabled) {
                return;
            }
            agreed = true;
            improveText(box, field);
        };
    }
    if (!box.dataset.demo) {
        part('cancel').onclick = () => close('consent');
    }
    part('reject').onclick = () => close('result');
    part('apply').onclick = () => {
        field.value = part('text').textContent;
        field.dispatchEvent(new Event('input', {bubbles: true}));
        part('result').hidden = true;
        field.focus();
    };
});

/* ---------- потврда пред ризично дејство (data-confirm) ---------- */
const confirmDialog = one('#th-confirm');
let pending = null;
let approved = null;
document.addEventListener('submit', event => {
    const button = event.submitter;
    if (event.defaultPrevented || !button?.hasAttribute('data-confirm') || button === approved) {
        return;
    }
    event.preventDefault();
    if (pending) {
        return;
    }
    pending = {form: event.target, button};
    const text = button.dataset.confirm.trim();
    one('#th-confirm-message').textContent = ['true', ''].includes(text) ?
        'Дејство: „' + button.textContent.trim() + '“.' : text;
    confirmDialog.returnValue = '';
    confirmDialog.showModal();
});

confirmDialog?.addEventListener('close', () => {
    const {form, button} = pending ?? {};
    pending = null;
    if (!button) {
        return;
    }
    if (confirmDialog.returnValue !== 'confirm') {
        return button.focus({preventScroll: true});
    }
    approved = button;
    try {
        form.requestSubmit(button);
    } finally {
        approved = null;
    }
});

/* ---------- книгата на почетната: корицата и листовите ги врти CSS, овде се менува само состојбата ---------- */
const folio = one('.folio');
if (folio) {
    const stage = one('.stage', folio), toggle = one('.folio-toggle', folio), sheets = all('.sheet', folio);
    let index = 0, open = false, startX = null;
    const update = announce => {
        const inside = one('.book', folio).contains(document.activeElement);
        stage.classList.toggle('open', open);
        toggle.setAttribute('aria-expanded', open);
        toggle.textContent = open ? 'Затвори ја книгата' : 'Отвори ја книгата';
        sheets.forEach((sheet, i) => {
            sheet.classList.toggle('turned', i < index);
            sheet.inert = !open || i !== index;
        });
        one('.endpaper', folio).inert = !open || index > 0;
        one('.folio-count', folio).textContent = [index + 1, sheets.length].map(n => String(n).padStart(2, '0'))
            .join(' / ');
        if (announce) {
            one('[aria-live]', folio).textContent = 'Тема ' + (index + 1) + ' од ' + sheets.length + ': ' +
                sheets[index].dataset.title;
        }
        if (inside) {
            (open ? one('a', sheets[index]) : toggle).focus({preventScroll: true});
        }
    };
    const cover = () => {
        const text = sheets[index].dataset.title, title = one('.b-title', stage);
        title.className = 'b-title ' + (text.length > 90 ? 'xl' : text.length > 52 ? 'l' : text.length > 30 ? 'm' : '');
        title.textContent = one('.b-spine span', stage).textContent = text;
        stage.classList.remove('swap');
    };
    const turn = step => {
        index = (index + step + sheets.length) % sheets.length;
        update(true);
        if (!open) {
            stage.classList.add('swap');
        }
        setTimeout(cover, open || matchMedia('(prefers-reduced-motion:reduce)').matches ? 0 : 200);
    };
    const show = value => {
        open = value;
        update(open);
    };
    sheets.forEach((sheet, i) => sheet.style.setProperty('--i', i));
    toggle.onclick = () => show(!open);
    all('[data-turn]', folio).forEach(button => button.onclick = () => turn(Number(button.dataset.turn)));
    one('.book', folio).onclick = () => open || show(true);
    folio.addEventListener('keydown', event => {
        if (event.key === 'ArrowLeft') {
            turn(-1);
        } else if (event.key === 'ArrowRight') {
            turn(1);
        } else if (event.key === 'Escape' && open) {
            show(false);
        } else {
            return;
        }
        event.preventDefault();
    });
    stage.addEventListener('touchstart', event => startX = event.touches.length === 1 ? event.touches[0].clientX : null,
        {passive: true});
    stage.addEventListener('touchend', event => {
        const distance = startX === null ? 0 : event.changedTouches[0].clientX - startX;
        if (Math.abs(distance) > 45) {
            turn(distance < 0 ? 1 : -1);
        }
    });
}

/* ---------- споредба на најмногу три теми ---------- */
const bar = one('#compare');
const boxes = all('.pick');
const removeButtons = all('[data-remove]');

function storedTopics() {
    if (location.pathname === '/topics/compare') {
        return all('[data-selected-topic]').map(x => x.dataset.selectedTopic);
    }
    try {
        const stored = JSON.parse(sessionStorage.getItem('topics') || '[]');
        return Array.isArray(stored) ? [...new Set(stored.filter(x => /^[1-9][0-9]{0,17}$/.test(x)))].slice(0, 3) : [];
    } catch {
        return [];
    }
}

let ids = storedTopics();

function showSelection(text) {
    try {
        sessionStorage.setItem('topics', JSON.stringify(ids));
    } catch { /* прелистувачот не дозволува зачувување */
    }
    boxes.forEach(box => box.checked = ids.includes(box.value));
    if (!bar) {
        return;
    }
    bar.hidden = !ids.length;
    one('strong', bar).textContent = text ||
        (ids.length === 1 ? 'Избери уште една тема' : 'Избрани теми: ' + ids.length);
    const link = one('a', bar);
    link.hidden = ids.length < 2;
    link.href = '/topics/compare?ids=' + ids.join(',');
}

boxes.forEach(box => box.onchange = () => {
    const full = box.checked && ids.length === 3;
    ids = ids.filter(id => id !== box.value);
    if (box.checked && !full) {
        ids.push(box.value);
    }
    showSelection(full && 'Може да споредиш најмногу три теми');
});

if (bar) {
    one('button', bar).onclick = () => {
        ids = [];
        showSelection();
    };
}

removeButtons.forEach(button => button.onclick = () => {
    ids = ids.filter(id => id !== button.dataset.remove);
    showSelection();
    location.href = '/topics/compare?ids=' + ids.join(',');
});

window.addEventListener('pageshow', () => {
    ids = storedTopics();
    showSelection();
});

/* ---------- избор на технологии ---------- */
for (const box of all('.tools')) {
    const search = one('[data-search]', box), none = one('[name=none]', box), options = all('[name=tech]', box);
    const refresh = event => {
        if (event?.target === none && none?.checked) {
            options.forEach(x => x.checked = false);
        }
        if (event?.target.name === 'tech' && none) {
            none.checked = false;
        }
        const query = search.value.trim().toLowerCase();
        options.forEach(x => x.parentNode.hidden = !x.checked && !x.value.toLowerCase().includes(query));
        all('.toolgroup', box).forEach(group => group.hidden = !one('label:not([hidden])', group));
        one('[data-count]', box).textContent = 'Избрани: ' + options.filter(x => x.checked).length;
    };
    box.addEventListener('input', refresh);
    refresh();
}

/* ---------- Thesis Match: едно прашање по чекор ---------- */
const match = one('#match');
if (match) {
    const steps = all('section', match), error = one('[role=alert]', match), next = one('#next'),
        previous = one('#prev');
    let step = 0;
    const show = index => {
        step = index;
        error.textContent = '';
        steps.forEach((section, i) => section.hidden = i !== step);
        one('#counter').textContent = step === 5 ? 'Преглед' : 'Чекор ' + (step + 1) + ' од 5';
        one('progress', match).value = Math.min(5, step + 1);
        previous.hidden = !step;
        next.hidden = step === 5;
        one('#finish').hidden = step !== 5;
        if (step === 5) {
            one('#answers').replaceChildren(...steps.slice(0, 5).map((section, i) => {
                const row = document.createElement('div'), edit = document.createElement('button');
                row.className = 'answer';
                row.append(
                    all(':checked', section).map(x => (one('b', x.parentNode) || x.parentNode).textContent.trim())
                        .join(', '), edit);
                edit.type = 'button';
                edit.className = 'btn outline small';
                edit.textContent = 'Измени';
                edit.setAttribute('aria-label', 'Измени: ' + one('h2', section).textContent);
                edit.onclick = () => show(i);
                return row;
            }));
        }
        if (step || window.scrollY > 200) {
            match.scrollIntoView({block: 'start'});
        }
    };
    next.onclick = () => {
        const count = all(':checked', steps[step]).length;
        if (!count || !step && count > 3) {
            error.textContent = step ? 'Избери одговор за да продолжиш.' : 'Избери од една до три области.';
            return;
        }
        show(step + 1);
    };
    previous.onclick = () => show(step - 1);
    match.onsubmit = event => {
        if (step === 5) {
            return;
        }
        event.preventDefault();
        next.click();
    };
    show(0);
}

/* ---------- Thesis Builder: филтер на ментори во чекор 2 ---------- */
const mentorSearch = one('#mentorSearch');
mentorSearch?.addEventListener('input', () => {
    const query = mentorSearch.value.trim().toLowerCase();
    for (const person of all('#draft .opts > label')) {
        person.hidden = !one('input:checked', person) && !person.textContent.toLowerCase().includes(query);
    }
});

/* ---------- избор на ментор за тема: изборот останува и на следните страници ---------- */
const mentorForm = one('#mentor-selection-form');
if (mentorForm) {
    const filterValue = one('#mentor-filter-value'), carried = one('#mentor-carried');
    const updateMentor = () => {
        const selected = one('.mentor-picker-radio:checked', mentorForm);
        if (!selected) {
            return;
        }
        carried.disabled = true;
        filterValue.disabled = false;
        filterValue.value = selected.value;
        one('#selected-mentor-name').textContent = selected.dataset.name;
        const current = new URL(location.href);
        current.searchParams.set('mentor', selected.value);
        if (!current.searchParams.has('page')) {
            current.searchParams.set('page', mentorForm.dataset.page);
        }
        history.replaceState(history.state, '', current);
        for (const link of all('.mentor-page-link', mentorForm)) {
            const target = new URL(link.href);
            target.searchParams.set('mentor', selected.value);
            link.href = target;
        }
    };
    mentorForm.addEventListener('change', event => event.target.matches('.mentor-picker-radio') && updateMentor());
    window.addEventListener('pageshow', updateMentor);
}

/* ---------- администрација: пребарување во листата со ментори ---------- */
all('[data-mentor-filter]').forEach(filter => {
    const select = filter.form.elements.mentorId;
    filter.addEventListener('input', () => {
        const query = filter.value.trim().toLowerCase();
        for (const option of select.options) {
            option.hidden = !!option.value &&
                !option.textContent.toLowerCase().includes(query);
        }
        if (select.selectedOptions[0]?.hidden) {
            select.value = '';
        }
    });
});
