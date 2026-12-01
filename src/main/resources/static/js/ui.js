// Shared UI helpers: safe HTML templating, dates, money, modals, toasts, charts.
export class SafeHtml { constructor(s) { this.s = s; } toString() { return this.s; } }
export const raw = s => new SafeHtml(String(s));
const ESC = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
export const esc = v => String(v).replace(/[&<>"']/g, c => ESC[c]);
const part = v => v instanceof SafeHtml ? v.s
  : Array.isArray(v) ? v.map(part).join('')
  : (v === null || v === undefined || v === false) ? '' : esc(v);
/** Tagged template: every interpolated value is escaped unless it is already SafeHtml. */
export function html(strings, ...vals) {
  let out = '';
  strings.forEach((s, i) => { out += s; if (i < vals.length) out += part(vals[i]); });
  return new SafeHtml(out);
}
export function render(el, safe) { el.innerHTML = safe instanceof SafeHtml ? safe.s : String(safe); }
export const $ = (sel, root = document) => root.querySelector(sel);
export const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
export const debounce = (fn, ms = 300) => { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; };

// ---------- dates (always local time, never toISOString)
export const ymd = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
export const parseYmd = s => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
export const todayYmd = () => ymd(new Date());
export const addDays = (s, n) => { const d = parseYmd(s); d.setDate(d.getDate() + n); return ymd(d); };
export const fmtLong = s => parseYmd(s).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
export const fmtShort = s => parseYmd(s).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });
export const fmtTime = t => t ? String(t).slice(0, 5) : '';
export const monthOf = s => s.slice(0, 7);
export const shiftMonth = (m, n) => { const [y, mo] = m.split('-').map(Number); const d = new Date(y, mo - 1 + n, 1); return ymd(d).slice(0, 7); };
export const monthLabel = m => { const [y, mo] = m.split('-').map(Number); return new Date(y, mo - 1, 1).toLocaleDateString('en-IN', { month: 'long', year: 'numeric' }); };
export const monthStart = m => m + '-01';
export const monthEnd = m => { const [y, mo] = m.split('-').map(Number); return ymd(new Date(y, mo, 0)); };
/** Monday on or before the given date. */
export const weekStart = s => { const d = parseYmd(s); d.setDate(d.getDate() - ((d.getDay() + 6) % 7)); return ymd(d); };
export function relativeDay(s) {
  const t = todayYmd();
  if (s === t) return 'Today';
  if (s === addDays(t, 1)) return 'Tomorrow';
  if (s === addDays(t, -1)) return 'Yesterday';
  return '';
}

// ---------- money
const LOCALES = { INR: 'en-IN', USD: 'en-US', EUR: 'de-DE', GBP: 'en-GB' };
let currency = 'INR';
export const setCurrency = c => { currency = c || 'INR'; };
export const getCurrency = () => currency;
export function money(n) {
  const v = Number(n || 0);
  return new Intl.NumberFormat(LOCALES[currency] || 'en-IN', { style: 'currency', currency, minimumFractionDigits: Number.isInteger(v) ? 0 : 2, maximumFractionDigits: 2 }).format(v);
}

// ---------- moods
export const MOODS = [
  { key: 'AMAZING', emoji: '🤩', label: 'Amazing' }, { key: 'HAPPY', emoji: '😊', label: 'Happy' },
  { key: 'CALM', emoji: '😌', label: 'Calm' }, { key: 'OKAY', emoji: '😐', label: 'Okay' },
  { key: 'SAD', emoji: '😔', label: 'Sad' }, { key: 'STRESSED', emoji: '😫', label: 'Stressed' },
];
export const moodEmoji = key => (MOODS.find(m => m.key === key) || {}).emoji || '';
export function moodPicker(selected) {
  return html`<div class="moods" role="radiogroup" aria-label="Mood">${MOODS.map(m =>
    html`<button type="button" class="mood ${m.key === selected ? 'on' : ''}" data-mood="${m.key}" role="radio" aria-checked="${m.key === selected}"><span class="e">${m.emoji}</span><span class="l">${m.label}</span></button>`)}</div>`;
}

// ---------- small components
export const empty = (emoji, title, text = '', action = '') =>
  html`<div class="empty"><div class="sticker">${emoji}</div><h3>${title}</h3><p style="margin:0 0 10px">${text}</p>${action ? raw(action) : ''}</div>`;
