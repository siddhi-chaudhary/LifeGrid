// Calendar: month and week views of events, tasks and goal deadlines.
import { api, qs } from '../api.js';
import { html, raw, render, openModal, toast, fmtLong, fmtTime, todayYmd, addDays, weekStart, parseYmd, ymd, monthOf, shiftMonth, monthLabel, fmtShort, title } from '../ui.js';
import { eventForm, deleteEvent, eventLabel, EVENT_CATEGORIES } from '../forms.js';

const DOW = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export async function mount(root) {
  let mode = 'month';
  let cursor = todayYmd();
  let items = [];

  render(root, html`<div class="page-head"><h1>🗓️ Calendar</h1><span class="sub">what's coming up</span><button class="btn right" id="newEvent">＋ New event</button></div>
    <div class="card"><div class="row" style="margin-bottom:14px">
      <button class="btn ghost sm" id="prev">‹</button><h2 id="label" style="min-width:190px;text-align:center"></h2><button class="btn ghost sm" id="next">›</button>
      <button class="btn soft sm" id="today">Today</button>
      <div class="right tabs" style="margin:0"><button class="chip" data-mode="month">Month</button><button class="chip" data-mode="week">Week</button></div></div>
      <div id="grid"></div>
      <div class="legend">${EVENT_CATEGORIES.map(c => html`<span class="cat-${c.value}">${c.label}</span>`)}<span class="cat-TASK">Task</span><span class="cat-GOAL_DEADLINE">Goal deadline</span></div>
    </div>`);
  const $ = s => root.querySelector(s);

  function range() {
    if (mode === 'week') { const s = weekStart(cursor); return [s, addDays(s, 6)]; }
    const first = monthOf(cursor) + '-01';
    const start = weekStart(first);
    const last = ymd(new Date(parseYmd(first).getFullYear(), parseYmd(first).getMonth() + 1, 0));
    return [start, addDays(weekStart(last), 6)];
  }

  async function load() {
    const [from, to] = range();
    $('#grid').innerHTML = '<div class="loading"><div class="spinner"></div></div>';
    try { items = await api.get('/api/calendar' + qs({ from, to })); } catch (err) { toast(err.message, 'error'); items = []; }
    draw();
  }

  const chip = it => html`<button class="cal-chip cat-${it.type === 'EVENT' ? it.category : it.type} ${it.status === 'COMPLETED' ? 'done' : ''}" data-item="${it.type}:${it.id}" title="${it.title}">
    ${it.type === 'TASK' ? '☐ ' : it.type === 'GOAL_DEADLINE' ? '🎯 ' : ''}${it.time ? fmtTime(it.time) + ' ' : ''}${it.title}</button>`;

  function draw() {
    const [from, to] = range();
    const today = todayYmd();
    $('#label').textContent = mode === 'month' ? monthLabel(monthOf(cursor)) : `${fmtShort(from)} – ${fmtShort(to)}`;
    root.querySelectorAll('[data-mode]').forEach(b => b.classList.toggle('active', b.dataset.mode === mode));
    const days = [];
    for (let d = from; d <= to; d = addDays(d, 1)) days.push(d);
    render($('#grid'), html`<div class="cal ${mode}">${DOW.map(d => html`<div class="dow">${d}</div>`)}
      ${days.map(d => html`<div class="day ${mode === 'month' && monthOf(d) !== monthOf(cursor) ? 'out' : ''} ${d === today ? 'today' : ''}">
        <button class="num" data-day="${d}" title="Open ${fmtLong(d)}">${mode === 'week' ? parseYmd(d).toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short' }) : parseYmd(d).getDate()}</button>
        ${items.filter(i => i.date === d).map(chip)}</div>`)}</div>`);
  }

  async function showItem(type, id) {
    const it = items.find(i => i.type === type && i.id === Number(id));
    if (!it) return;
    if (type === 'EVENT') {
      const ev = await api.get(`/api/events/${id}`);
      const m = openModal({ title: ev.title, body: html`<div class="tag-row"><span class="chip cat-${ev.category}">${eventLabel(ev.category)}</span></div>
        <p>📅 ${fmtLong(ev.date)}${ev.startTime ? html`<br>🕐 ${fmtTime(ev.startTime)}${ev.endTime ? ' – ' + fmtTime(ev.endTime) : ''}` : ''}</p>
        ${ev.description ? html`<p style="white-space:pre-wrap">${ev.description}</p>` : html`<p class="muted">No description.</p>`}
        <div class="form-actions"><button class="btn ghost" data-a="delete">Delete</button><button class="btn soft" data-a="edit">Edit</button><button class="btn" data-a="open">Open day</button></div>` });
      m.el.addEventListener('click', e => {
        const a = e.target.closest('[data-a]'); if (!a) return;
        m.close();
        if (a.dataset.a === 'edit') eventForm({ event: ev, onDone: load });
        else if (a.dataset.a === 'delete') deleteEvent(ev, load);
        else location.hash = '#/day/' + ev.date;
      });
    } else {
      const isTask = type === 'TASK';
      const m = openModal({ title: it.title, body: html`<div class="tag-row"><span class="chip cat">${isTask ? 'Task' : 'Goal deadline'}</span><span class="chip">${title(it.status)}</span>${it.category ? html`<span class="chip">${it.category}</span>` : ''}</div>
        <p>📅 ${fmtLong(it.date)}${it.time ? html`<br>🕐 ${fmtTime(it.time)}` : ''}</p>
        <div class="form-actions">${isTask ? html`<button class="btn" data-a="day">Open day</button>` : html`<button class="btn" data-a="goal">View goals</button>`}</div>` });
      m.el.addEventListener('click', e => {
        const a = e.target.closest('[data-a]'); if (!a) return;
        m.close(); location.hash = a.dataset.a === 'day' ? '#/day/' + it.date : '#/goals';
      });
    }
  }

  root.addEventListener('click', async e => {
    const b = e.target.closest('button'); if (!b) return;
    try {
      if (b.dataset.day) location.hash = '#/day/' + b.dataset.day;
      else if (b.dataset.item) { const [t, id] = b.dataset.item.split(':'); await showItem(t, id); }
      else if (b.dataset.mode) { mode = b.dataset.mode; await load(); }
    } catch (err) { toast(err.message, 'error'); }
  });
  const step = n => { cursor = mode === 'week' ? addDays(cursor, 7 * n) : shiftMonth(monthOf(cursor), n) + '-01'; load(); };
  $('#prev').addEventListener('click', () => step(-1));
  $('#next').addEventListener('click', () => step(1));
  $('#today').addEventListener('click', () => { cursor = todayYmd(); load(); });
  $('#newEvent').addEventListener('click', () => eventForm({ date: todayYmd(), onDone: load }));
  await load();
}
