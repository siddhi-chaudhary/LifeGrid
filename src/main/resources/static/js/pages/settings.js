// Profile, preferences, password and account.
import { api } from '../api.js';
import { html, raw, render, toast, formModal, fmtLong } from '../ui.js';
import { session, applyUser } from '../app.js';

const CURRENCIES = [['INR', '₹ Indian Rupee (INR)'], ['USD', '$ US Dollar (USD)'], ['EUR', '€ Euro (EUR)'], ['GBP', '£ Pound Sterling (GBP)']];

export async function mount(root) {
  const u = session.user;
  render(root, html`<div class="page-head"><h1>⚙️ Settings</h1><span class="sub">make it yours</span></div>
    <div class="grid-2"><div>
      <form class="card tint-lavender stack" id="profile"><h2>👤 Profile</h2>
        <label class="field"><span>Name</span><input type="text" name="name" value="${u.name}" required maxlength="100"><small class="field-error" data-error-for="name"></small></label>
        <label class="field"><span>Email</span><input type="email" value="${u.email}" disabled></label>
        <div class="small muted">Member since ${fmtLong(u.createdAt.slice(0, 10))}</div>
        <div class="form-error hidden" data-err></div><div><button class="btn" type="submit">Save profile</button></div></form>
      <form class="card tint-peach stack" id="prefs" style="margin-top:20px"><h2>🎨 Preferences</h2>
        <label class="field"><span>Theme</span><select name="theme"><option value="light" ${raw(u.theme === 'light' ? 'selected' : '')}>Light — cozy paper</option><option value="dark" ${raw(u.theme === 'dark' ? 'selected' : '')}>Dark — midnight planner</option></select></label>
        <label class="field"><span>Currency</span><select name="currency">${CURRENCIES.map(([k, l]) => html`<option value="${k}" ${raw(u.currency === k ? 'selected' : '')}>${l}</option>`)}</select></label>
        <div class="form-error hidden" data-err></div><div><button class="btn" type="submit">Save preferences</button></div></form>
    </div><div>
      <form class="card tint-sage stack" id="pw"><h2>🔒 Change password</h2>
        <label class="field"><span>Current password</span><input type="password" name="currentPassword" autocomplete="current-password" required><small class="field-error" data-error-for="currentPassword"></small></label>
        <label class="field"><span>New password</span><input type="password" name="newPassword" autocomplete="new-password" required><span class="hint">8+ characters with at least one letter and one number</span><small class="field-error" data-error-for="newPassword"></small></label>
        <div class="form-error hidden" data-err></div><div><button class="btn" type="submit">Update password</button></div></form>
      <div class="card stack" style="margin-top:20px"><h2>🗑️ Account</h2>
        <p class="small muted" style="margin:0">Deleting your account permanently removes your tasks, habits, money records, goals, events, notes and journal. This cannot be undone.</p>
        <div><button class="btn danger" id="deleteAcc">Delete my account</button></div></div>
    </div></div>`);

  async function submit(form, call, okMessage) {
    form.querySelectorAll('[data-error-for]').forEach(s => { s.textContent = ''; });
    const box = form.querySelector('[data-err]'); box.classList.add('hidden');
    const btn = form.querySelector('button[type=submit]'); btn.disabled = true;
    try { await call(Object.fromEntries(new FormData(form).entries())); toast(okMessage); }
    catch (err) {
      Object.entries(err.fieldErrors || {}).forEach(([k, m]) => { const s = form.querySelector(`[data-error-for="${k}"]`); if (s) s.textContent = m; });
      box.textContent = err.message; box.classList.remove('hidden');
    } finally { btn.disabled = false; }
  }
  const q = s => root.querySelector(s);
  q('#profile').addEventListener('submit', e => { e.preventDefault(); submit(e.target, async d => applyUser(await api.put('/api/settings/profile', { name: d.name })), 'Profile saved'); });
  q('#prefs').addEventListener('submit', e => { e.preventDefault(); submit(e.target, async d => applyUser(await api.put('/api/settings/preferences', d)), 'Preferences saved'); });
  q('#pw').addEventListener('submit', e => { e.preventDefault(); const f = e.target;
    submit(f, async d => { await api.put('/api/settings/password', d); f.reset(); }, 'Password changed'); });
  q('#deleteAcc').addEventListener('click', () => formModal({
    title: 'Delete your account', submitLabel: 'Delete everything', fields: [{ name: 'password', label: 'Enter your password to confirm', type: 'password', required: true, full: true }],
    onSubmit: async v => { await api.del('/api/settings/account', { password: v.password }); window.location.href = '/login.html'; },
  }));
}