export const loading = (text = 'Opening your pages…') => html`<div class="loading"><div class="spinner"></div><div>${text}</div></div>`;
export const progress = (pct, tone = '') => {
  const p = Math.max(0, Math.min(100, Math.round(Number(pct) || 0)));
  return html`<div class="progress ${tone}" role="progressbar" aria-valuenow="${p}" aria-valuemin="0" aria-valuemax="100"><div class="bar" style="width:${p}%"></div></div>`;
};
export const ring = (pct, cls = '') => {
  const p = Math.max(0, Math.min(100, Math.round(Number(pct) || 0)));
  return html`<div class="ring ${cls}" style="--p:${p}"><span>${p}%</span></div>`;
};
export const title = s => String(s).replace(/_/g, ' ').toLowerCase().replace(/^\w/, c => c.toUpperCase());

// ---------- toast
export function toast(message, type = 'success') {
  const host = document.getElementById('toasts');
  if (!host) return;
  const el = document.createElement('div');
  el.className = 'toast ' + (type === 'error' ? 'error' : '');
  el.textContent = (type === 'error' ? '⚠️ ' : '✨ ') + message;
  host.appendChild(el);
  setTimeout(() => el.remove(), type === 'error' ? 5000 : 2800);
}

// ---------- modal
export function openModal({ title: heading, body, wide = false }) {
  const backdrop = document.createElement('div');
  backdrop.className = 'modal-backdrop';
  backdrop.innerHTML = `<div class="modal ${wide ? 'wide' : ''}" role="dialog" aria-modal="true"><header><h3></h3><button class="icon-btn" data-close aria-label="Close">✕</button></header><div class="modal-body"></div></div>`;
  backdrop.querySelector('h3').textContent = heading;
  render(backdrop.querySelector('.modal-body'), body);
  const close = () => { backdrop.remove(); document.removeEventListener('keydown', onKey); };
  const onKey = e => { if (e.key === 'Escape') close(); };
  backdrop.addEventListener('mousedown', e => { if (e.target === backdrop) close(); });
  backdrop.querySelector('[data-close]').addEventListener('click', close);
  document.addEventListener('keydown', onKey);
  document.body.appendChild(backdrop);
  const first = backdrop.querySelector('input:not([type=hidden]), textarea, select, button.btn');
  if (first) first.focus();
  return { el: backdrop, body: backdrop.querySelector('.modal-body'), close };
}

export function confirmDialog(message, { confirmLabel = 'Delete', danger = true, heading = 'Are you sure?' } = {}) {
  return new Promise(resolve => {
    const m = openModal({ title: heading, body: html`<p style="margin-top:0">${message}</p>
      <div class="form-actions"><button class="btn ghost" data-no>Cancel</button><button class="btn ${danger ? 'danger' : ''}" data-yes>${confirmLabel}</button></div>` });
    let done = false;
    const finish = v => { if (!done) { done = true; m.close(); resolve(v); } };
    m.el.querySelector('[data-no]').addEventListener('click', () => finish(false));
    m.el.querySelector('[data-yes]').addEventListener('click', () => finish(true));
    m.el.querySelector('[data-close]').addEventListener('click', () => finish(false));
    m.el.addEventListener('mousedown', e => { if (e.target === m.el) finish(false); });
  });
}

