// Goals & milestones. Progress is derived from completed milestones.
import { api } from '../api.js';
import { html, raw, render, empty, progress, ring, formModal, confirmDialog, toast, fmtShort, title, todayYmd, parseYmd } from '../ui.js';
import { GOAL_CATEGORIES } from '../forms.js';

const STATUSES = [['', 'All'], ['NOT_STARTED', 'Not started'], ['IN_PROGRESS', 'In progress'], ['COMPLETED', 'Completed'], ['ON_HOLD', 'On hold']];
const TONE = { NOT_STARTED: '', IN_PROGRESS: 'peach', COMPLETED: 'sage', ON_HOLD: 'yellow' };

export async function mount(root) {
  let goals = [];
  let filter = '';

  render(root, html`<div class="page-head"><h1>🎯 Goals</h1><span class="sub">big dreams, small milestones</span><button class="btn right" id="newGoal">＋ New goal</button></div>
    <div class="tabs" id="tabs"></div><div id="list"></div>`);
  const $ = s => root.querySelector(s);

  function daysLeft(g) {
    if (!g.targetDate || g.status === 'COMPLETED') return '';
    const diff = Math.round((parseYmd(g.targetDate) - parseYmd(todayYmd())) / 86400000);
    if (diff < 0) return html`<span class="chip late">${-diff} day${diff === -1 ? '' : 's'} overdue</span>`;
    if (diff === 0) return html`<span class="chip medium">Due today</span>`;
    return html`<span>${diff} day${diff === 1 ? '' : 's'} left</span>`;
  }

  function draw() {
    render($('#tabs'), html`${STATUSES.map(([k, l]) => html`<button class="chip ${filter === k ? 'active' : ''}" data-filter="${k}">${l}</button>`)}`);
    const shown = goals.filter(g => !filter || g.status === filter);
    if (!shown.length) {
      render($('#list'), html`<div class="card">${empty('🌟', goals.length ? 'No goals with this status' : 'No goals yet', 'Dream something worth working towards.', goals.length ? '' : '<button class="btn" data-newgoal>Create your first goal</button>')}</div>`);
      return;
    }
    render($('#list'), html`<div class="grid-auto" style="grid-template-columns:repeat(auto-fill,minmax(320px,1fr))">${shown.map(g => html`<div class="card taped ${g.status === 'COMPLETED' ? 'tint-sage' : ''}">
      <div class="card-head"><h2>${g.title}</h2><div class="right row" style="gap:0"><button class="icon-btn" data-edit="${g.id}" title="Edit">✏️</button><button class="icon-btn" data-del="${g.id}" title="Delete">🗑️</button></div></div>
      ${g.description ? html`<p class="small muted" style="margin-top:-6px">${g.description}</p>` : ''}
      <div class="tag-row" style="margin-bottom:12px"><span class="chip cat">${g.category}</span>
        <select data-status="${g.id}" class="mini" style="width:auto!important" aria-label="Status">${STATUSES.slice(1).map(([k, l]) => html`<option value="${k}" ${raw(k === g.status ? 'selected' : '')}>${l}</option>`)}</select>
        ${g.targetDate ? html`<span class="chip">🗓️ ${fmtShort(g.targetDate)}</span>` : ''}${daysLeft(g)}</div>
      <div class="row" style="gap:14px;margin-bottom:10px">${ring(g.progressPercent, 'sm')}<div style="flex:1">${progress(g.progressPercent, TONE[g.status])}<div class="small muted" style="margin-top:4px">${g.milestonesTotal ? `${g.milestonesDone} of ${g.milestonesTotal} milestones` : 'Add milestones to track progress'}</div></div></div>
      ${g.milestones.map(m => html`<div class="item ${m.completed ? 'done' : ''}" style="padding:4px 6px"><button class="check ${m.completed ? 'on' : ''}" data-ms="${g.id}:${m.id}" aria-label="Toggle milestone">✓</button>
        <div class="body"><div class="title" style="font-weight:600">${m.title}</div></div><div class="actions"><button class="icon-btn" data-msdel="${g.id}:${m.id}" title="Remove">✕</button></div></div>`)}
      <form data-addms="${g.id}" class="row" style="margin-top:8px;flex-wrap:nowrap"><input type="text" name="title" placeholder="New milestone…" maxlength="150" required aria-label="New milestone"><button class="btn soft sm" type="submit">Add</button></form>
    </div>`)}</div>`);
  }

  async function load() { goals = await api.get('/api/goals'); draw(); }
  const replace = g => { goals = goals.map(x => x.id === g.id ? g : x); draw(); };

  function goalForm(goal) {
    const v = goal || { category: 'General', status: 'NOT_STARTED' };
    formModal({
      title: goal ? 'Edit goal' : 'New goal', wide: true, values: v, submitLabel: goal ? 'Save changes' : 'Create goal',
      fields: [
        { name: 'title', label: 'Goal', required: true, full: true, maxlength: 150, placeholder: 'Complete Java DSA' },
        { name: 'description', label: 'Description', type: 'textarea', full: true, rows: 2 },
        { name: 'category', label: 'Category', type: 'select', options: (GOAL_CATEGORIES.includes(v.category) ? GOAL_CATEGORIES : [...GOAL_CATEGORIES, v.category]).map(c => ({ value: c, label: c })) },
        { name: 'targetDate', label: 'Target date', type: 'date' },
        { name: 'status', label: 'Status', type: 'select', full: true, options: STATUSES.slice(1).map(([value, label]) => ({ value, label })) },
      ],
      onSubmit: async values => {
        if (goal) await api.put(`/api/goals/${goal.id}`, values); else await api.post('/api/goals', values);
        toast(goal ? 'Goal updated' : 'Goal created'); await load();
      },
    });
  }

  root.addEventListener('click', async e => {
    const b = e.target.closest('button'); if (!b) return;
    const d = b.dataset;
    try {
      if (d.filter !== undefined) { filter = d.filter; draw(); }
      else if (d.newgoal !== undefined) goalForm(null);
      else if (d.edit) goalForm(goals.find(g => g.id === Number(d.edit)));
      else if (d.del) { const g = goals.find(x => x.id === Number(d.del)); if (await confirmDialog(`Delete the goal “${g.title}” and its milestones?`)) { await api.del(`/api/goals/${g.id}`); toast('Goal deleted'); await load(); } }
      else if (d.ms) {
        const [gid, mid] = d.ms.split(':').map(Number);
        const m = goals.find(g => g.id === gid).milestones.find(x => x.id === mid);
        replace(await api.put(`/api/goals/${gid}/milestones/${mid}`, { title: m.title, completed: !m.completed }));
      } else if (d.msdel) { const [gid, mid] = d.msdel.split(':').map(Number); replace(await api.del(`/api/goals/${gid}/milestones/${mid}`)); }
    } catch (err) { toast(err.message, 'error'); }
  });
  root.addEventListener('submit', async e => {
    const form = e.target.closest('[data-addms]'); if (!form) return;
    e.preventDefault();
    try { replace(await api.post(`/api/goals/${form.dataset.addms}/milestones`, { title: form.title.value.trim(), completed: false })); }
    catch (err) { toast(err.message, 'error'); }
  });
  root.addEventListener('change', async e => {
    if (!e.target.dataset.status) return;
    const g = goals.find(x => x.id === Number(e.target.dataset.status));
    try { replace(await api.put(`/api/goals/${g.id}`, { title: g.title, description: g.description, category: g.category, targetDate: g.targetDate, status: e.target.value })); }
    catch (err) { toast(err.message, 'error'); await load(); }
  });
  $('#newGoal').addEventListener('click', () => goalForm(null));
  await load();
}
