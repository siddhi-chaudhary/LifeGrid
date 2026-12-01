// Forms and row components shared by several pages (diary, tasks, finance, calendar...).
import { api } from './api.js';
import { html, raw, formModal, confirmDialog, toast, fmtShort, fmtTime, title, todayYmd } from './ui.js';

export const TASK_CATEGORIES = ['General', 'Study', 'Work', 'Personal', 'Health', 'Home', 'Finance', 'Social'];
export const EVENT_CATEGORIES = [
  { value: 'EVENT', label: 'Event' }, { value: 'APPOINTMENT', label: 'Appointment' }, { value: 'BILL', label: 'Bill payment' },
  { value: 'BIRTHDAY', label: 'Birthday' }, { value: 'PERSONAL', label: 'Personal' }, { value: 'OTHER', label: 'Other' },
];
export const HABIT_CATEGORIES = ['General', 'Health', 'Study', 'Fitness', 'Mindfulness', 'Home', 'Creative', 'Social'];
export const GOAL_CATEGORIES = ['General', 'Study', 'Career', 'Fitness', 'Personal', 'Finance', 'Creative'];
export const NOTE_CATEGORIES = ['General', 'Ideas', 'Study', 'Personal', 'Work', 'Recipes', 'Wishlist'];

let metaCache = null;
export async function financeMeta() {
  if (!metaCache) metaCache = await api.get('/api/finance/meta');
  return metaCache;
}

const opts = list => list.map(v => ({ value: v, label: v }));
const withCurrent = (list, current) => (current && !list.includes(current) ? [...list, current] : list);

// ---------------------------------------------------------------- tasks
export function taskForm({ task = null, date = todayYmd(), onDone }) {
  const v = task ? { ...task, startTime: fmtTime(task.startTime) } : { plannedDate: date, priority: 'MEDIUM', status: 'PENDING', category: 'General' };
  formModal({
    title: task ? 'Edit task' : 'New task', wide: true, values: v, submitLabel: task ? 'Save changes' : 'Add task',
    fields: [
      { name: 'title', label: 'Task title', required: true, full: true, maxlength: 150 },
      { name: 'description', label: 'Description', type: 'textarea', full: true, maxlength: 2000, rows: 2 },
      { name: 'plannedDate', label: 'Planned date', type: 'date', required: true, hint: 'Plan tomorrow tonight — it will show up on that day.' },
      { name: 'dueDate', label: 'Due date (if different)', type: 'date' },
      { name: 'startTime', label: 'Start time', type: 'time' },
      { name: 'priority', label: 'Priority', type: 'select', options: [{ value: 'LOW', label: 'Low' }, { value: 'MEDIUM', label: 'Medium' }, { value: 'HIGH', label: 'High' }] },
      { name: 'category', label: 'Category', type: 'select', options: opts(withCurrent(TASK_CATEGORIES, v.category)) },
      { name: 'status', label: 'Status', type: 'select', options: [{ value: 'PENDING', label: 'Pending' }, { value: 'IN_PROGRESS', label: 'In progress' }, { value: 'COMPLETED', label: 'Completed' }] },
      { name: 'notes', label: 'Notes', type: 'textarea', full: true, rows: 2 },
    ],
    onSubmit: async values => {
      if (task) await api.put(`/api/tasks/${task.id}`, values); else await api.post('/api/tasks', values);
      toast(task ? 'Task updated' : 'Task added');
      if (onDone) await onDone();
    },
  });
}

export function rescheduleForm({ task, onDone, suggested }) {
  formModal({
    title: 'Move task to another day', values: { plannedDate: suggested || task.plannedDate },
    fields: [{ name: 'plannedDate', label: `“${task.title}” — new planned date`, type: 'date', required: true, full: true }],
    submitLabel: 'Move task',
    onSubmit: async values => { await api.patch(`/api/tasks/${task.id}/reschedule`, values); toast('Task moved'); if (onDone) await onDone(); },
  });
}

