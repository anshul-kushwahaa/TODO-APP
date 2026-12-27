'use strict';

/* =====================================================================
   TaskFlow frontend – vanilla JS, no build step.
   Sections: config · icons · helpers · http · toasts · theme · auth ·
             navigation · data loading · dashboard · task list ·
             task dialog · keyboard shortcuts · boot
   ===================================================================== */

const API = ['localhost', '127.0.0.1'].includes(location.hostname) ? 'http://localhost:8080' : '';
const PAGE_SIZE = 8;
const $ = (id) => document.getElementById(id);

const state = {
    token: localStorage.getItem('token'),
    username: localStorage.getItem('username'),
    authMode: 'login',
    view: 'dashboard',          // dashboard | all | today | upcoming | overdue | completed | cat:<name>
    page: 0,
    seq: 0,                     // guards against out-of-order responses
    stats: null,
    categories: [],
    editing: null,              // todo being edited, or null for "new"
};

/* ---------------- icons (24x24 Material-style paths) ---------------- */

const ICONS = {
    dashboard: 'M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z',
    list: 'M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7 7v2h14V7H7z',
    today: 'M19 3h-1V1h-2v2H8V1H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm0 16H5V9h14v10zM7 11h5v5H7z',
    upcoming: 'M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z',
    overdue: 'M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z',
    done: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm-2 15l-5-5 1.4-1.4L10 14.2l7.6-7.6L19 8l-9 9z',
    check: 'M9 16.2L4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4z',
    tag: 'M21.4 11.6l-9-9A2 2 0 0 0 11 2H4a2 2 0 0 0-2 2v7c0 .5.2 1 .6 1.4l9 9a2 2 0 0 0 2.8 0l7-7a2 2 0 0 0 0-2.8zM6.5 8a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z',
    plus: 'M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z',
    search: 'M15.5 14h-.79l-.28-.27A6.471 6.471 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z',
    edit: 'M3 17.25V21h3.75L17.8 9.94l-3.75-3.75L3 17.25zM20.7 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z',
    trash: 'M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z',
    menu: 'M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z',
    theme: 'M12 3a9 9 0 1 0 9 9 7 7 0 0 1-9-9z',
    logout: 'M17 7l-1.4 1.4L18.2 11H8v2h10.2l-2.6 2.6L17 17l5-5-5-5zM4 5h8V3H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h8v-2H4V5z',
    close: 'M19 6.4L17.6 5 12 10.6 6.4 5 5 6.4 10.6 12 5 17.6 6.4 19 12 13.4 17.6 19 19 17.6 13.4 12z',
    calendar: 'M19 3h-1V1h-2v2H8V1H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm0 16H5V8h14v11z',
    sun: 'M12 7a5 5 0 1 0 0 10 5 5 0 0 0 0-10zM2 13h2v-2H2v2zm18 0h2v-2h-2v2zM11 2v2h2V2h-2zm0 18v2h2v-2h-2zM5.99 4.58L4.58 5.99l1.41 1.42 1.42-1.42-1.42-1.41zm12.02 12.01l-1.41 1.42 1.41 1.41 1.42-1.41-1.42-1.42zM18.01 7.41l1.41-1.42-1.41-1.41-1.42 1.41 1.42 1.42zM5.99 19.42l1.42-1.41-1.42-1.42-1.41 1.42 1.41 1.41z',
    flag: 'M14.4 6L14 4H5v17h2v-7h5.6l.4 2h7V6z',
};

function icon(name) {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('viewBox', '0 0 24 24');
    svg.setAttribute('class', 'icon');
    svg.setAttribute('aria-hidden', 'true');
    const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
    path.setAttribute('d', ICONS[name]);
    svg.appendChild(path);
    return svg;
}

/* ---------------- helpers ---------------- */

/** Tiny hyperscript helper. Children may be nodes, strings or null. Text is never parsed as HTML. */
function el(tag, props = {}, ...children) {
    const node = document.createElement(tag);
    for (const [k, v] of Object.entries(props)) {
        if (v == null) continue;
        if (k === 'class') node.className = v;
        else if (k.startsWith('on')) node.addEventListener(k.slice(2), v);
        else if (k.startsWith('aria-') || k.startsWith('data-') || k === 'role') node.setAttribute(k, v);
        else node[k] = v;
    }
    node.append(...children.filter((c) => c != null && c !== false));
    return node;
}

