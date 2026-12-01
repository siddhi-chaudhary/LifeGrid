// Budget & savings: monthly limits with usage indicators, plus savings goals.
import { api, qs } from '../api.js';
import { html, raw, render, empty, money, progress, formModal, confirmDialog, toast, fmtShort, monthOf, shiftMonth, monthLabel, todayYmd, title } from '../ui.js';
import { financeMeta } from '../forms.js';

const TONE = { OK: 'sage', WARNING: 'yellow', REACHED: 'peach', EXCEEDED: 'danger' };

function levelMessage(i) {
  switch (i.level) {
    case 'EXCEEDED': return html`<div class="alert exceeded">🚨 Over budget by ${money(-i.remaining)}</div>`;
    case 'REACHED': return html`<div class="alert reached">⚠️ Budget fully used — nothing left</div>`;
    case 'WARNING': return html`<div class="alert warning">🌤️ ${i.percentUsed}% used — ${money(i.remaining)} left</div>`;
    default: return '';
  }
}

export async function mount(root) {
  const meta = await financeMeta();
  let month = monthOf(todayYmd());
  let overview = null;
  let savings = [];

  render(root, html`<div class="page-head"><h1>🐷 Budget & Savings</h1><span class="sub">give every rupee a job</span></div>
    <div class="row" style="margin-bottom:16px"><button class="btn ghost sm" id="prev">‹</button><h2 id="monthTitle" style="min-width:170px;text-align:center"></h2><button class="btn ghost sm" id="next">›</button></div>
    <div class="grid-2"><div id="budget"></div><div id="savings"></div></div>`);
  const $ = s => root.querySelector(s);

  function renderBudget() {
    $('#monthTitle').textContent = monthLabel(month);
    const o = overview;
    const line = (i, label) => html`<div class="budget-line">
      <div class="kv"><b>${label}</b><span>${money(i.spent)} <span class="muted">of ${money(i.limit)}</span></span></div>
      ${progress(i.percentUsed, TONE[i.level])}
      <div class="kv small muted"><span>${i.percentUsed}% used</span><span>${i.remaining < 0 ? 'over by ' + money(-i.remaining) : money(i.remaining) + ' remaining'}</span></div>
      ${levelMessage(i)}
      <div class="row" style="margin-top:6px"><button class="btn ghost sm" data-set="${i.category}">Change limit</button><button class="btn ghost sm" data-remove="${i.id}">Remove</button></div></div>`;
    render($('#budget'), html`<div class="card tint-yellow taped">
      <div class="card-head"><h2>Monthly budget</h2><button class="btn ghost sm right" data-copy>Copy last month</button></div>
      ${o.overall ? line(o.overall, 'Overall budget') : html`<div class="empty" style="padding:10px"><div class="sticker">👛</div><h3>No overall budget for ${monthLabel(month)}</h3>
        <p>You have spent ${money(o.totalSpent)} so far.</p><button class="btn" data-set="ALL">Set monthly budget</button></div>`}
      <hr class="divider">
      <div class="card-head"><h2 style="font-size:1.1rem">Category limits</h2><button class="btn soft sm right" data-set="">＋ Category limit</button></div>
      ${o.categories.length ? o.categories.map(c => line(c, c.category)) : html`<p class="small muted">Set limits for categories like Food or Shopping to see where you are overspending.</p>`}
    </div>`);
  }

  function renderSavings() {
    render($('#savings'), html`<div class="card tint-sage">
      <div class="card-head"><h2>🎀 Savings goals</h2><button class="btn sm right" data-newsave>＋ New goal</button></div>
      ${savings.length === 0 ? empty('🐖', 'No savings goals yet', 'Save for a purchase or an emergency fund.') : savings.map(s => html`<div class="budget-line">
        <div class="kv"><b>${s.name}</b><span>${s.progressPercent}%</span></div>
        ${progress(s.progressPercent, s.reached ? 'sage' : 'pink')}
        <div class="kv small muted"><span>${money(s.savedAmount)} saved of ${money(s.targetAmount)}</span><span>${s.reached ? '🎉 Goal reached!' : money(s.remaining) + ' to go'}</span></div>
        ${s.targetDate ? html`<div class="small muted">🗓️ by ${fmtShort(s.targetDate)}</div>` : ''}
        <div class="row" style="margin-top:6px"><button class="btn soft sm" data-adjust="${s.id}" data-mode="ADD">＋ Add</button><button class="btn ghost sm" data-adjust="${s.id}" data-mode="WITHDRAW">− Withdraw</button>
          <button class="btn ghost sm" data-adjust="${s.id}" data-mode="SET">Set amount</button><button class="icon-btn" data-editsave="${s.id}" title="Edit">✏️</button><button class="icon-btn" data-delsave="${s.id}" title="Delete">🗑️</button></div></div>`)}
    </div>`);
  }

  async function load() {
    [overview, savings] = await Promise.all([api.get('/api/budgets' + qs({ month })), api.get('/api/savings-goals')]);
    renderBudget(); renderSavings();
  }

  function setLimit(category) {
    const usedCats = new Set((overview.categories || []).map(c => c.category));
    const choices = category === '' ? meta.expenseCategories.filter(c => !usedCats.has(c)) : null;
    if (choices && !choices.length) { toast('Every category already has a limit — use “Change limit”.', 'error'); return; }
    const current = category === 'ALL' ? overview.overall : (overview.categories || []).find(c => c.category === category);
    formModal({
      title: category === 'ALL' ? `Overall budget — ${monthLabel(month)}` : category ? `${category} limit` : 'New category limit',
      values: { category: category || choices[0], limitAmount: current ? current.limit : null }, submitLabel: 'Save budget',
      fields: [
        ...(category === '' ? [{ name: 'category', label: 'Category', type: 'select', full: true, options: choices.map(c => ({ value: c, label: c })) }] : []),
        { name: 'limitAmount', label: 'Monthly limit', type: 'number', required: true, min: '0.01', step: '0.01', full: true },
      ],
      onSubmit: async v => {
        overview = await api.put('/api/budgets', { month, category: category === '' ? v.category : category, limitAmount: v.limitAmount });
        toast('Budget saved'); renderBudget();
      },
    });
  }

  function savingsForm(goal) {
    formModal({
      title: goal ? 'Edit savings goal' : 'New savings goal', submitLabel: goal ? 'Save changes' : 'Create goal',
      values: goal ? { name: goal.name, targetAmount: goal.targetAmount, savedAmount: goal.savedAmount, targetDate: goal.targetDate } : {},
      fields: [
        { name: 'name', label: 'Goal name', required: true, full: true, maxlength: 100, placeholder: 'Emergency fund' },
        { name: 'targetAmount', label: 'Target amount', type: 'number', required: true, min: '0.01', step: '0.01' },
        { name: 'savedAmount', label: 'Already saved', type: 'number', min: '0', step: '0.01' },
        { name: 'targetDate', label: 'Target date (optional)', type: 'date', full: true },
      ],
      onSubmit: async v => {
        if (goal) await api.put(`/api/savings-goals/${goal.id}`, v); else await api.post('/api/savings-goals', v);
        toast('Savings goal saved'); await load();
      },
    });
  }

  function adjust(goal, mode) {
    const label = { ADD: 'Add savings', WITHDRAW: 'Withdraw savings', SET: 'Set saved amount' }[mode];
    formModal({
      title: `${label} — ${goal.name}`, submitLabel: label, values: mode === 'SET' ? { amount: goal.savedAmount } : {},
      fields: [{ name: 'amount', label: mode === 'SET' ? 'Total saved so far' : 'Amount', type: 'number', required: true, min: '0', step: '0.01', full: true }],
      onSubmit: async v => { await api.patch(`/api/savings-goals/${goal.id}/saved`, { mode, amount: v.amount }); toast('Savings updated'); await load(); },
    });
  }

  root.addEventListener('click', async e => {
    const b = e.target.closest('button'); if (!b) return;
    const d = b.dataset;
    try {
      if (d.set !== undefined) setLimit(d.set);
      else if (d.remove) { if (await confirmDialog('Remove this budget limit?', { confirmLabel: 'Remove' })) { overview = await api.del(`/api/budgets/${d.remove}`); renderBudget(); toast('Budget removed'); } }
      else if (d.copy !== undefined) { overview = await api.post(`/api/budgets/copy-previous${qs({ month })}`); renderBudget(); toast('Copied from last month'); }
      else if (d.newsave !== undefined) savingsForm(null);
      else if (d.editsave) savingsForm(savings.find(s => s.id === Number(d.editsave)));
      else if (d.delsave) { const s = savings.find(x => x.id === Number(d.delsave)); if (await confirmDialog(`Delete the savings goal “${s.name}”?`)) { await api.del(`/api/savings-goals/${s.id}`); toast('Goal deleted'); await load(); } }
      else if (d.adjust) adjust(savings.find(s => s.id === Number(d.adjust)), d.mode);
    } catch (err) { toast(err.message, 'error'); }
  });
  $('#prev').addEventListener('click', async () => { month = shiftMonth(month, -1); await load(); });
  $('#next').addEventListener('click', async () => { month = shiftMonth(month, 1); await load(); });

  await load();
}
