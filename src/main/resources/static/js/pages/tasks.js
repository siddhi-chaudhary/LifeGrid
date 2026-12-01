// Task manager: filters, search, views (today / upcoming / overdue / all) and statistics.
import { api, qs } from '../api.js';
import { html, raw, render, ring, empty, loading, debounce, todayYmd, progress } from '../ui.js';
import { taskForm, taskRow, bindTaskActions, TASK_CATEGORIES } from '../forms.js';

const VIEWS = [['TODAY', "Today's tasks"], ['UPCOMING', 'Upcoming'], ['OVERDUE', 'Overdue'], ['ALL', 'All tasks']];

export async function mount(root) {
  const f = { view: 'TODAY', date: '', priority: '', status: '', category: '', q: '' };
  let tasks = [];

  render(root, html`<div class="page-head"><h1>📝 Tasks</h1><span class="sub">small steps, big days</span><button class="btn right" id="newTask">＋ New task</button></div>
    <div id="stats"></div>
    <div class="card">
      <div class="tabs" id="views"></div>
      <div class="filters">
        <input type="search" id="q" placeholder="Search tasks…" aria-label="Search tasks">
        <input type="date" id="date" title="Show a single date" aria-label="Filter by date">
        <select id="priority" aria-label="Priority"><option value="">Any priority</option><option value="HIGH">High</option><option value="MEDIUM">Medium</option><option value="LOW">Low</option></select>
        <select id="status" aria-label="Status"><option value="">Any status</option><option value="PENDING">Pending</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETED">Completed</option></select>
        <select id="category" aria-label="Category"><option value="">Any category</option>${TASK_CATEGORIES.map(c => html`<option>${c}</option>`)}</select>
        <button class="btn ghost sm" id="clear">Clear filters</button>
      </div>
      <div id="list">${loading('Loading tasks…')}</div>
    </div>`);

  const $ = s => root.querySelector(s);

  function renderViews() {
    render($('#views'), html`${VIEWS.map(([k, l]) => html`<button class="chip ${f.view === k ? 'active' : ''}" data-view="${k}">${l}</button>`)}`);
  }

  async function loadStats() {
    const s = await api.get('/api/tasks/stats' + qs({ today: todayYmd() }));
    render($('#stats'), html`<div class="grid-stats">
      <div class="stat tint-lavender"><div class="label">Completion</div><div class="row">${ring(s.completionPercent, 'sm')}<div class="note">${s.completed} of ${s.total} tasks</div></div></div>
      <div class="stat tint-sage"><div class="label">Completed</div><div class="value">${s.completed}</div></div>
      <div class="stat tint-peach"><div class="label">In progress</div><div class="value">${s.inProgress}</div></div>
      <div class="stat tint-yellow"><div class="label">Pending</div><div class="value">${s.pending}</div></div>
      <div class="stat tint-pink"><div class="label">Overdue</div><div class="value">${s.overdue}</div></div>
      <div class="stat"><div class="label">Today</div><div class="value">${s.todayCompleted}/${s.todayTotal}</div>${progress(s.todayTotal ? s.todayCompleted * 100 / s.todayTotal : 0, 'sage')}</div>
    </div>`);
  }

  async function loadList() {
    const list = $('#list');
    try {
      tasks = await api.get('/api/tasks' + qs({ view: f.view, date: f.date, priority: f.priority, status: f.status, category: f.category, q: f.q, today: todayYmd() }));
      if (!tasks.length) {
        const filtered = f.date || f.priority || f.status || f.category || f.q;
        render(list, empty('🌼', filtered ? 'No tasks match these filters' : 'Nothing here yet',
          filtered ? 'Try clearing a filter.' : 'Create a task and plan your day.'));
        return;
      }
      let lastDate = null;
      render(list, html`${tasks.map(t => {
        const header = f.view !== 'TODAY' && t.plannedDate !== lastDate ? html`<div class="section-title">${new Date(t.plannedDate + 'T00:00').toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' })}</div>` : '';
        lastDate = t.plannedDate;
        return html`${header}${taskRow(t, { statusSelect: true, today: todayYmd() })}`;
      })}`);
    } catch (err) { render(list, empty('🙈', 'Could not load tasks', err.message)); }
  }

  const refresh = async () => { await Promise.all([loadStats(), loadList()]); };

  root.addEventListener('click', e => {
    const v = e.target.closest('[data-view]');
    if (v) { f.view = v.dataset.view; if (f.date) { f.date = ''; $('#date').value = ''; } renderViews(); loadList(); }
  });
  $('#newTask').addEventListener('click', () => taskForm({ onDone: refresh }));
  $('#q').addEventListener('input', debounce(e => { f.q = e.target.value; loadList(); }, 300));
  $('#date').addEventListener('change', e => { f.date = e.target.value; if (f.date) { f.view = 'ALL'; renderViews(); } loadList(); });
  ['priority', 'status', 'category'].forEach(k => $('#' + k).addEventListener('change', e => { f[k] = e.target.value; loadList(); }));
  $('#clear').addEventListener('click', () => {
    Object.assign(f, { date: '', priority: '', status: '', category: '', q: '' });
    ['q', 'date', 'priority', 'status', 'category'].forEach(k => { $('#' + k).value = ''; });
    renderViews(); loadList();
  });
  bindTaskActions(root, { find: id => tasks.find(t => t.id === id), refresh, movehereDate: todayYmd });

  renderViews();
  await refresh();
}