function svgEl(tag, attrs = {}, text) {
    const n = document.createElementNS('http://www.w3.org/2000/svg', tag);
    for (const [k, v] of Object.entries(attrs)) n.setAttribute(k, v);
    if (text != null) n.textContent = text;
    return n;
}

const pad = (n) => String(n).padStart(2, '0');
const toISO = (d) => d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
const addDays = (d, n) => { const x = new Date(d); x.setDate(x.getDate() + n); return x; };
const parseISO = (iso) => new Date(iso + 'T00:00:00');
const cap = (s) => s.charAt(0) + s.slice(1).toLowerCase();
const plural = (n, word) => n + ' ' + word + (n === 1 ? '' : 's');
const fmtShort = (iso) => parseISO(iso).toLocaleDateString(undefined, { day: 'numeric', month: 'short' });

function dueLabel(t) {
    const today = toISO(new Date());
    if (t.completed) return { text: fmtShort(t.dueDate), cls: '' };
    if (t.dueDate === today) return { text: 'Today', cls: 'today' };
    if (t.dueDate === toISO(addDays(new Date(), 1))) return { text: 'Tomorrow', cls: '' };
    if (t.overdue) return { text: 'Overdue · ' + fmtShort(t.dueDate), cls: 'overdue' };
    return { text: fmtShort(t.dueDate), cls: '' };
}

function debounce(fn, ms) {
    let t;
    return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); };
}

function setIcon(target, name) { target.replaceChildren(icon(name)); }

/* ---------------- http ---------------- */

class ApiError extends Error {
    constructor(status, message) { super(message); this.status = status; }
}

async function api(path, { method = 'GET', body } = {}) {
    const headers = { 'Content-Type': 'application/json' };
    if (state.token) headers.Authorization = 'Bearer ' + state.token;
    let res;
    try {
        res = await fetch(API + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
    } catch {
        throw new ApiError(0, 'Cannot reach the server. Is the backend running on port 8080?');
    }
    if (res.status === 401 && state.token) {
        logout('Your session has expired. Please log in again.');
        throw new ApiError(401, 'Session expired');
    }
    if (!res.ok) {
        let detail = 'Request failed (' + res.status + ')';
        try { detail = (await res.json()).detail || detail; } catch { /* no body */ }
        throw new ApiError(res.status, detail);
    }
    return res.status === 204 ? null : res.json();
}

function fail(err) {
    if (err.status !== 401) toast(err.message, { type: 'error' });
}

/* ---------------- toasts ---------------- */

function toast(message, { type = '', action = null, ms = 5000 } = {}) {
    const node = el('div', { class: 'toast ' + type, role: 'status' }, el('span', {}, message));
    const close = () => node.remove();
    if (action) {
        node.append(el('button', { type: 'button', onclick: () => { close(); action.run(); } }, action.label));
    }
    $('toasts').append(node);
    setTimeout(close, ms);
}

/* ---------------- theme ---------------- */

function applyTheme(t) {
    document.documentElement.dataset.theme = t;
    localStorage.setItem('theme', t);
    // show the icon of the mode you would switch TO
    document.querySelectorAll('.theme-toggle').forEach((b) => setIcon(b, t === 'dark' ? 'sun' : 'theme'));
}
const toggleTheme = () => applyTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark');
document.querySelectorAll('.theme-toggle').forEach((b) => b.addEventListener('click', toggleTheme));

/* ---------------- auth ---------------- */

function setAuthMode(mode) {
    state.authMode = mode;
    const login = mode === 'login';
    $('tab-login').classList.toggle('active', login);
    $('tab-register').classList.toggle('active', !login);
    $('auth-title').textContent = login ? 'Welcome back' : 'Create your account';
    $('auth-sub').textContent = login ? 'Log in to continue to your tasks.' : 'It takes less than a minute. Free forever.';
    $('auth-submit').textContent = login ? 'Log in' : 'Create account';
    $('auth-password').autocomplete = login ? 'current-password' : 'new-password';
    $('auth-message').textContent = '';
}
$('tab-login').addEventListener('click', () => setAuthMode('login'));
$('tab-register').addEventListener('click', () => setAuthMode('register'));

$('pw-toggle').addEventListener('click', () => {
    const input = $('auth-password');
    const show = input.type === 'password';
    input.type = show ? 'text' : 'password';
    $('pw-toggle').textContent = show ? 'Hide' : 'Show';
    $('pw-toggle').setAttribute('aria-label', show ? 'Hide password' : 'Show password');
});

$('auth-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = $('auth-submit');
    const label = btn.textContent;
    btn.disabled = true;
    btn.textContent = 'Please wait…';
    try {
        const res = await api('/api/auth/' + state.authMode, {
            method: 'POST',
            body: { username: $('auth-username').value.trim(), password: $('auth-password').value },
        });
        state.token = res.token;
        state.username = res.username;
        localStorage.setItem('token', res.token);
        localStorage.setItem('username', res.username);
        $('auth-password').value = '';
        enterApp(state.authMode === 'register');
    } catch (err) {
        $('auth-message').textContent = err.message;
    } finally {
        btn.disabled = false;
        btn.textContent = label;
    }
});

