// My Day: one diary page per date, assembled from tasks, habits, money, events and the journal.
import { api } from '../api.js';
import { html, raw, render, toast, money, progress, ring, empty, moodPicker, fmtLong, fmtShort, fmtTime, relativeDay,
  addDays, todayYmd, MOODS, debounce } from '../ui.js';
import { taskForm, taskRow, bindTaskActions, expenseForm, incomeForm, eventForm, deleteTransaction, deleteEvent, eventLabel } from '../forms.js';
import { session } from '../app.js';

export async function mount(root, { date }) {
  let data = null;
  let mood = null;
  let journalDirty = false;

  render(root, html`<div class="slot" id="hdr"></div>
    <div class="grid-2">
      <div><div class="slot" id="tasks"></div><div class="slot" id="carry"></div><div class="slot" id="habits"></div><div class="slot" id="journal"></div></div>
      <div><div class="slot" id="money"></div><div class="slot" id="events"></div><div class="slot" id="tomorrow"></div></div>
    </div>`);
  const slot = id => root.querySelector('#' + id);
  const goto = d => { location.hash = '#/day/' + d; };

  // ------------------------------------------------------------ renderers
  function renderHeader() {
    const isToday = date === todayYmd();
    const hour = new Date().getHours();
    const greet = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening';
    const first = session.user.name.split(' ')[0];
    const caption = isToday ? `${greet}, ${first}` : (relativeDay(date) || 'A page from your diary');
    render(slot('hdr'), html`<div class="card taped"><div class="hero">
      ${ring(data.overallProgress)}
      <div class="grow">
        <div class="hand">${caption} ✿</div>
        <div class="daytitle">${data.dayName}</div>
        <div class="muted">${fmtLong(date)}</div>
      </div>
      <div class="daynav">
        <button class="btn ghost sm" data-act="prev" aria-label="Previous day">‹ Prev</button>
        <input type="date" id="datePick" value="${date}" aria-label="Pick a date">
        <button class="btn ghost sm" data-act="next" aria-label="Next day">Next ›</button>
        <button class="btn soft sm" data-act="today" ${raw(isToday ? 'disabled' : '')}>Today</button>
      </div></div>
      <hr class="divider">
      <div class="hero-stats">
        <div><b>${data.tasks.completed}/${data.tasks.total}</b>tasks done</div>
        <div><b>${data.habits.completed}/${data.habits.total}</b>habits done</div>
        <div><b>${money(data.finance.totalExpenses)}</b>spent</div>
        <div><b>${money(data.finance.totalIncome)}</b>earned</div>
      </div></div>`);
  }

  function renderTasks() {
    const pending = data.tasks.items.filter(t => t.status !== 'COMPLETED');
    const done = data.tasks.items.filter(t => t.status === 'COMPLETED');
    render(slot('tasks'), html`<section class="card tint-lavender">
      <div class="card-head"><h2>📝 Plan for the day</h2><span class="chip">${data.tasks.percent}% done</span>
        <button class="btn sm right" data-act="add-task">＋ Detailed task</button></div>
      ${progress(data.tasks.percent)}
      <form id="quick" class="quick-add" style="margin-top:14px">
        <input type="text" name="title" placeholder="Add a task…" maxlength="150" required aria-label="Task title">
        <input type="date" name="plannedDate" value="${date}" required aria-label="Planned date">
        <select name="priority" aria-label="Priority"><option value="LOW">Low</option><option value="MEDIUM" selected>Medium</option><option value="HIGH">High</option></select>
        <button class="btn" type="submit">Add</button>
      </form>
      <div class="small muted" style="margin:-4px 0 10px">Planning tomorrow tonight? <button type="button" class="link-btn" data-act="quick-tomorrow">set the date to tomorrow</button> — it will appear on that day's page.</div>
      ${data.tasks.items.length === 0 ? empty('🌤️', 'Nothing planned yet', 'Add a task above and it will live on this date.') : html`
        ${pending.length ? html`<div class="section-title">To do · ${pending.length}</div>${pending.map(t => taskRow(t, { today: todayYmd() }))}` : ''}
        ${done.length ? html`<div class="section-title">Completed · ${done.length}</div>${done.map(t => taskRow(t, { today: todayYmd() }))}` : ''}`}
    </section>`);
  }

  function renderCarry() {
    if (!data.carriedOver.length) { slot('carry').innerHTML = ''; return; }
    render(slot('carry'), html`<section class="card tint-peach">
      <div class="card-head"><h2>↩️ Unfinished from earlier days</h2></div>
      <p class="small muted" style="margin-top:-6px">These stay on their original day. Move any of them here when you are ready.</p>
      ${data.carriedOver.map(t => taskRow(t, { showDate: true, moveHere: true, today: todayYmd() }))}</section>`);
  }

  function renderHabits() {
    const h = data.habits;
    render(slot('habits'), html`<section class="card tint-sage">
      <div class="card-head"><h2>🌱 Habits</h2><span class="chip">${h.completed}/${h.total}</span><a class="btn ghost sm right" href="#/habits">Manage</a></div>
      ${h.total ? progress(h.percent, 'sage') : ''}
      ${h.total === 0 ? empty('🪴', 'No habits scheduled today', 'Rest day, or no habits yet.', '<a class="btn sm" href="#/habits">Create a habit</a>') : html`<div style="margin-top:10px">
        ${h.items.map(x => html`<div class="item ${x.completed ? 'done' : ''}">
          <button class="check sage ${x.completed ? 'on' : ''}" data-habit="${x.id}" aria-label="Toggle ${x.name}">✓</button>
          <div class="body"><div class="title">${x.name}</div>
            <div class="meta">${x.category ? html`<span class="chip cat">${x.category}</span>` : ''}
              ${x.targetValue ? html`<span>🎯 ${x.targetValue} ${x.targetUnit || ''}</span>` : ''}</div></div>
          ${x.targetValue ? html`<input type="number" class="mini" min="0" step="any" data-habit-value="${x.id}" value="${x.value ?? ''}" placeholder="done" title="Amount completed" ${raw(x.completed ? '' : 'disabled')}>` : ''}
        </div>`)}</div>`}
    </section>`);
  }

  function renderJournal() {
    const j = data.journal;
    mood = j.mood || null;
    render(slot('journal'), html`<section class="card tint-peach">
      <div class="card-head"><h2>💭 How was today?</h2><a class="btn ghost sm right" href="#/notes">Full journal</a></div>
      <div id="moodBox">${moodPicker(mood)}</div>
      <div class="stack" style="margin-top:14px">
        <label class="field"><span>Daily notes</span><textarea id="j_dailyNotes" rows="3" maxlength="10000" placeholder="Anything you want to remember about today…">${j.dailyNotes}</textarea></label>
        <label class="field"><span>✨ Daily highlights</span><textarea id="j_highlights" rows="2" maxlength="10000" placeholder="The best bits of the day">${j.highlights}</textarea></label>
        <label class="field"><span>🌙 End-of-day reflection</span><textarea id="j_reflection" rows="3" maxlength="10000" placeholder="How did the day go? What would you tell tomorrow-you?">${j.reflection}</textarea></label>
      </div>
      <div class="row" style="margin-top:12px"><button class="btn" data-act="save-journal">Save diary page</button><span class="small muted" id="saveState"></span></div>
    </section>`);
    journalDirty = false;
  }

  function renderMoney() {
    const f = data.finance;
    const txn = (kind, x) => html`<div class="item" style="padding:6px 8px"><div class="body"><div class="title" style="font-size:.95rem">${kind === 'EXPENSE' ? x.title : x.source}</div>
        <div class="meta"><span class="chip cat">${x.category}</span>${x.paymentMethod ? html`<span>${x.paymentMethod}</span>` : ''}</div></div>
      <div style="font-weight:800;color:${kind === 'EXPENSE' ? 'var(--danger)' : 'var(--sage-deep)'}">${kind === 'EXPENSE' ? '−' : '+'}${money(x.amount)}</div>
      <div class="actions"><button class="icon-btn" data-txn="edit" data-kind="${kind}" data-id="${x.id}" title="Edit">✏️</button>
      <button class="icon-btn" data-txn="delete" data-kind="${kind}" data-id="${x.id}" title="Delete">🗑️</button></div></div>`;
    render(slot('money'), html`<section class="card tint-yellow">
      <div class="card-head"><h2>💸 Money today</h2><a class="btn ghost sm right" href="#/finance">All</a></div>
      <div class="kv"><span>Spent</span><b>${money(f.totalExpenses)}</b></div>
      <div class="kv"><span>Earned</span><b>${money(f.totalIncome)}</b></div>
      <div class="kv"><span>Net</span><b style="color:${Number(f.net) < 0 ? 'var(--danger)' : 'var(--sage-deep)'}">${money(f.net)}</b></div>
      ${f.expenses.length || f.incomes.length ? html`<hr class="divider">${f.expenses.map(x => txn('EXPENSE', x))}${f.incomes.map(x => txn('INCOME', x))}`
        : html`<p class="small muted">No money moved on this day.</p>`}
      <div class="row" style="margin-top:10px"><button class="btn soft sm" data-act="add-expense">＋ Expense</button><button class="btn soft sm" data-act="add-income">＋ Income</button></div>
    </section>`);
  }

  function renderEvents() {
    render(slot('events'), html`<section class="card tint-pink">
      <div class="card-head"><h2>🗓️ Events</h2><button class="btn sm right" data-act="add-event">＋ Event</button></div>
      ${data.events.length === 0 && data.goalDeadlines.length === 0 ? html`<p class="small muted">Nothing scheduled for this day.</p>` : ''}
      ${data.events.map(e => html`<div class="item" style="padding:6px 8px"><div class="body"><div class="title">${e.title}</div>
        <div class="meta"><span class="chip cat-${e.category}">${eventLabel(e.category)}</span>${e.startTime ? html`<span>🕐 ${fmtTime(e.startTime)}${e.endTime ? '–' + fmtTime(e.endTime) : ''}</span>` : ''}</div></div>
        <div class="actions"><button class="icon-btn" data-ev="edit" data-id="${e.id}" title="Edit">✏️</button><button class="icon-btn" data-ev="delete" data-id="${e.id}" title="Delete">🗑️</button></div></div>`)}
      ${data.goalDeadlines.map(g => html`<div class="item" style="padding:6px 8px"><div class="body"><div class="title">🎯 Goal deadline: ${g.title}</div></div><a class="btn ghost sm" href="#/goals">View</a></div>`)}
      ${data.upcomingEvents.length ? html`<div class="section-title">Coming up this week</div>
        ${data.upcomingEvents.map(e => html`<div class="item" style="padding:6px 8px"><div class="body"><div class="title" style="font-size:.95rem">${e.title}</div>
          <div class="meta"><span>📅 ${fmtShort(e.date)}</span>${e.startTime ? html`<span>${fmtTime(e.startTime)}</span>` : ''}<span class="chip cat-${e.category}">${eventLabel(e.category)}</span></div></div></div>`)}` : ''}
    </section>`);
  }

  function renderTomorrow() {
    const n = data.tomorrowTaskCount;
    render(slot('tomorrow'), html`<section class="card tint-lavender taped">
      <div class="card-head"><h2>🌙 Plan tomorrow</h2></div>
      <p style="margin-top:0">${fmtLong(addDays(date, 1))} has <b>${n}</b> task${n === 1 ? '' : 's'} planned.</p>
      <div class="row"><button class="btn sm" data-act="add-task-tomorrow">＋ Add for tomorrow</button><button class="btn ghost sm" data-act="next">Open tomorrow ›</button></div>
    </section>`);
  }

  function renderAll(withJournal) {
    renderHeader(); renderTasks(); renderCarry(); renderHabits(); renderMoney(); renderEvents(); renderTomorrow();
    if (withJournal) renderJournal();
  }

  async function load(withJournal) {
    data = await api.get(`/api/diary/${date}`);
    renderAll(withJournal);
  }
  const refresh = () => load(false);

  // ------------------------------------------------------------ journal saving
  async function saveJournal(silent) {
    const body = {
      mood: mood || '',
      dailyNotes: root.querySelector('#j_dailyNotes').value,
      highlights: root.querySelector('#j_highlights').value,
      reflection: root.querySelector('#j_reflection').value,
    };
    const state = root.querySelector('#saveState');
    try {
      data.journal = await api.put(`/api/journal/${date}`, body);
      journalDirty = false;
      if (state) state.textContent = 'Saved ✓';
      if (!silent) toast('Diary page saved');
    } catch (err) { toast(err.message, 'error'); }
  }
  const autosave = debounce(() => { if (journalDirty) saveJournal(true); }, 1200);

  // ------------------------------------------------------------ events
  bindTaskActions(root, {
    find: id => data.tasks.items.concat(data.carriedOver).find(t => t.id === id),
    refresh, movehereDate: () => date,
  });

  root.addEventListener('click', async e => {
    const t = e.target.closest('button, a');
    if (!t) return;
    try {
      if (t.dataset.act) {
        switch (t.dataset.act) {
          case 'prev': goto(addDays(date, -1)); break;
          case 'next': goto(addDays(date, 1)); break;
          case 'today': goto(todayYmd()); break;
          case 'add-task': taskForm({ date, onDone: refresh }); break;
          case 'add-task-tomorrow': taskForm({ date: addDays(date, 1), onDone: refresh }); break;
          case 'quick-tomorrow': root.querySelector('#quick [name=plannedDate]').value = addDays(date, 1); break;
          case 'add-expense': expenseForm({ date, onDone: refresh }); break;
          case 'add-income': incomeForm({ date, onDone: refresh }); break;
          case 'add-event': eventForm({ date, onDone: refresh }); break;
          case 'save-journal': await saveJournal(false); break;
          default: break;
        }
      } else if (t.dataset.habit) {
        const item = data.habits.items.find(h => h.id === Number(t.dataset.habit));
        await api.put(`/api/habits/${item.id}/logs/${date}`, { completed: !item.completed, value: null });
        await refresh();
      } else if (t.dataset.txn) {
        const kind = t.dataset.kind; const id = Number(t.dataset.id);
        const list = kind === 'EXPENSE' ? data.finance.expenses : data.finance.incomes;
        const rec = list.find(x => x.id === id);
        if (t.dataset.txn === 'edit') (kind === 'EXPENSE' ? expenseForm({ expense: rec, onDone: refresh }) : incomeForm({ income: rec, onDone: refresh }));
        else deleteTransaction(kind, id, kind === 'EXPENSE' ? rec.title : rec.source, refresh);
      } else if (t.dataset.ev) {
        const ev = data.events.find(x => x.id === Number(t.dataset.id));
        if (t.dataset.ev === 'edit') eventForm({ event: ev, onDone: refresh }); else deleteEvent(ev, refresh);
      } else if (t.dataset.mood) {
        mood = mood === t.dataset.mood ? null : t.dataset.mood;
        render(root.querySelector('#moodBox'), moodPicker(mood));
        journalDirty = true;
        await saveJournal(true);
      }
    } catch (err) { toast(err.message, 'error'); }
  });

  root.addEventListener('change', async e => {
    if (e.target.id === 'datePick' && e.target.value) goto(e.target.value);
    if (e.target.dataset && e.target.dataset.habitValue) {
      try {
        const v = e.target.value === '' ? null : Number(e.target.value);
        await api.put(`/api/habits/${e.target.dataset.habitValue}/logs/${date}`, { completed: true, value: v });
      } catch (err) { toast(err.message, 'error'); }
    }
  });
  root.addEventListener('input', e => {
    if (e.target.id && e.target.id.startsWith('j_')) { journalDirty = true; const s = root.querySelector('#saveState'); if (s) s.textContent = ''; autosave(); }
  });
  root.addEventListener('submit', async e => {
    if (e.target.id !== 'quick') return;
    e.preventDefault();
    const f = e.target;
    const body = { title: f.title.value.trim(), plannedDate: f.plannedDate.value, priority: f.priority.value, category: 'General' };
    if (!body.title) return;
    try {
      await api.post('/api/tasks', body);
      toast(body.plannedDate === date ? 'Task added' : `Task planned for ${fmtShort(body.plannedDate)}`);
      await refresh();
    } catch (err) { toast(err.message, 'error'); }
  });

  await load(true);
}
