// Analytics: every number and chart is computed on the server from stored records.
import { api, qs } from '../api.js';
import { html, raw, render, ring, progress, empty, money, monthOf, shiftMonth, monthLabel, todayYmd, makeChart, chartDefaults, destroyCharts, PALETTE, fmtShort } from '../ui.js';

export async function mount(root) {
  let month = monthOf(todayYmd());
  render(root, html`<div class="page-head"><h1>📊 Analytics</h1><span class="sub">your month at a glance</span></div>
    <div class="row" style="margin-bottom:16px"><button class="btn ghost sm" id="prev">‹</button><h2 id="label" style="min-width:170px;text-align:center"></h2><button class="btn ghost sm" id="next">›</button></div>
    <div id="body"></div>`);
  const $ = s => root.querySelector(s);

  async function load() {
    $('#label').textContent = monthLabel(month);
    destroyCharts();
    const body = $('#body');
    body.innerHTML = '<div class="loading"><div class="spinner"></div></div>';
    let a;
    try { a = await api.get('/api/analytics' + qs({ month, today: todayYmd() })); }
    catch (err) { render(body, empty('🙈', 'Could not load analytics', err.message)); return; }
    const p = a.productivity; const h = a.habits; const fin = a.finance;
    render(body, html`${window.Chart ? '' : html`<div class="card" style="margin-bottom:16px">Charts need the Chart.js library from the internet; the numbers below still work.</div>`}
      <h2 class="section-title" style="margin-top:0">Productivity</h2>
      <div class="grid-stats">
        <div class="stat tint-lavender"><div class="label">Completion</div><div class="row">${ring(p.completionPercent, 'sm')}</div></div>
        <div class="stat"><div class="label">Total tasks</div><div class="value">${p.totalTasks}</div></div>
        <div class="stat tint-sage"><div class="label">Completed</div><div class="value">${p.completedTasks}</div></div>
        <div class="stat tint-yellow"><div class="label">Pending</div><div class="value">${p.pendingTasks}</div></div></div>
      <div class="grid-2" style="margin-bottom:20px"><div class="card"><div class="card-head"><h2>Daily tasks</h2></div><canvas id="cDaily" height="140"></canvas></div>
        <div class="card"><div class="card-head"><h2>Weekly completion %</h2></div><canvas id="cWeekly" height="200"></canvas></div></div>

      <h2 class="section-title">Habits</h2>
      <div class="grid-2" style="margin-bottom:20px"><div class="card tint-sage"><div class="card-head"><h2>Habit completion</h2>${ring(h.completionPercent, 'sm')}</div>
        ${h.habits.length === 0 ? empty('🌱', 'No habits yet', 'Create a habit to see streaks and consistency.') : html`<div class="table-wrap"><table class="grid" style="border-spacing:0 6px"><thead><tr><th style="text-align:left">Habit</th><th>This month</th><th>🔥 Streak</th><th>🏆 Best</th></tr></thead><tbody>
          ${h.habits.map(x => html`<tr><td class="name">${x.name}</td><td><b>${x.monthlyPercent}%</b> <span class="muted small">${x.completed}/${x.scheduled}</span></td><td>${x.currentStreak}</td><td>${x.longestStreak}</td></tr>`)}</tbody></table></div>`}</div>
        <div class="card"><div class="card-head"><h2>Weekly consistency</h2></div><canvas id="cHabits" height="200"></canvas></div></div>

      <h2 class="section-title">Finance</h2>
      <div class="grid-stats">
        <div class="stat tint-pink"><div class="label">Expenses</div><div class="value">${money(fin.expenses)}</div></div>
        <div class="stat tint-sage"><div class="label">Income</div><div class="value">${money(fin.income)}</div></div>
        <div class="stat tint-yellow"><div class="label">Balance</div><div class="value">${money(fin.balance)}</div></div>
        <div class="stat tint-lavender"><div class="label">Remaining budget</div>${fin.budget === null || fin.budget === undefined
          ? html`<div class="value">—</div><div class="note"><a href="#/budget">Set a monthly budget</a></div>`
          : html`<div class="value" style="color:${Number(fin.remainingBudget) < 0 ? 'var(--danger)' : 'inherit'}">${money(fin.remainingBudget)}</div><div class="note">of ${money(fin.budget)}</div>`}</div></div>
      <div class="grid-2"><div class="card"><div class="card-head"><h2>Spending by category</h2></div>
          ${fin.categories.length ? html`<canvas id="cCats" height="200"></canvas>` : empty('🧾', 'No expenses this month', '')}</div>
        <div class="card"><div class="card-head"><h2>Spending trend</h2></div><canvas id="cTrend" height="200"></canvas></div></div>`);
    if (!chartDefaults()) return;

    const css = getComputedStyle(document.documentElement);
    const c = n => css.getPropertyValue(n).trim();
    const label = d => String(Number(d.date.slice(8)));
    makeChart($('#cDaily'), { type: 'bar', data: { labels: p.daily.map(label), datasets: [
      { label: 'Planned', data: p.daily.map(d => d.total), backgroundColor: c('--lavender'), borderRadius: 6 },
      { label: 'Completed', data: p.daily.map(d => d.completed), backgroundColor: c('--sage-deep'), borderRadius: 6 }] },
      options: { plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true, ticks: { precision: 0 } } } } });
    makeChart($('#cWeekly'), { type: 'bar', data: { labels: p.weekly.map(w => 'Days ' + w.label), datasets: [{ label: 'Completed %', data: p.weekly.map(w => w.percent), backgroundColor: PALETTE[0], borderRadius: 8 }] },
      options: { plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, max: 100 } } } });
    makeChart($('#cHabits'), { type: 'line', data: { labels: h.weeklyConsistency.map(w => 'Days ' + w.label), datasets: [{ label: 'Consistency %', data: h.weeklyConsistency.map(w => w.percent), borderColor: c('--sage-deep'), backgroundColor: c('--sage'), fill: true, tension: .35, pointRadius: 5 }] },
      options: { plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, max: 100 } } } });
    if (fin.categories.length) makeChart($('#cCats'), { type: 'doughnut', data: { labels: fin.categories.map(x => x.category), datasets: [{ data: fin.categories.map(x => Number(x.amount)), backgroundColor: PALETTE, borderColor: c('--card'), borderWidth: 3 }] },
      options: { plugins: { legend: { position: 'bottom' } } } });
    makeChart($('#cTrend'), { type: 'bar', data: { labels: fin.trend.map(t => monthLabel(t.month).replace(/ \d{4}$/, '')), datasets: [
      { label: 'Expenses', data: fin.trend.map(t => Number(t.expenses)), backgroundColor: PALETTE[1], borderRadius: 6 },
      { label: 'Income', data: fin.trend.map(t => Number(t.income)), backgroundColor: PALETTE[3], borderRadius: 6 }] },
      options: { plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true } } } });
  }

  $('#prev').addEventListener('click', () => { month = shiftMonth(month, -1); load(); });
  $('#next').addEventListener('click', () => { month = shiftMonth(month, 1); load(); });
  await load();
}