function logout(message) {
    state.token = state.username = null;
    state.seq++;
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    document.body.classList.remove('nav-open');
    $('app-view').hidden = true;
    $('auth-view').hidden = false;
    $('auth-message').textContent = message || '';
}
$('logout').addEventListener('click', () => logout());

function enterApp(isNewUser) {
    $('auth-view').hidden = true;
    $('app-view').hidden = false;
    $('whoami').textContent = state.username;
    $('avatar').textContent = state.username.charAt(0);
    $('search').value = '';
    state.view = 'dashboard';
    state.page = 0;
    buildNav();
    render();
    if (isNewUser) toast('Welcome to TaskFlow, ' + state.username + '! 🎉 Add your first task to get started.', { type: 'success', ms: 7000 });
}

/* ---------------- navigation ---------------- */

const VIEWS = [
    { id: 'dashboard', title: 'Dashboard', icon: 'dashboard' },
    { id: 'all', title: 'All tasks', icon: 'list', count: (s) => s.open },
    { id: 'today', title: 'Today', icon: 'today', count: (s) => s.dueToday },
    { id: 'upcoming', title: 'Upcoming', icon: 'upcoming', count: (s) => s.upcoming },
    { id: 'overdue', title: 'Overdue', icon: 'overdue', count: (s) => s.overdue, alert: true },
    { id: 'completed', title: 'Completed', icon: 'done', count: (s) => s.completed },
];

function navItem(id, iconName, label, count, alert) {
    const item = el('button', { class: 'nav-item' + (state.view === id ? ' active' : ''), type: 'button',
            'data-view': id, onclick: () => goto(id), 'aria-current': state.view === id ? 'page' : null },
        icon(iconName), el('span', { class: 'label' }, label));
    if (count != null) item.append(el('span', { class: 'count' + (alert && count > 0 ? ' alert' : '') }, String(count)));
    return item;
}

function buildNav() {
    const s = state.stats;
    $('nav').replaceChildren(...VIEWS.map((v) => navItem(v.id, v.icon, v.title, s && v.count ? v.count(s) : null, v.alert)));

    const cats = state.categories;
    $('cat-nav').replaceChildren(...(cats.length
        ? cats.map((c) => navItem('cat:' + c, 'tag', c, null))
        : [el('div', { class: 'nav-empty' }, 'Categories you create show up here.')]));
    $('categories').replaceChildren(...cats.map((c) => el('option', { value: c })));
}

function viewTitle() {
    if (state.view.startsWith('cat:')) return '#' + state.view.slice(4);
    return VIEWS.find((v) => v.id === state.view).title;
}

function goto(view) {
    state.view = view;
    state.page = 0;
    $('search').value = '';
    document.body.classList.remove('nav-open');
    buildNav();
    render();
}