// ---------- form modal
function fieldHtml(f, v) {
  const req = f.required ? 'required' : '';
  const label = html`<span>${f.label}${f.required ? ' *' : ''}</span>`;
  const err = html`<small class="field-error" data-error-for="${f.name}"></small>`;
  const hint = f.hint ? html`<span class="hint">${f.hint}</span>` : '';
  const cls = 'field' + (f.full ? ' full' : '');
  const val = v === undefined || v === null ? '' : v;
  switch (f.type) {
    case 'textarea':
      return html`<label class="${cls}">${label}<textarea name="${f.name}" ${raw(req)} maxlength="${f.maxlength || 5000}" placeholder="${f.placeholder || ''}" rows="${f.rows || 3}">${val}</textarea>${hint}${err}</label>`;
    case 'select':
      return html`<label class="${cls}">${label}<select name="${f.name}" ${raw(req)}>${f.options.map(o => {
        const ov = typeof o === 'object' ? o.value : o; const ol = typeof o === 'object' ? o.label : o;
        return html`<option value="${ov}" ${raw(String(ov) === String(val) ? 'selected' : '')}>${ol}</option>`; })}</select>${hint}${err}</label>`;
    case 'checkbox':
      return html`<label class="${cls}" style="flex-direction:row;align-items:center;gap:10px"><input type="checkbox" name="${f.name}" ${raw(v ? 'checked' : '')}><span>${f.label}</span></label>`;
    case 'weekdays': {
      const days = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'];
      const sel = Array.isArray(v) ? v : days;
      return html`<div class="${cls}">${label}<div class="weekdays">${days.map(d =>
        html`<label><input type="checkbox" name="${f.name}" value="${d}" ${raw(sel.includes(d) ? 'checked' : '')}><span>${title(d)}</span></label>`)}</div>${hint}${err}</div>`;
    }
    default: {
      const extra = [f.min !== undefined ? `min="${esc(f.min)}"` : '', f.step !== undefined ? `step="${esc(f.step)}"` : '', f.maxlength ? `maxlength="${f.maxlength}"` : ''].join(' ');
      return html`<label class="${cls}">${label}<input type="${f.type || 'text'}" name="${f.name}" value="${val}" ${raw(req)} ${raw(extra)} placeholder="${f.placeholder || ''}" autocomplete="off">${hint}${err}</label>`;
    }
  }
}

function collect(form, fields) {
  const out = {};
  for (const f of fields) {
    if (f.type === 'weekdays') { out[f.name] = Array.from(form.querySelectorAll(`input[name="${f.name}"]:checked`)).map(i => i.value); continue; }
    const el = form.elements[f.name];
    if (!el) continue;
    if (f.type === 'checkbox') { out[f.name] = el.checked; continue; }
    const raw = el.value;
    if (f.type === 'number') out[f.name] = raw === '' ? null : Number(raw);
    else { const t = raw.trim(); out[f.name] = t === '' ? null : t; }
  }
  return out;
}

/** Generic validated form in a modal. onSubmit(values) may throw ApiError/Error to keep the modal open. */
export function formModal({ title: heading, fields, values = {}, submitLabel = 'Save', onSubmit, wide = false, footerExtra = '' }) {
  const body = html`<form novalidate><div class="form-grid">${fields.map(f => fieldHtml(f, values[f.name]))}</div>
    <div class="form-error hidden" data-form-error></div>
    <div class="form-actions">${footerExtra}<button type="button" class="btn ghost" data-cancel>Cancel</button><button type="submit" class="btn">${submitLabel}</button></div></form>`;
  const m = openModal({ title: heading, body, wide });
  const form = m.el.querySelector('form');
  const errBox = form.querySelector('[data-form-error]');
  form.querySelector('[data-cancel]').addEventListener('click', m.close);
  form.addEventListener('submit', async e => {
    e.preventDefault();
    form.querySelectorAll('[data-error-for]').forEach(s => { s.textContent = ''; });
    errBox.classList.add('hidden');
    if (!form.checkValidity()) { form.reportValidity(); return; }
    const btn = form.querySelector('button[type=submit]');
    btn.disabled = true;
    try {
      await onSubmit(collect(form, fields), m);
      m.close();
    } catch (err) {
      btn.disabled = false;
      const fe = err.fieldErrors || {};
      Object.entries(fe).forEach(([k, msg]) => { const s = form.querySelector(`[data-error-for="${k}"]`); if (s) s.textContent = msg; });
      errBox.textContent = err.message || 'Something went wrong';
      errBox.classList.remove('hidden');
    }
  });
  return m;
}

// ---------- charts
let charts = [];
export const PALETTE = ['#8c72c7', '#dc7f9c', '#e8935f', '#628f60', '#b8932f', '#b9a3e3', '#f2a9bd', '#f4c19a'];
export function chartDefaults() {
  if (!window.Chart) return false;
  const css = getComputedStyle(document.documentElement);
  window.Chart.defaults.color = css.getPropertyValue('--ink-soft').trim();
  window.Chart.defaults.borderColor = css.getPropertyValue('--line').trim();
  window.Chart.defaults.font.family = "'Nunito', system-ui, sans-serif";
  window.Chart.defaults.font.weight = '600';
  return true;
}
export function makeChart(canvas, config) {
  const c = new window.Chart(canvas, config);
  charts.push(c);
  return c;
}
export function destroyCharts() { charts.forEach(c => c.destroy()); charts = []; }
