// Login / registration page.
import { api } from './api.js';

const $ = s => document.querySelector(s);
const forms = { login: $('#loginForm'), register: $('#registerForm') };
const tabs = { login: $('#tabLogin'), register: $('#tabRegister') };

function show(which) {
  Object.keys(forms).forEach(k => { forms[k].classList.toggle('hidden', k !== which); tabs[k].classList.toggle('on', k === which); });
}
tabs.login.addEventListener('click', () => show('login'));
tabs.register.addEventListener('click', () => show('register'));

function wire(form, errorBox, url) {
  form.addEventListener('submit', async e => {
    e.preventDefault();
    form.querySelectorAll('[data-error-for]').forEach(s => { s.textContent = ''; });
    errorBox.classList.add('hidden');
    const data = Object.fromEntries(new FormData(form).entries());
    const btn = form.querySelector('button[type=submit]');
    btn.disabled = true;
    try {
      const user = await api.post(url, data);
      try { localStorage.setItem('lifegrid.theme', user.theme); } catch (x) { /* ignore */ }
      window.location.href = '/';
    } catch (err) {
      btn.disabled = false;
      Object.entries(err.fieldErrors || {}).forEach(([k, msg]) => { const s = form.querySelector(`[data-error-for="${k}"]`); if (s) s.textContent = msg; });
      errorBox.textContent = err.message;
      errorBox.classList.remove('hidden');
    }
  });
}
wire(forms.login, $('#loginError'), '/api/auth/login');
wire(forms.register, $('#registerError'), '/api/auth/register');

// Already signed in? Go straight to the planner.
api.get('/api/auth/me').then(() => { window.location.href = '/'; }).catch(() => { /* not signed in */ });
