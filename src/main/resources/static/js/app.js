// App shell: auth check, sidebar, theme, hash router.
import { api } from './api.js';
import { html, render, $, $$, setCurrency, loading, toast, destroyCharts, todayYmd } from './ui.js';

const NAV = [
  { id: 'day', hash: '#/', icon: '🌸', label: 'My Day' },
  { id: 'tasks', hash: '#/tasks', icon: '📝', label: 'Tasks' },
  { id: 'habits', hash: '#/habits', icon: '🌱', label: 'Habits' },
  { id: 'finance', hash: '#/finance', icon: '💸', label: 'Expenses & Income' },
  { id: 'budget', hash: '#/budget', icon: '🐷', label: 'Budget & Savings' },
  { id: 'goals', hash: '#/goals', icon: '🎯', label: 'Goals' },
  { id: 'calendar', hash: '#/calendar', icon: '🗓️', label: 'Calendar' },
  { id: 'notes', hash: '#/notes', icon: '📓', label: 'Notes & Journal' },
  { id: 'analytics', hash: '#/analytics', icon: '📊', label: 'Analytics' },
  { id: 'settings', hash: '#/settings', icon: '⚙️', label: 'Settings' },
];
const TITLES = Object.fromEntries(NAV.map(n => [n.id, n.label]));

export const session = { user: null };
let navToken = 0;

export function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme === 'dark' ? 'dark' : 'light');
  try { localStorage.setItem('lifegrid.theme', theme); } catch (e) { /* ignore */ }
  const btn = $('#themeBtn');
  if (btn) btn.textContent = theme === 'dark' ? '☀️ Light mode' : '🌙 Dark mode';
}

export function applyUser(user) {
  session.user = user;
  setCurrency(user.currency);
  applyTheme(user.theme);
  $('#userName').textContent = user.name;
  $('#userEmail').textContent = user.email;
  $('#avatar').textContent = user.name.trim().charAt(0).toUpperCase();
}

function parseRoute() {
  const hash = location.hash.replace(/^#\/?/, '');
  const [first, ...rest] = hash.split('/').filter(Boolean);
  if (!first) return { page: 'day', params: { date: todayYmd() } };
  if (first === 'day') return { page: 'day', params: { date: /^\d{4}-\d{2}-\d{2}$/.test(rest[0] || '') ? rest[0] : todayYmd() } };
  if (TITLES[first]) return { page: first, params: {} };
  return { page: 'day', params: { date: todayYmd() } };
}

const PAGE_FILES = { day: 'myday', tasks: 'tasks', habits: 'habits', finance: 'finance', budget: 'budget', goals: 'goals',
  calendar: 'calendar', notes: 'notes', analytics: 'analytics', settings: 'settings' };

async function route() {
  const token = ++navToken;
  const { page, params } = parseRoute();
  $$('#nav a').forEach(a => a.classList.toggle('active', a.dataset.id === page));
  document.title = `LifeGrid — ${TITLES[page]}`;
  closeMenu();
  destroyCharts();
  // A fresh container per navigation drops every listener the previous page attached.
  let main = $('#main');
  const fresh = main.cloneNode(false);
  main.replaceWith(fresh);
  main = fresh;
  render(main, loading());
  try {
    const mod = await import(`./pages/${PAGE_FILES[page]}.js`);
    if (token !== navToken) return;
    main.innerHTML = '';
    await mod.mount(main, params);
    window.scrollTo(0, 0);
  } catch (err) {
    if (token !== navToken) return;
    render(main, html`<div class="card"><div class="empty"><div class="sticker">🙈</div><h3>This page could not load</h3>
      <p>${err.message || 'Unexpected error'}</p><button class="btn" id="retry">Try again</button></div></div>`);
    $('#retry').addEventListener('click', route);
  }
}

function buildNav() {
  render($('#nav'), html`${NAV.map(n => html`<a href="${n.hash}" data-id="${n.id}"><span class="ico">${n.icon}</span>${n.label}</a>`)}`);
}

function closeMenu() {
  $('#sidebar').classList.remove('open');
  const scrim = $('.scrim');
  if (scrim) scrim.remove();
}

function wireShell() {
  $('#menuBtn').addEventListener('click', () => {
    $('#sidebar').classList.add('open');
    if (!$('.scrim')) {
      const s = document.createElement('div');
      s.className = 'scrim';
      s.addEventListener('click', closeMenu);
      document.body.appendChild(s);
    }
  });
  $('#themeBtn').addEventListener('click', async () => {
    const next = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
    applyTheme(next);
    try { applyUser(await api.put('/api/settings/preferences', { theme: next })); route(); }
    catch (err) { toast(err.message, 'error'); }
  });
  $('#logoutBtn').addEventListener('click', async () => {
    try { await api.post('/api/auth/logout'); } finally { window.location.href = '/login.html'; }
  });
  window.addEventListener('hashchange', route);
}

(async function boot() {
  try {
    applyUser(await api.get('/api/auth/me'));
  } catch (err) {
    window.location.href = '/login.html';
    return;
  }
  buildNav();
  wireShell();
  route();
})();
