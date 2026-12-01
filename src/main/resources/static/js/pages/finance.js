// Expenses & income: monthly overview, daily view, filters, search and CRUD.
import { api, qs } from '../api.js';
import { html, raw, render, empty, money, progress, fmtShort, monthOf, shiftMonth, monthLabel, todayYmd, debounce, loading } from '../ui.js';
import { expenseForm, incomeForm, deleteTransaction, financeMeta } from '../forms.js';

export async function mount(root) {
  const meta = await financeMeta();
  const f = { month: monthOf(todayYmd()), date: '', type: '', category: '', q: '' };
  let txns = [];
  const categories = [...new Set([...meta.expenseCategories, ...meta.incomeCategories])];

  render(root, html`<div class="page-head"><h1>💸 Expenses & Income</h1><span class="sub">know where it goes</span>
      <div class="right row"><button class="btn" id="addExp">＋ Expense</button><button class="btn soft" id="addInc">＋ Income</button></div></div>
    <div class="row" style="margin-bottom:16px"><button class="btn ghost sm" id="prev">‹</button><h2 id="monthTitle" style="min-width:170px;text-align:center"></h2><button class="btn ghost sm" id="next">›</button></div>
    <div id="summary"></div>
    <div class="card">
      <div class="filters">
        <input type="search" id="q" placeholder="Search transactions…" aria-label="Search">
        <input type="date" id="date" title="Show a single day" aria-label="Day">
        <select id="type" aria-label="Type"><option value="">Expenses & income</option><option value="EXPENSE">Expenses only</option><option value="INCOME">Income only</option></select>
        <select id="category" aria-label="Category"><option value="">All categories</option>${categories.map(c => html`<option>${c}</option>`)}</select>
        <button class="btn ghost sm" id="clear">Clear</button>
      </div>
      <div id="list">${loading('Loading transactions…')}</div>
    </div>`);
  const $ = s => root.querySelector(s);

  async function loadSummary() {
    const s = await api.get('/api/finance/summary' + qs({ month: f.month }));
    $('#monthTitle').textContent = monthLabel(f.month);
    const hi = s.highestCategory;
    render($('#summary'), html`<div class="grid-stats">
      <div class="stat tint-sage"><div class="label">Income</div><div class="value">${money(s.totalIncome)}</div></div>
      <div class="stat tint-pink"><div class="label">Expenses</div><div class="value">${money(s.totalExpenses)}</div></div>
      <div class="stat tint-yellow"><div class="label">Remaining balance</div><div class="value" style="color:${Number(s.balance) < 0 ? 'var(--danger)' : 'inherit'}">${money(s.balance)}</div><div class="note">income − expenses</div></div>
      <div class="stat tint-lavender"><div class="label">Top spending</div><div class="value">${hi ? hi.category : '—'}</div><div class="note">${hi ? `${money(hi.amount)} · ${hi.percent}% of spending` : 'No expenses yet'}</div></div>
    </div>
    ${s.categoryBreakdown.length ? html`<div class="card" style="margin-bottom:20px"><div class="card-head"><h2>Where the money went</h2></div>
      ${s.categoryBreakdown.map(c => html`<div style="margin-bottom:10px"><div class="kv"><span>${c.category}</span><span><b>${money(c.amount)}</b> <span class="muted small">${c.percent}%</span></span></div>${progress(c.percent, 'pink')}</div>`)}</div>` : ''}`);
  }

  async function loadList() {
    const list = $('#list');
    try {
      txns = await api.get('/api/finance/transactions' + qs({ month: f.month, date: f.date, type: f.type, category: f.category, q: f.q }));
      if (!txns.length) { render(list, empty('🧾', 'No transactions found', f.date || f.q || f.type || f.category ? 'Try clearing the filters.' : 'Add an expense or income to get started.')); return; }
      render(list, html`${txns.map(t => html`<div class="item">
        <div class="avatar" style="background:${t.type === 'EXPENSE' ? 'var(--pink)' : 'var(--sage)'}">${t.type === 'EXPENSE' ? '↓' : '↑'}</div>
        <div class="body"><div class="title">${t.title}</div>
          <div class="meta"><span>📅 ${fmtShort(t.date)}</span><span class="chip cat">${t.category}</span>${t.paymentMethod ? html`<span>${t.paymentMethod}</span>` : ''}${t.notes ? html`<span>“${t.notes}”</span>` : ''}</div></div>
        <div style="font-weight:800;white-space:nowrap;color:${t.type === 'EXPENSE' ? 'var(--danger)' : 'var(--sage-deep)'}">${t.type === 'EXPENSE' ? '−' : '+'}${money(t.amount)}</div>
        <div class="actions"><button class="icon-btn" data-edit="${t.type}-${t.id}" title="Edit">✏️</button><button class="icon-btn" data-del="${t.type}-${t.id}" title="Delete">🗑️</button></div></div>`)}`);
    } catch (err) { render(list, empty('🙈', 'Could not load transactions', err.message)); }
  }
  const refresh = () => Promise.all([loadSummary(), loadList()]);
  const find = key => { const [type, id] = key.split('-'); return txns.find(t => t.type === type && t.id === Number(id)); };

  root.addEventListener('click', e => {
    const b = e.target.closest('button'); if (!b) return;
    if (b.dataset.edit) {
      const t = find(b.dataset.edit);
      if (t.type === 'EXPENSE') expenseForm({ expense: { ...t }, onDone: refresh });
      else incomeForm({ income: { id: t.id, source: t.title, amount: t.amount, category: t.category, date: t.date, notes: t.notes }, onDone: refresh });
    } else if (b.dataset.del) { const t = find(b.dataset.del); deleteTransaction(t.type, t.id, t.title, refresh); }
  });
  $('#addExp').addEventListener('click', () => expenseForm({ date: f.date || (f.month === monthOf(todayYmd()) ? todayYmd() : f.month + '-01'), onDone: refresh }));
  $('#addInc').addEventListener('click', () => incomeForm({ date: f.date || (f.month === monthOf(todayYmd()) ? todayYmd() : f.month + '-01'), onDone: refresh }));
  $('#prev').addEventListener('click', () => { f.month = shiftMonth(f.month, -1); f.date = ''; $('#date').value = ''; refresh(); });
  $('#next').addEventListener('click', () => { f.month = shiftMonth(f.month, 1); f.date = ''; $('#date').value = ''; refresh(); });
  $('#q').addEventListener('input', debounce(e => { f.q = e.target.value; loadList(); }, 300));
  $('#date').addEventListener('change', e => { f.date = e.target.value; if (f.date) { f.month = f.date.slice(0, 7); loadSummary(); } loadList(); });
  ['type', 'category'].forEach(k => $('#' + k).addEventListener('change', e => { f[k] = e.target.value; loadList(); }));
  $('#clear').addEventListener('click', () => { Object.assign(f, { date: '', type: '', category: '', q: '' }); ['q', 'date', 'type', 'category'].forEach(k => { $('#' + k).value = ''; }); loadList(); });

  await refresh();
}
