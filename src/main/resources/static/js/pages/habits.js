// Habit tracker: daily checklist, week grid, month calendar, per-habit stats and history.
import { api, qs } from '../api.js';
import { html, raw, render, toast, empty, progress, ring, formModal, confirmDialog, openModal, todayYmd, addDays,
  weekStart, parseYmd, fmtShort, fmtLong, monthOf, shiftMonth, monthLabel, monthStart, monthEnd, title } from '../ui.js';
import { HABIT_CATEGORIES } from '../forms.js';

const DOW = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export async function mount(root) {
  let tab = 'today';
  let day = todayYmd();
  let week = weekStart(todayYmd());
  let month = monthOf(todayYmd());
  let monthHabit = '';
  let habits = [];

  render(root, html`<div class="page-head"><h1>🌱 Habits</h1><span class="sub">tiny things, done daily</span><button class="btn right" id="newHabit">＋ New habit</button></div>
    <div class="tabs" id="tabs"></div><div id="view"></div>`);
  const $ = s => root.querySelector(s);
  const view = () => $('#view');

  const tabs = [['today', 'Daily checklist'], ['week', 'Week'], ['month', 'Month'], ['manage', 'My habits']];
  const renderTabs = () => render($('#tabs'), html`${tabs.map(([k, l]) => html`<button class="chip ${tab === k ? 'active' : ''}" data-tab="${k}">${l}</button>`)}`);

  async function loadHabits() { habits = await api.get('/api/habits' + qs({ today: todayYmd() })); }

  const noHabits = () => empty('🪴', 'No habits yet', 'Start with one small habit — water, reading, a walk.', '<button class="btn" data-act="new">Create your first habit</button>');

  // ---------------------------------------------------------- daily
  async function showToday() {
    const items = await api.get('/api/habits/daily' + qs({ date: day }));
    const done = items.filter(i => i.completed).length;
    render(view(), html`<div class="card tint-sage">
      <div class="row" style="margin-bottom:14px"><button class="btn ghost sm" data-act="dprev">‹</button><input type="date" id="dayPick" value="${day}" style="width:auto"><button class="btn ghost sm" data-act="dnext">›</button>
        <button class="btn soft sm" data-act="dtoday">Today</button><span class="right chip">${done}/${items.length} done</span></div>
      <div class="muted small" style="margin-bottom:6px">${fmtLong(day)}</div>
      ${progress(items.length ? done * 100 / items.length : 0, 'sage')}
      ${items.length === 0 ? (habits.length ? empty('😴', 'Rest day', 'No habits are scheduled for this day — and rest days never count as missed.') : noHabits()) : html`<div style="margin-top:12px">
        ${items.map(x => html`<div class="item ${x.completed ? 'done' : ''}"><button class="check sage ${x.completed ? 'on' : ''}" data-toggle="${x.id}" aria-label="Toggle ${x.name}">✓</button>
          <div class="body"><div class="title">${x.name}</div><div class="meta"><span class="chip cat">${x.category}</span>${x.targetValue ? html`<span>🎯 ${x.targetValue} ${x.targetUnit || ''}</span>` : ''}</div></div>
          ${x.targetValue ? html`<input type="number" class="mini" min="0" step="any" data-value="${x.id}" value="${x.value ?? ''}" placeholder="done" ${raw(x.completed ? '' : 'disabled')}>` : ''}</div>`)}</div>`}</div>`);
    view()._items = items;
  }

  // ---------------------------------------------------------- week
  async function showWeek() {
    const to = addDays(week, 6);
    const grid = await api.get('/api/habits/grid' + qs({ from: week, to }));
    const today = todayYmd();
    view()._grid = grid;
    render(view(), html`<div class="card">
      <div class="row" style="margin-bottom:12px"><button class="btn ghost sm" data-act="wprev">‹</button><b>${fmtShort(week)} – ${fmtShort(to)}</b><button class="btn ghost sm" data-act="wnext">›</button><button class="btn soft sm" data-act="wtoday">This week</button></div>
      ${grid.habits.length === 0 ? noHabits() : html`<div class="table-wrap"><table class="grid"><thead><tr><th></th>${grid.habits[0].days.map((d, i) => html`<th>${DOW[i]}<br><span class="muted">${parseYmd(d.date).getDate()}</span></th>`)}<th>Week</th></tr></thead><tbody>
        ${grid.habits.map(h => {
          const sched = h.days.filter(d => d.scheduled && d.date <= today); const comp = sched.filter(d => d.completed).length;
          return html`<tr><td class="name">${h.name}</td>${h.days.map(d => d.scheduled
            ? html`<td><button class="cell ${d.completed ? 'done' : ''} ${d.date === today ? 'today' : ''}" data-cell="${h.id}" data-date="${d.date}" aria-label="${h.name} ${d.date}">${d.completed ? '✓' : ''}</button></td>`
            : html`<td><span class="cell off" title="Not scheduled">·</span></td>`)}<td><b>${sched.length ? Math.round(comp * 100 / sched.length) : 0}%</b></td></tr>`;
        })}</tbody></table></div>
        <p class="small muted">Dotted cells are rest days — they are never counted as missed.</p>`}</div>`);
  }

  // ---------------------------------------------------------- month
  async function showMonth() {
    const from = monthStart(month); const to = monthEnd(month);
    const grid = await api.get('/api/habits/grid' + qs({ from, to }));
    view()._grid = grid;
    const today = todayYmd();
    const pick = grid.habits.filter(h => String(h.id) === monthHabit);
    const use = monthHabit ? pick : grid.habits;
    const first = parseYmd(from); const lead = (first.getDay() + 6) % 7;
    const days = use.length ? grid.habits[0].days.map((d, i) => {
      let sched = 0; let comp = 0;
      use.forEach(h => { const x = h.days[i]; if (x.scheduled) { sched++; if (x.completed) comp++; } });
      return { date: d.date, sched, comp };
    }) : [];
    render(view(), html`<div class="card">
      <div class="row" style="margin-bottom:12px"><button class="btn ghost sm" data-act="mprev">‹</button><b>${monthLabel(month)}</b><button class="btn ghost sm" data-act="mnext">›</button>
        <select id="mHabit" style="width:auto" class="right"><option value="">All habits</option>${grid.habits.map(h => html`<option value="${h.id}" ${raw(String(h.id) === monthHabit ? 'selected' : '')}>${h.name}</option>`)}</select></div>
      ${grid.habits.length === 0 ? noHabits() : html`<div class="monthcal">${DOW.map(d => html`<div class="dow">${d}</div>`)}
        ${Array.from({ length: lead }, () => html`<div></div>`)}
        ${days.map(d => {
          const ratio = d.sched ? d.comp / d.sched : 0;
          const lvl = d.sched === 0 ? '' : ratio === 1 ? 'l3' : ratio >= .5 ? 'l2' : ratio > 0 ? 'l1' : '';
          return html`<button class="mday ${lvl} ${d.date === today ? 'today' : ''}" data-open="${d.date}"><span class="num">${parseYmd(d.date).getDate()}</span><span>${d.sched ? `${d.comp}/${d.sched}` : '·'}</span></button>`;
        })}</div>
        <p class="small muted">Greener days mean more of that day's scheduled habits were done. Click a day to open its diary page.</p>`}</div>`);
  }

  // ---------------------------------------------------------- manage
  function showManage() {
    if (!habits.length) { render(view(), html`<div class="card">${noHabits()}</div>`); return; }
    render(view(), html`<div class="grid-auto">${habits.map(h => html`<div class="card taped tint-sage">
      <div class="card-head"><h2>${h.name}</h2><span class="chip cat right">${h.category}</span></div>
      ${h.description ? html`<p class="small muted" style="margin-top:-6px">${h.description}</p>` : ''}
      <div class="tag-row" style="margin-bottom:10px">${h.weekdays.length === 7 ? html`<span class="chip">Every day</span>` : h.weekdays.map(d => html`<span class="chip">${title(d)}</span>`)}${h.targetValue ? html`<span class="chip" style="background:var(--yellow)">🎯 ${h.targetValue} ${h.targetUnit || ''}</span>` : ''}</div>
      <div class="row" style="gap:16px">${ring(h.completionPercent, 'sm')}
        <div class="streak"><div>🔥 Current streak: <b>${h.currentStreak}</b></div><div>🏆 Longest: <b>${h.longestStreak}</b></div><div class="small muted">${h.completedDays}/${h.scheduledDays} scheduled days</div></div></div>
      <div class="row" style="margin-top:12px"><button class="btn soft sm" data-history="${h.id}">History</button><button class="btn ghost sm" data-edit="${h.id}">Edit</button><button class="btn ghost sm" data-delete="${h.id}">Delete</button></div>
    </div>`)}</div>`);
  }

  async function show() {
    renderTabs();
    render(view(), html`<div class="loading"><div class="spinner"></div></div>`);
    try {
      if (tab === 'today') await showToday(); else if (tab === 'week') await showWeek();
      else if (tab === 'month') await showMonth(); else showManage();
    } catch (err) { render(view(), empty('🙈', 'Could not load habits', err.message)); }
  }
  async function reload() { await loadHabits(); await show(); }

  // ---------------------------------------------------------- forms
  function habitForm(habit) {
    const v = habit ? { ...habit, weekdays: habit.weekdays } : { weekdays: undefined, category: 'General', startDate: todayYmd() };
    formModal({
      title: habit ? 'Edit habit' : 'New habit', values: v, wide: true, submitLabel: habit ? 'Save changes' : 'Create habit',
      fields: [
        { name: 'name', label: 'Habit name', required: true, full: true, maxlength: 100, placeholder: 'e.g. Drink water' },
        { name: 'description', label: 'Description', type: 'textarea', full: true, rows: 2, maxlength: 500 },
        { name: 'category', label: 'Category', type: 'select', options: (HABIT_CATEGORIES.includes(v.category) ? HABIT_CATEGORIES : [...HABIT_CATEGORIES, v.category]).map(c => ({ value: c, label: c })) },
        { name: 'startDate', label: 'Starts on', type: 'date', hint: 'Days before this are never counted as missed.' },
        { name: 'weekdays', label: 'Repeat on', type: 'weekdays', full: true, hint: 'Leave every day selected for a daily habit.' },
        { name: 'targetValue', label: 'Target (optional)', type: 'number', min: '0.01', step: 'any', placeholder: 'e.g. 8' },
        { name: 'targetUnit', label: 'Unit', placeholder: 'glasses, minutes, pages…', maxlength: 30 },
      ],
      onSubmit: async values => {
        if (!values.weekdays.length) throw new Error('Choose at least one day');
        const body = { ...values, weekdays: values.weekdays.length === 7 ? 'DAILY' : values.weekdays.join(',') };
        const q = qs({ today: todayYmd() });
        if (habit) await api.put(`/api/habits/${habit.id}${q}`, body); else await api.post(`/api/habits${q}`, body);
        toast(habit ? 'Habit updated' : 'Habit created');
        await reload();
      },
    });
  }

  async function showHistory(h) {
    const rows = await api.get(`/api/habits/${h.id}/history?limit=60`);
    openModal({ title: `${h.name} — history`, body: html`${rows.length === 0 ? empty('📖', 'No completions yet', 'Tick this habit off to start your history.') : html`
      <p class="small muted" style="margin-top:0">Latest ${rows.length} completed days.</p>
      ${rows.map(r => html`<div class="kv"><span>✓ ${fmtLong(r.date)}</span><b>${r.value !== null && r.value !== undefined ? `${r.value} ${h.targetUnit || ''}` : ''}</b></div>`)}`}` });
  }

  // ---------------------------------------------------------- events
  async function toggle(habitId, date, completed, value = null) {
    try { await api.put(`/api/habits/${habitId}/logs/${date}`, { completed, value }); await loadHabits(); await show(); }
    catch (err) { toast(err.message, 'error'); }
  }

  root.addEventListener('click', async e => {
    const b = e.target.closest('button');
    if (!b) return;
    const d = b.dataset;
    try {
      if (d.tab) { tab = d.tab; await show(); }
      else if (d.toggle) { const it = view()._items.find(x => x.id === Number(d.toggle)); await toggle(it.id, day, !it.completed); }
      else if (d.cell) {
        const h = view()._grid.habits.find(x => x.id === Number(d.cell)); const cell = h.days.find(x => x.date === d.date);
        await toggle(h.id, d.date, !cell.completed);
      } else if (d.open) location.hash = '#/day/' + d.open;
      else if (d.history) showHistory(habits.find(h => h.id === Number(d.history)));
      else if (d.edit) habitForm(habits.find(h => h.id === Number(d.edit)));
      else if (d.delete) {
        const h = habits.find(x => x.id === Number(d.delete));
        if (await confirmDialog(`Delete “${h.name}” and all of its history? This cannot be undone.`)) { await api.del(`/api/habits/${h.id}`); toast('Habit deleted'); await reload(); }
      } else if (d.act) {
        const a = d.act;
        if (a === 'new') habitForm(null);
        else { if (a === 'dprev') day = addDays(day, -1); if (a === 'dnext') day = addDays(day, 1); if (a === 'dtoday') day = todayYmd();
          if (a === 'wprev') week = addDays(week, -7); if (a === 'wnext') week = addDays(week, 7); if (a === 'wtoday') week = weekStart(todayYmd());
          if (a === 'mprev') month = shiftMonth(month, -1); if (a === 'mnext') month = shiftMonth(month, 1); await show(); }
      }
    } catch (err) { toast(err.message, 'error'); }
  });
  root.addEventListener('change', async e => {
    try {
      if (e.target.id === 'dayPick' && e.target.value) { day = e.target.value; await show(); }
      else if (e.target.id === 'mHabit') { monthHabit = e.target.value; await showMonth(); }
      else if (e.target.dataset.value) { await api.put(`/api/habits/${e.target.dataset.value}/logs/${day}`, { completed: true, value: e.target.value === '' ? null : Number(e.target.value) }); }
    } catch (err) { toast(err.message, 'error'); }
  });
  $('#newHabit').addEventListener('click', () => habitForm(null));

  await loadHabits();
  await show();
}