export function taskRow(t, { today = todayYmd(), showDate = false, statusSelect = false, moveHere = false } = {}) {
  const done = t.status === 'COMPLETED';
  const late = !done && (t.dueDate || t.plannedDate) < today;
  return html`<div class="item ${done ? 'done' : ''}">
    <button class="check ${done ? 'on' : ''}" data-task-action="toggle" data-id="${t.id}" aria-label="${done ? 'Mark as pending' : 'Mark as completed'}">✓</button>
    <div class="body">
      <div class="title">${t.title}</div>
      ${t.description ? html`<div class="small muted">${t.description}</div>` : ''}
      <div class="meta">
        <span class="chip ${t.priority.toLowerCase()}">${title(t.priority)}</span>
        <span class="chip cat">${t.category}</span>
        ${t.startTime ? html`<span>🕐 ${fmtTime(t.startTime)}</span>` : ''}
        ${showDate ? html`<span>📅 ${fmtShort(t.plannedDate)}</span>` : ''}
        ${t.dueDate && t.dueDate !== t.plannedDate ? html`<span>⏳ due ${fmtShort(t.dueDate)}</span>` : ''}
        ${late ? html`<span class="chip late">Overdue</span>` : ''}
        ${t.status === 'IN_PROGRESS' ? html`<span class="chip" style="background:var(--peach)">In progress</span>` : ''}
        ${statusSelect ? html`<select data-task-status data-id="${t.id}" class="mini" style="width:auto!important" aria-label="Status">
          ${['PENDING', 'IN_PROGRESS', 'COMPLETED'].map(s => html`<option value="${s}" ${raw(s === t.status ? 'selected' : '')}>${title(s)}</option>`)}</select>` : ''}
      </div>
    </div>
    <div class="actions">
      ${moveHere ? html`<button class="btn soft sm" data-task-action="movehere" data-id="${t.id}">Move here</button>` : ''}
      <button class="icon-btn" title="Edit" data-task-action="edit" data-id="${t.id}">✏️</button>
      <button class="icon-btn" title="Reschedule" data-task-action="move" data-id="${t.id}">📅</button>
      <button class="icon-btn" title="Delete" data-task-action="delete" data-id="${t.id}">🗑️</button>
    </div></div>`;
}

/** Wires every task row inside `container`. `find(id)` returns the task object; `refresh()` reloads the page data. */
export function bindTaskActions(container, { find, refresh, movehereDate }) {
  container.addEventListener('click', async e => {
    const btn = e.target.closest('[data-task-action]');
    if (!btn || !container.contains(btn)) return;
    const task = find(Number(btn.dataset.id));
    if (!task) return;
    try {
      switch (btn.dataset.taskAction) {
        case 'toggle':
          await api.patch(`/api/tasks/${task.id}/status`, { status: task.status === 'COMPLETED' ? 'PENDING' : 'COMPLETED' });
          await refresh(); break;
        case 'edit': taskForm({ task, onDone: refresh }); break;
        case 'move': rescheduleForm({ task, onDone: refresh }); break;
        case 'movehere':
          await api.patch(`/api/tasks/${task.id}/reschedule`, { plannedDate: movehereDate() });
          toast('Task moved to this day'); await refresh(); break;
        case 'delete':
          if (await confirmDialog(`Delete “${task.title}”? This cannot be undone.`)) {
            await api.del(`/api/tasks/${task.id}`); toast('Task deleted'); await refresh();
          }
          break;
        default: break;
      }
    } catch (err) { toast(err.message, 'error'); }
  });
  container.addEventListener('change', async e => {
    const sel = e.target.closest('[data-task-status]');
    if (!sel) return;
    try { await api.patch(`/api/tasks/${sel.dataset.id}/status`, { status: sel.value }); await refresh(); }
    catch (err) { toast(err.message, 'error'); }
  });
}

