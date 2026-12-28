(() => {
    const one = (s, root = document) => root.querySelector(s),
        all = (s, root = document) => [...root.querySelectorAll(s)];
    for (const box of all('.tools')) {
        const search = one('[data-search]', box), none = one('[name=none]', box), options = all('[name=tech]', box);

        function refresh(e) {
            if (e?.target === none && none?.checked) options.forEach(x => x.checked = false);
            if (e?.target.name === 'tech' && none) none.checked = false;
            options.forEach(x => x.parentNode.hidden = !x.checked && !x.value.toLowerCase().includes(search.value.trim().toLowerCase()));
            all('.toolgroup', box).forEach(g => g.hidden = !one('label:not([hidden])', g));
            one('[data-count]', box).textContent = 'Избрани · ' + options.filter(x => x.checked).length;
        }

        box.addEventListener('input', refresh);
        refresh();
    }
    const match = one('#match');
    if (match) {
        let i = 0;
        const steps = all('section', match), error = one('[role=alert]', match), next = one('#next'),
            prev = one('#prev');

        function show(index) {
            i = index;
            error.textContent = '';
            steps.forEach((s, j) => s.hidden = j !== i);
            one('#counter').textContent = i === 5 ? 'Преглед' : 'Чекор ' + (i + 1) + ' од 5';
            one('progress', match).value = Math.min(5, i + 1);
            prev.hidden = !i;
            next.hidden = i === 5;
            one('#finish').hidden = i !== 5;
            if (i === 5) {
                const answers = one('#answers');
                answers.replaceChildren();
                steps.slice(0, 5).forEach((s, j) => {
                    const row = document.createElement('div'), edit = document.createElement('button');
                    row.className = 'answer';
                    row.textContent = all(':checked', s).map(x => (one('b', x.parentNode) || x.parentNode).textContent.trim()).join(', ');
                    edit.type = 'button';
                    edit.textContent = 'Измени';
                    edit.onclick = () => show(j);
                    row.append(edit);
                    answers.append(row);
                });
            }
            if (index !== 0 || window.scrollY > 200) match.scrollIntoView({block: 'start'});
        }

        next.onclick = () => {
            const count = all(':checked', steps[i]).length;
            if (!count || (!i && count > 3)) {
                error.textContent = i ? 'Избери одговор за да продолжиш.' : 'Избери од една до три области.';
                return;
            }
            show(i + 1);
        };
        prev.onclick = () => show(i - 1);
        match.onsubmit = e => {
            if (i !== 5) {
                e.preventDefault();
                next.click();
            }
        };
        show(0);
    }
    const search = one('#mentorSearch');
    if (search) search.addEventListener('input', () => {
        const query = search.value.trim().toLowerCase();
        for (const person of all('#draft .person')) {
            const selected = one('input:checked', person);
            person.hidden = !selected && !person.textContent.toLowerCase().includes(query);
        }
    });
})();

document.querySelectorAll('[data-email]').forEach(button => {
    button.addEventListener('click', async () => {
        try {
            await navigator.clipboard.writeText(button.dataset.email);
            button.textContent = 'Копирано';
        } catch {
            button.textContent = 'Означи ја адресата за копирање';
        }
    });
});

const mentorSelectionForm = document.querySelector('#mentor-selection-form');
if (mentorSelectionForm) {
    const displayedName = document.querySelector('#selected-mentor-name');
    const filterValue = document.querySelector('#mentor-filter-value');
    const carried = document.querySelector('#mentor-carried');
    const updateMentorSelection = () => {
        const selected = mentorSelectionForm.querySelector('.mentor-picker-radio:checked');
        if (!selected) return;
        carried.disabled = true;
        filterValue.disabled = false;
        filterValue.value = selected.value;
        displayedName.textContent = selected.dataset.name;

        // Keep the choice on the current URL and in links to subsequent pages.
        const current = new URL(window.location.href);
        current.searchParams.set('mentor', selected.value);
        if (!current.searchParams.has('page')) {
            current.searchParams.set('page', mentorSelectionForm.dataset.page);
        }
        window.history.replaceState(window.history.state, '', current);
        for (const link of mentorSelectionForm.querySelectorAll('.mentor-page-link')) {
            const destination = new URL(link.href);
            destination.searchParams.set('mentor', selected.value);
            link.href = destination;
        }
    };
    mentorSelectionForm.addEventListener('change', (event) => {
        if (event.target.matches('.mentor-picker-radio')) updateMentorSelection();
    });
    window.addEventListener('pageshow', updateMentorSelection);
}

document.querySelectorAll('[data-mentor-filter]').forEach((filter) => {
    const select = filter.form.elements.mentorId;
    filter.addEventListener('input', () => {
        const query = filter.value.trim().toLowerCase();
        for (const option of select.options) {
            option.hidden = !!option.value && !option.textContent.toLowerCase().includes(query);
        }
        if (select.selectedOptions[0]?.hidden) select.value = '';
    });
});
/* Latest submitted proposal - structured presentation */