$('menu').addEventListener('click', () => document.body.classList.add('nav-open'));
$('scrim').addEventListener('click', () => document.body.classList.remove('nav-open'));
$('see-all').addEventListener('click', () => goto('all'));

/* ---------------- data loading ---------------- */

function listParams() {
    const p = new URLSearchParams({ page: state.page, size: PAGE_SIZE });
    const [sortBy, dir] = $('f-sort').value.split(',');
    p.set('sortBy', sortBy);
    p.set('dir', dir);
    const now = new Date();
    switch (state.view) {
        case 'today': p.set('completed', 'false'); p.set('dueFrom', toISO(now)); p.set('dueTo', toISO(now)); break;
        case 'upcoming': p.set('completed', 'false'); p.set('dueFrom', toISO(addDays(now, 1))); p.set('dueTo', toISO(addDays(now, 7))); break;
        case 'overdue': p.set('overdue', 'true'); break;
        case 'completed': p.set('completed', 'true'); break;
        case 'all': break;
        default: if (state.view.startsWith('cat:')) p.set('category', state.view.slice(4));
    }
    if ($('f-priority').value) p.set('priority', $('f-priority').value);
    if ($('search').value.trim()) p.set('q', $('search').value.trim());
    return p.toString();
}

async function loadShared() {
    const [stats, cats] = await Promise.all([api('/api/todos/stats'), api('/api/todos/categories')]);
    state.stats = stats;
    state.categories = cats;
    buildNav();
}

/** Re-renders the current view with fresh data. */
async function render() {
    const my = ++state.seq;
    const dashboard = state.view === 'dashboard';
    $('view-title').textContent = viewTitle();
    $('view-dashboard').hidden = !dashboard;
    $('view-tasks').hidden = dashboard;
    $('clear-done').hidden = state.view !== 'completed';
    $('quick-add').hidden = state.view === 'completed' || state.view === 'overdue';

    try {
        if (dashboard) {
            const [, activity, next] = await Promise.all([
                loadShared(),
                api('/api/todos/activity?days=7'),
                api('/api/todos?completed=false&dueFrom=2000-01-01&sortBy=dueDate&dir=asc&size=5'),
            ]);
            if (my !== state.seq) return;
            renderDashboard(activity, next.items);
        } else {
            if ($('list').children.length === 0) $('list').replaceChildren(...[1, 2, 3].map(() => el('li', { class: 'skeleton' })));
            const [, page] = await Promise.all([loadShared(), api('/api/todos?' + listParams())]);
            if (my !== state.seq) return;
            if (page.items.length === 0 && state.page > 0) { state.page = Math.max(page.totalPages - 1, 0); return render(); }
            renderTasks(page);
        }
    } catch (err) {
        if (my === state.seq) fail(err);
    }
}

/* ---------------- dashboard ---------------- */