// ---------------------------------------------------------------- finance
export async function expenseForm({ expense = null, date = todayYmd(), onDone }) {
  const meta = await financeMeta();
  const v = expense ? { ...expense } : { date, category: 'Food', paymentMethod: 'UPI' };
  formModal({
    title: expense ? 'Edit expense' : 'Add expense', values: v, submitLabel: expense ? 'Save changes' : 'Add expense',
    fields: [
      { name: 'title', label: 'What did you spend on?', required: true, full: true, maxlength: 150 },
      { name: 'amount', label: 'Amount', type: 'number', required: true, min: '0.01', step: '0.01' },
      { name: 'date', label: 'Date', type: 'date', required: true },
      { name: 'category', label: 'Category', type: 'select', options: opts(withCurrent(meta.expenseCategories, v.category)) },
      { name: 'paymentMethod', label: 'Payment method', type: 'select', options: opts(withCurrent(meta.paymentMethods, v.paymentMethod)) },
      { name: 'notes', label: 'Notes', type: 'textarea', full: true, rows: 2, maxlength: 500 },
    ],
    onSubmit: async values => {
      if (expense) await api.put(`/api/finance/expenses/${expense.id}`, values); else await api.post('/api/finance/expenses', values);
      toast(expense ? 'Expense updated' : 'Expense added');
      if (onDone) await onDone();
    },
  });
}

export async function incomeForm({ income = null, date = todayYmd(), onDone }) {
  const meta = await financeMeta();
  const v = income ? { ...income } : { date, category: 'Salary' };
  formModal({
    title: income ? 'Edit income' : 'Add income', values: v, submitLabel: income ? 'Save changes' : 'Add income',
    fields: [
      { name: 'source', label: 'Income source', required: true, full: true, maxlength: 150 },
      { name: 'amount', label: 'Amount', type: 'number', required: true, min: '0.01', step: '0.01' },
      { name: 'date', label: 'Date', type: 'date', required: true },
      { name: 'category', label: 'Category', type: 'select', full: true, options: opts(withCurrent(meta.incomeCategories, v.category)) },
      { name: 'notes', label: 'Notes', type: 'textarea', full: true, rows: 2, maxlength: 500 },
    ],
    onSubmit: async values => {
      if (income) await api.put(`/api/finance/incomes/${income.id}`, values); else await api.post('/api/finance/incomes', values);
      toast(income ? 'Income updated' : 'Income added');
      if (onDone) await onDone();
    },
  });
}

export async function deleteTransaction(kind, id, label, onDone) {
  if (!(await confirmDialog(`Delete “${label}”? This cannot be undone.`))) return;
  try {
    await api.del(kind === 'EXPENSE' ? `/api/finance/expenses/${id}` : `/api/finance/incomes/${id}`);
    toast('Deleted');
    if (onDone) await onDone();
  } catch (err) { toast(err.message, 'error'); }
}

// ---------------------------------------------------------------- events
export function eventForm({ event = null, date = todayYmd(), onDone }) {
  const v = event ? { ...event, startTime: fmtTime(event.startTime), endTime: fmtTime(event.endTime) } : { date, category: 'EVENT' };
  formModal({
    title: event ? 'Edit event' : 'New event', values: v, submitLabel: event ? 'Save changes' : 'Add event',
    fields: [
      { name: 'title', label: 'Title', required: true, full: true, maxlength: 150 },
      { name: 'description', label: 'Description', type: 'textarea', full: true, rows: 2, maxlength: 1000 },
      { name: 'date', label: 'Date', type: 'date', required: true },
      { name: 'category', label: 'Category', type: 'select', options: EVENT_CATEGORIES },
      { name: 'startTime', label: 'Start time', type: 'time' },
      { name: 'endTime', label: 'End time', type: 'time' },
    ],
    onSubmit: async values => {
      if (event) await api.put(`/api/events/${event.id}`, values); else await api.post('/api/events', values);
      toast(event ? 'Event updated' : 'Event added');
      if (onDone) await onDone();
    },
  });
}

export async function deleteEvent(event, onDone) {
  if (!(await confirmDialog(`Delete “${event.title}”?`))) return;
  try { await api.del(`/api/events/${event.id}`); toast('Event deleted'); if (onDone) await onDone(); }
  catch (err) { toast(err.message, 'error'); }
}

export const eventLabel = cat => (EVENT_CATEGORIES.find(c => c.value === cat) || { label: title(cat) }).label;