(() => {
    const source = document.querySelector('.submitted-proposal');

    if (!source || source.dataset.kind !== 'TOPIC_APPLICATION') {
        return;
    }

    const normalize = value =>
        String(value ?? '').replace(/\r\n?/g, '\n');

    const raw = normalize(source.textContent);
    const motivation = normalize(source.dataset.motivation);
    const experience = normalize(source.dataset.experience);
    const note = normalize(source.dataset.note);

    const notice =
        'Ова не е официјална пријава на дипломска работа.';

    const suffix = [
        '',
        'Мотивација',
        motivation,
        'Предзнаења',
        experience,
        note,
        notice
    ].join('\n');

    // Preserve the original document if the format differs.
    if (!raw.endsWith(suffix)) {
        return;
    }

    const lines = raw.slice(0, -suffix.length).split('\n');

    if (
        lines.length < 3 ||
        !lines[0].startsWith('Апликација за објавена тема') ||
        !lines[2].startsWith('Ментор · ')
    ) {
        return;
    }

    function element(tag, className, text) {
        const node = document.createElement(tag);
        node.className = className;

        if (text !== undefined) {
            node.textContent = text;
        }

        return node;
    }

    const layout = element('div', 'submitted-layout');

    const header = element('div', 'submitted-header');

    header.append(
        element('span', 'submitted-type', lines[0]),
        element('h3', 'submitted-title', lines[1]),
        element('p', 'submitted-mentor', lines[2])
    );

    layout.append(header);

    const grid = element('div', 'submitted-grid');

    function addCard(title, content, extraClass = '') {
        if (!content.trim()) {
            return;
        }

        const card = element(
            'section',
            `submitted-card ${extraClass}`
        );

        card.append(
            element('h3', 'submitted-card-title', title),
            element('p', 'submitted-card-text', content)
        );

        grid.append(card);
    }

    const topicDetails = lines.slice(3);

    if (topicDetails.length === 5) {
        addCard('Опис на темата', topicDetails[0], 'full');
        addCard('Цел на темата', topicDetails[1]);
        addCard('Потребни предзнаења', topicDetails[2]);
        addCard('Технологии', topicDetails[3]);
        addCard('Очекуван резултат', topicDetails[4]);
    } else {
        addCard(
            'Информации за темата',
            topicDetails.join('\n'),
            'full'
        );
    }

    addCard('Мотивација', motivation, 'student-info');
    addCard('Предзнаења на студентот', experience, 'student-info');
    addCard('Дополнителен коментар', note, 'full student-note');

    layout.append(grid);
    layout.append(element('p', 'submitted-notice', notice));

    source.classList.add('is-structured');
    source.replaceChildren(layout);
})();
/* Custom proposal - structured presentation */

(() => {

    const source = document.querySelector('.submitted-proposal');

    if (!source || source.dataset.kind !== 'CUSTOM_PROPOSAL') {
        return;
    }

    const raw = source.textContent.replace(/\r\n?/g, '\n');

    const separator = raw.indexOf('\n\n');

    if (separator === -1) {
        return;
    }

    const metadata = raw.slice(0, separator).split('\n');

    if (
        metadata.length !== 3 ||
        !metadata[0].startsWith('Ментор · ') ||
        !metadata[1].startsWith('Извор · ') ||
        metadata[2] !== 'Неофицијален предлог'
    ) {
        return;
    }

    const headings = [
        'Предлог-наслов',
        'Академска област',
        'Тип на тема',
        'Краток опис',
        'Проблем',
        'Цели',
        'Предложено решение',
        'Методологија',
        'Технологии и ресурси',
        'Очекувани резултати',
        'Евалуација',
        'Времетраење',
        'Дополнителни белешки'
    ];

    const blocks = raw.slice(separator + 2).split('\n\n');

    const sections = [];
    let previousIndex = -1;

    for (const block of blocks) {

        const lineBreak = block.indexOf('\n');
        const heading = lineBreak === -1
            ? ''
            : block.slice(0, lineBreak);

        const index = headings.indexOf(heading);

        if (index > previousIndex && index !== -1) {

            sections.push({
                heading: heading,
                body: block.slice(lineBreak + 1)
            });

            previousIndex = index;

        } else if (sections.length > 0) {

            sections[sections.length - 1].body += '\n\n' + block;

        } else {
            return;
        }
    }

    if (
        sections.length === 0 ||
        sections[0].heading !== 'Предлог-наслов'
    ) {
        return;
    }

    function create(tag, className, text) {

        const node = document.createElement(tag);
        node.className = className;

        if (text !== undefined) {
            node.textContent = text;
        }

        return node;
    }

    const layout = create('div', 'submitted-layout');

    /* Main proposal header */

    const header = create('div', 'submitted-header');

    header.append(
        create('span', 'submitted-type', metadata[2]),
        create('h3', 'submitted-title', sections[0].body),
        create('p', 'submitted-mentor', metadata[0]),
        create('p', 'submitted-source', metadata[1])
    );

    layout.append(header);

    /* Proposal sections */

    const grid = create('div', 'submitted-grid');

    sections.slice(1).forEach(section => {

        let className = 'submitted-card';

        if (
            section.heading === 'Краток опис' ||
            section.heading === 'Дополнителни белешки'
        ) {
            className += ' full';
        }

        if (
            section.heading === 'Академска област' ||
            section.heading === 'Тип на тема'
        ) {
            className += ' student-info';
        }

        if (section.heading === 'Дополнителни белешки') {
            className += ' student-note';
        }

        const card = create('section', className);

        card.append(
            create('h3', 'submitted-card-title', section.heading),
            create('p', 'submitted-card-text', section.body)
        );

        grid.append(card);

    });

    layout.append(grid);

    source.classList.add('is-structured');
    source.replaceChildren(layout);

})();