function greeting() {
    const h = new Date().getHours();
    return (h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening') + ', ' + state.username + ' 👋';
}

function statCard(view, iconName, tone, value, label) {
    return el('button', { class: 'stat-card', type: 'button', onclick: () => goto(view) },
        el('span', { class: 'stat-ico ' + tone }, icon(iconName)),
        el('span', {}, el('b', {}, String(value)), el('span', { class: 'l' }, label)));
}

function renderDashboard(activity, upNext) {
    const s = state.stats;
    $('greeting').textContent = greeting();
    $('subgreeting').textContent = new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long' }) +
        (s.total === 0 ? ' · Nothing here yet. Create your first task!'
            : ' · ' + (s.dueToday ? plural(s.dueToday, 'task') + ' due today' : 'Nothing due today') +
              (s.overdue ? ', ' + s.overdue + ' overdue' : ''));

    $('stat-cards').replaceChildren(
        statCard('all', 'list', 'blue', s.open, 'Open tasks'),
        statCard('today', 'today', 'amber', s.dueToday, 'Due today'),
        statCard('overdue', 'overdue', 'red', s.overdue, 'Overdue'),
        statCard('completed', 'done', 'green', s.completed, 'Completed'));

    renderDonut(s.completionRate, s.completed, s.total);
    renderActivity(activity);
    renderPriorityBars(s);

    $('upnext').replaceChildren(...(upNext.length
        ? upNext.map(renderItem)
        : [emptyState('🎯', 'You’re all caught up', 'No open tasks with a due date. Enjoy the calm, or add something new.')]));
}

function renderDonut(rate, done, total) {
    const R = 52, C = 2 * Math.PI * R;
    const svg = svgEl('svg', { viewBox: '0 0 130 130', role: 'img', 'aria-label': rate + ' percent complete' });
    svg.append(
        svgEl('circle', { cx: 65, cy: 65, r: R, fill: 'none', stroke: 'var(--surface-2)', 'stroke-width': 13 }),
        svgEl('circle', { cx: 65, cy: 65, r: R, fill: 'none', stroke: 'var(--primary)', 'stroke-width': 13, 'stroke-linecap': 'round',
            'stroke-dasharray': (C * rate / 100) + ' ' + C, transform: 'rotate(-90 65 65)' }));
    $('donut').replaceChildren(svg,
        el('div', { class: 'donut-text' }, el('b', {}, rate + '%'), el('span', {}, done + ' of ' + total + ' done')));
}

function renderActivity(days) {
    const W = 460, H = 200, L = 30, B = 26, T = 10;
    const maxVal = Math.max(2, ...days.map((d) => Math.max(d.created, d.completed)));
    const top = maxVal % 2 ? maxVal + 1 : maxVal;
    const plotH = H - B - T, slot = (W - L) / days.length, bw = Math.min(16, slot / 3);
    const y = (v) => T + plotH - (v / top) * plotH;

    const svg = svgEl('svg', { viewBox: '0 0 ' + W + ' ' + H, class: 'chart', role: 'img', 'aria-label': 'Tasks created and completed over the last 7 days' });
    for (const tick of [0, top / 2, top]) {
        svg.append(svgEl('line', { x1: L, x2: W, y1: y(tick), y2: y(tick), class: 'grid-line' }),
            svgEl('text', { x: L - 6, y: y(tick) + 4, 'text-anchor': 'end' }, String(tick)));
    }
    days.forEach((d, i) => {
        const cx = L + slot * i + slot / 2;
        const bar = (x, v, color, label) => {
            const h = v ? Math.max((v / top) * plotH, 2) : 0;
            const r = svgEl('rect', { x, y: T + plotH - h, width: bw, height: h, rx: 3, fill: color });
            r.append(svgEl('title', {}, label + ': ' + v));
            return r;
        };
        svg.append(bar(cx - bw - 1, d.created, 'var(--primary)', 'Created'), bar(cx + 1, d.completed, 'var(--ok)', 'Completed'),
            svgEl('text', { x: cx, y: H - 8, 'text-anchor': 'middle' }, parseISO(d.date).toLocaleDateString(undefined, { weekday: 'short' })));
    });
    $('activity').replaceChildren(svg, el('div', { class: 'legend' },
        el('span', {}, el('i', { style: 'background:var(--primary)' }), 'Created'),
        el('span', {}, el('i', { style: 'background:var(--ok)' }), 'Completed')));
}

function renderPriorityBars(s) {
    const rows = [['High', s.highPriorityOpen, 'var(--high)'], ['Medium', s.mediumPriorityOpen, 'var(--medium)'], ['Low', s.lowPriorityOpen, 'var(--low)']];
    const max = Math.max(1, ...rows.map((r) => r[1]));
    $('priority-bars').replaceChildren(...rows.map(([name, n, color]) =>
        el('div', { class: 'pbar' },
            el('div', { class: 'pbar-head' }, el('span', {}, name), el('b', {}, String(n))),
            el('div', { class: 'pbar-track' }, el('div', { class: 'pbar-fill', style: 'width:' + (n / max * 100) + '%;background:' + color })))));
}

/* ---------------- task list ---------------- */

function emptyState(emoji, title, text) {
    return el('li', { class: 'empty' }, el('span', { class: 'big' }, emoji), el('b', {}, title), text);
}

const EMPTY = {
    all: ['📝', 'No tasks found', 'Add your first task above to get started.'],
    today: ['☀️', 'Nothing due today', 'Enjoy your day, or add a task due today.'],
    upcoming: ['🗓️', 'Nothing coming up', 'No open tasks due in the next 7 days.'],
    overdue: ['🎉', 'Nothing overdue', 'You’re right on schedule.'],
    completed: ['✅', 'No completed tasks yet', 'Finished tasks will show up here.'],
};

function renderTasks(page) {
    const searching = $('search').value.trim() || $('f-priority').value;
    $('result-count').textContent = plural(page.totalItems, 'task');
    if (page.items.length === 0) {
        const [e, t, d] = searching ? ['🔍', 'No matching tasks', 'Try a different search or clear the filters.'] : (EMPTY[state.view] || EMPTY.all);
        $('list').replaceChildren(emptyState(e, t, d));
    } else {
        $('list').replaceChildren(...page.items.map(renderItem));
    }
    $('pager').replaceChildren(...(page.totalPages > 1 ? [
        el('button', { type: 'button', disabled: page.page === 0, onclick: () => { state.page--; render(); } }, '← Previous'),
        el('span', {}, 'Page ' + (page.page + 1) + ' of ' + page.totalPages),
        el('button', { type: 'button', disabled: page.page >= page.totalPages - 1, onclick: () => { state.page++; render(); } }, 'Next →'),
    ] : []));
}

function renderItem(t) {
    const badges = el('div', { class: 'badges' }, el('span', { class: 'badge ' + t.priority }, icon('flag'), cap(t.priority)));
    if (t.dueDate) {
        const due = dueLabel(t);
        badges.append(el('span', { class: 'badge ' + due.cls }, icon('calendar'), due.text));
    }
    if (t.category) badges.append(el('span', { class: 'badge' }, icon('tag'), t.category));

    return el('li', { class: 'item p-' + t.priority + (t.completed ? ' done' : '') },
        el('button', { class: 'check', type: 'button', role: 'checkbox', 'aria-checked': String(t.completed),
            'aria-label': (t.completed ? 'Mark as not done: ' : 'Mark as done: ') + t.title,
            onclick: () => mutate(() => api('/api/todos/' + t.id, { method: 'PATCH', body: { completed: !t.completed } })) },
            icon('check')),
        el('div', { class: 'item-body' },
            el('button', { class: 'item-title', type: 'button', onclick: () => openTask(t) }, t.title),
            t.description ? el('div', { class: 'item-desc' }, t.description) : null,
            badges),
        el('div', { class: 'item-actions' },
            el('button', { class: 'icon-btn', type: 'button', title: 'Edit', 'aria-label': 'Edit ' + t.title, onclick: () => openTask(t) }, icon('edit')),
            el('button', { class: 'icon-btn del', type: 'button', title: 'Delete', 'aria-label': 'Delete ' + t.title, onclick: () => removeTask(t) }, icon('trash'))));
}

async function mutate(action) {
    try { await action(); await render(); return true; } catch (err) { fail(err); return false; }
}

function taskPayload(t) {
    return { title: t.title, description: t.description, completed: t.completed, priority: t.priority, dueDate: t.dueDate, category: t.category };
}

async function removeTask(t) {
    const ok = await mutate(() => api('/api/todos/' + t.id, { method: 'DELETE' }));
    if (ok) toast('Task deleted', { action: { label: 'Undo', run: () => mutate(() => api('/api/todos', { method: 'POST', body: taskPayload(t) })) } });
}

$('clear-done').addEventListener('click', async () => {
    const n = state.stats ? state.stats.completed : 0;
    if (!n || !confirm('Permanently delete ' + plural(n, 'completed task') + '?')) return;
    const ok = await mutate(() => api('/api/todos/completed', { method: 'DELETE' }));
    if (ok) toast('Cleared completed tasks', { type: 'success' });
});

/* filters */
const reload = () => { state.page = 0; render(); };
$('f-priority').addEventListener('change', reload);
$('f-sort').addEventListener('change', reload);
$('search').addEventListener('input', debounce(() => {
    if (state.view === 'dashboard') { state.view = 'all'; buildNav(); }
    reload();
}, 300));

/* quick add – inherits context from the current view */
$('quick-add').addEventListener('submit', async (e) => {
    e.preventDefault();
    const title = $('qa-title').value.trim();
    if (!title) return;
    const body = { title, priority: $('qa-priority').value, dueDate: $('qa-due').value || null, category: null };
    if (state.view === 'today' && !body.dueDate) body.dueDate = toISO(new Date());
    if (state.view.startsWith('cat:')) body.category = state.view.slice(4);
    if (await mutate(() => api('/api/todos', { method: 'POST', body }))) {
        $('qa-title').value = '';
        $('qa-due').value = '';
    }
    $('qa-title').focus();
});

/* ---------------- task dialog (create / edit) ---------------- */

function openTask(t) {
    state.editing = t || null;
    $('task-dlg-title').textContent = t ? 'Edit task' : 'New task';
    $('t-save').textContent = t ? 'Save changes' : 'Create task';
    $('t-delete').hidden = !t;
    $('task-message').textContent = '';
    $('t-title').value = t ? t.title : '';
    $('t-desc').value = t && t.description ? t.description : '';
    $('t-priority').value = t ? t.priority : 'MEDIUM';
    $('t-due').value = t && t.dueDate ? t.dueDate : (state.view === 'today' ? toISO(new Date()) : '');
    $('t-category').value = t ? (t.category || '') : (state.view.startsWith('cat:') ? state.view.slice(4) : '');
    document.body.classList.remove('nav-open');
    $('task-dialog').showModal();
    $('t-title').focus();
}

const closeTask = () => $('task-dialog').close();
$('t-cancel').addEventListener('click', closeTask);
$('t-close').addEventListener('click', closeTask);
$('task-dialog').addEventListener('click', (e) => { if (e.target === $('task-dialog')) closeTask(); });
$('t-delete').addEventListener('click', async () => { const t = state.editing; closeTask(); await removeTask(t); });
$('side-new').addEventListener('click', () => openTask(null));
$('top-new').addEventListener('click', () => openTask(null));

$('task-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const editing = state.editing;
    const body = {
        title: $('t-title').value,
        description: $('t-desc').value || null,
        completed: editing ? editing.completed : false,
        priority: $('t-priority').value,
        dueDate: $('t-due').value || null,
        category: $('t-category').value || null,
    };
    const btn = $('t-save');
    btn.disabled = true;
    try {
        if (editing) await api('/api/todos/' + editing.id, { method: 'PUT', body });
        else await api('/api/todos', { method: 'POST', body });
        closeTask();
        toast(editing ? 'Task updated' : 'Task created', { type: 'success', ms: 2500 });
        await render();
    } catch (err) {
        if (err.status !== 401) $('task-message').textContent = err.message;
    } finally {
        btn.disabled = false;
    }
});

/* ---------------- keyboard shortcuts ---------------- */

document.addEventListener('keydown', (e) => {
    if (e.ctrlKey || e.metaKey || e.altKey || $('app-view').hidden || $('task-dialog').open) return;
    const typing = /^(INPUT|TEXTAREA|SELECT)$/.test(document.activeElement.tagName);
    if (e.key === 'Escape') { document.body.classList.remove('nav-open'); if (typing) document.activeElement.blur(); return; }
    if (typing) return;
    if (e.key === 'n') { e.preventDefault(); openTask(null); }
    else if (e.key === '/') { e.preventDefault(); $('search').focus(); }
    else if (e.key === 't') toggleTheme();
});

/* ---------------- boot ---------------- */

applyTheme(localStorage.getItem('theme') || (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'));
setIcon($('logout'), 'logout');
setIcon($('menu'), 'menu');
setIcon($('t-close'), 'close');
setIcon($('search-icon'), 'search');
for (const id of ['side-new', 'top-new']) $(id).replaceChildren(icon('plus'), el('span', {}, 'New task'));

if (state.token) enterApp(false);
