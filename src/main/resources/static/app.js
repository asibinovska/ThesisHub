const menu = document.querySelector('.mobile');
menu.onclick = () => menu.setAttribute('aria-expanded', document.querySelector('nav').classList.toggle('open'));
document.querySelectorAll('nav a,.menu a').forEach(link => {
    if (link.pathname === location.pathname) {
        link.classList.add('here');
        link.setAttribute('aria-current', 'page');
    }
});
document.querySelectorAll('.showPass').forEach(button => {
    button.onclick = () => {
        const show = button.textContent.startsWith('Прикажи');
        button.form.querySelectorAll('[name=password],[name=confirm],[name=current]').forEach(input => input.type = show ? 'text' : 'password');
        button.textContent = show ? 'Сокриј лозинка' : 'Прикажи лозинка';
    };
});
document.querySelectorAll('input,textarea,select').forEach(input => {
    input.oninvalid = () => input.setCustomValidity(input.validity.valueMissing ? 'Пополнете го ова поле.' :
        input.type === 'email' ? 'Внесете валидна електронска адреса.' :
            input.type === 'password' ? 'Внесете најмалку 8 знаци.' : 'Проверете го форматот на внесената вредност.');
    input.oninput = () => input.setCustomValidity('');
});
/* Universal ThesisHub confirmation dialog */

const confirmDialog = document.getElementById('th-confirm');
const confirmMessage = document.getElementById('th-confirm-message');

let pendingConfirmation = null;
let approvedButton = null;

document.addEventListener('submit', event => {

    const button = event.submitter;

    if (
        event.defaultPrevented ||
        !button?.hasAttribute('data-confirm') ||
        button === approvedButton
    ) {
        return;
    }

    const raw = button.dataset.confirm.trim();

    const message = ['true', 'yes', ''].includes(raw)
        ? 'Потврди ја операцијата „' + button.textContent.trim() + '“.'
        : raw;

    // Fallback for browsers without dialog support.
    if (
        !confirmDialog ||
        !confirmMessage ||
        typeof confirmDialog.showModal !== 'function' ||
        typeof event.target.requestSubmit !== 'function'
    ) {
        if (!window.confirm(message)) {
            event.preventDefault();
        }

        return;
    }

    event.preventDefault();

    if (pendingConfirmation) {
        return;
    }

    pendingConfirmation = {
        form: event.target,
        button: button
    };

    confirmMessage.textContent = message;

    confirmDialog.returnValue = '';
    confirmDialog.showModal();

});

confirmDialog?.addEventListener('close', () => {

    const pending = pendingConfirmation;

    pendingConfirmation = null;

    if (!pending) {
        return;
    }

    if (confirmDialog.returnValue !== 'confirm') {
        pending.button.focus({ preventScroll: true });
        return;
    }

    const { form, button } = pending;

    if (
        !form.isConnected ||
        button.form !== form ||
        button.disabled
    ) {
        return;
    }

    approvedButton = button;

    try {
        form.requestSubmit(button);
    } finally {
        approvedButton = null;
    }

});
const bar = document.querySelector('#compare');
const boxes = document.querySelectorAll('.pick');

function selection() {
    if (location.pathname === '/topics/compare')
        return Array.from(document.querySelectorAll('[data-selected-topic]'), x => x.dataset.selectedTopic);
    try {
        const stored = JSON.parse(sessionStorage.getItem('topics') || '[]');
        return Array.isArray(stored) ? [...new Set(stored.filter(x => typeof x === 'string' && /^[1-9][0-9]{0,17}$/.test(x)))].slice(0, 3) : [];
    } catch {
        return [];
    }
}

let ids = selection();

function update() {
    try {
        sessionStorage.setItem('topics', JSON.stringify(ids));
    } catch { /* storage disabled */
    }
    boxes.forEach(box => box.checked = ids.includes(box.value));
    if (!bar) return;
    bar.hidden = !ids.length;
    bar.querySelector('strong').textContent = 'Избрани теми: ' + ids.length;
    const compare = bar.querySelector('a');
    compare.hidden = ids.length < 2;
    compare.href = '/topics/compare?ids=' + ids.join(',');
}

boxes.forEach(box => box.onchange = () => {
    ids = ids.filter(id => id !== box.value);
    if (box.checked && ids.length < 3) ids.push(box.value);
    else if (box.checked) alert('Може да споредиш најмногу три теми.');
    update();
});
if (bar) bar.querySelector('button').onclick = () => {
    ids = [];
    update();
};
const remove = [...document.querySelectorAll('[data-remove]')];
if (remove.length) ids = remove.map(b => b.dataset.remove);
remove.forEach(button => button.onclick = () => {
    ids = ids.filter(id => id !== button.dataset.remove);
    update();
    location.href = '/topics/compare?ids=' + ids.join(',');
});
update();
window.onpageshow = () => {
    ids = selection();
    update();
};
