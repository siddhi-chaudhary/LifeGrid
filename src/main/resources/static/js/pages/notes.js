// Notes and the daily journal (one journal entry per date, shared with My Day).
import { api, qs } from '../api.js';
import { html, raw, render, empty, formModal, confirmDialog, toast, moodPicker, moodEmoji, fmtLong, fmtShort, addDays, todayYmd, debounce } from '../ui.js';
import { NOTE_CATEGORIES } from '../forms.js';

export async function mount(root) {
  let tab = 'notes';
  render(root, html`<div class="page-head"><h1>📓 Notes & Journal</h1><span class="sub">thoughts worth keeping</span></div>
    <div class="tabs"><button class="chip" data-tab="notes">Notes</button><button class="chip" data-tab="journal">Daily journal</button></div><div id="view"></div>`);
  const view = root.querySelector('#view');
  const sync = () => root.querySelectorAll('[data-tab]').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
  const show = async () => { sync(); view.innerHTML = ''; if (tab === 'notes') await notesTab(view); else await journalTab(view); };
  root.querySelector('.tabs').addEventListener('click', e => { const b = e.target.closest('[data-tab]'); if (b) { tab = b.dataset.tab; show(); } });
  await show();
}

// ------------------------------------------------------------------ notes
async function notesTab(box) {
  const f = { q: '', category: '' };
  let notes = [];
  render(box, html`<div class="filters"><input type="search" id="q" placeholder="Search notes…" aria-label="Search notes">
      <select id="cat" aria-label="Category"><option value="">All categories</option>${NOTE_CATEGORIES.map(c => html`<option>${c}</option>`)}</select>
      <button class="btn" id="new">＋ New note</button></div><div id="notes"></div>`);
  const $ = s => box.querySelector(s);

  async function load() {
    try {
      notes = await api.get('/api/notes' + qs(f));
      if (!notes.length) { render($('#notes'), html`<div class="card">${empty('📝', f.q || f.category ? 'No notes match' : 'No notes yet', f.q || f.category ? 'Try a different search.' : 'Jot down an idea, a list, or anything on your mind.')}</div>`); return; }
      render($('#notes'), html`<div class="grid-auto">${notes.map(n => html`<article class="note-card n${n.id % 5}" data-id="${n.id}" tabindex="0">
        <h3>${n.title}</h3><p>${n.content}</p><div class="row" style="margin-top:auto"><span class="chip">${n.category}</span><span class="small muted right">${fmtShort(n.updatedAt.slice(0, 10))}</span></div></article>`)}</div>`);
    } catch (err) { render($('#notes'), empty('🙈', 'Could not load notes', err.message)); }
  }

  function noteForm(note) {
    const v = note || { category: 'General' };
    formModal({
      title: note ? 'Edit note' : 'New note', wide: true, values: v, submitLabel: note ? 'Save changes' : 'Save note',
      footerExtra: note ? html`<button type="button" class="btn danger" data-del style="margin-right:auto">Delete</button>` : '',
      fields: [
        { name: 'title', label: 'Title', required: true, full: true, maxlength: 150 },
        { name: 'category', label: 'Category', type: 'select', full: true, options: (NOTE_CATEGORIES.includes(v.category) ? NOTE_CATEGORIES : [...NOTE_CATEGORIES, v.category]).map(c => ({ value: c, label: c })) },
        { name: 'content', label: 'Note', type: 'textarea', full: true, rows: 9, maxlength: 20000 },
      ],
      onSubmit: async values => {
        if (note) await api.put(`/api/notes/${note.id}`, values); else await api.post('/api/notes', values);
        toast('Note saved'); await load();
      },
    });
    if (note) {
      const del = document.querySelector('.modal [data-del]');
      del.addEventListener('click', async () => {
        if (await confirmDialog(`Delete “${note.title}”?`)) {
          try { await api.del(`/api/notes/${note.id}`); document.querySelector('.modal-backdrop')?.remove(); toast('Note deleted'); await load(); }
          catch (err) { toast(err.message, 'error'); }
        }
      });
    }
  }

  $('#new').addEventListener('click', () => noteForm(null));
  $('#q').addEventListener('input', debounce(e => { f.q = e.target.value; load(); }, 300));
  $('#cat').addEventListener('change', e => { f.category = e.target.value; load(); });
  box.addEventListener('click', e => { const c = e.target.closest('.note-card'); if (c) noteForm(notes.find(n => n.id === Number(c.dataset.id))); });
  box.addEventListener('keydown', e => { if (e.key === 'Enter') { const c = e.target.closest('.note-card'); if (c) noteForm(notes.find(n => n.id === Number(c.dataset.id))); } });
  await load();
}

// ------------------------------------------------------------------ journal
async function journalTab(box) {
  let date = todayYmd();
  let entry = null;
  let mood = null;
  let recent = [];

  render(box, html`<div class="grid-2"><div id="editor"></div><div id="recent"></div></div>`);
  const $ = s => box.querySelector(s);

  async function loadRecent() {
    recent = await api.get('/api/journal?limit=40');
    const withContent = recent.filter(r => r.mood || r.thoughts || r.feeling || r.wentWell || r.couldImprove || r.highlights || r.dailyNotes || r.reflection);
    render($('#recent'), html`<div class="card tint-lavender"><div class="card-head"><h2>Recent pages</h2></div>
      ${withContent.length === 0 ? empty('📖', 'No entries yet', 'Your journal pages will appear here.') : withContent.map(r => html`<button class="item" data-load="${r.date}" style="width:100%;text-align:left;background:none;cursor:pointer;font:inherit">
        <div style="font-size:1.6rem">${moodEmoji(r.mood) || '📄'}</div><div class="body"><div class="title">${fmtLong(r.date)}</div>
        <div class="small muted">${(r.thoughts || r.highlights || r.dailyNotes || r.reflection || '').slice(0, 90)}</div></div></button>`)}</div>`);
  }

  async function loadEntry() {
    entry = await api.get(`/api/journal/${date}`);
    mood = entry.mood || null;
    render($('#editor'), html`<div class="card tint-peach taped">
      <div class="row" style="margin-bottom:12px"><button class="btn ghost sm" data-act="prev">‹</button><input type="date" id="jdate" value="${date}" style="width:auto"><button class="btn ghost sm" data-act="next">›</button><button class="btn soft sm" data-act="today">Today</button>
        <a class="btn ghost sm right" href="#/day/${date}">Open diary page</a></div>
      <h2 style="margin-bottom:12px">${fmtLong(date)}</h2>
      <div class="field"><span style="font-weight:700;font-size:.88rem">How I felt today</span><div id="moodBox">${moodPicker(mood)}</div></div>
      <form id="jform" class="stack" style="margin-top:14px">
        <label class="field"><span>💭 Today's thoughts</span><textarea name="thoughts" rows="3" maxlength="10000">${entry.thoughts}</textarea></label>
        <label class="field"><span>🫶 How I felt (in words)</span><textarea name="feeling" rows="2" maxlength="10000">${entry.feeling}</textarea></label>
        <label class="field"><span>🌟 What went well</span><textarea name="wentWell" rows="2" maxlength="10000">${entry.wentWell}</textarea></label>
        <label class="field"><span>🌱 What I could improve</span><textarea name="couldImprove" rows="2" maxlength="10000">${entry.couldImprove}</textarea></label>
        <label class="field"><span>📸 Important memories or highlights</span><textarea name="highlights" rows="3" maxlength="10000">${entry.highlights}</textarea></label>
        <div class="row"><button class="btn" type="submit">Save journal page</button><button class="btn ghost" type="button" data-act="clear">Clear page</button></div>
      </form></div>`);
  }

  const go = async d => { date = d; await loadEntry(); };
  box.addEventListener('click', async e => {
    const b = e.target.closest('button'); if (!b) return;
    try {
      if (b.dataset.mood) { mood = mood === b.dataset.mood ? null : b.dataset.mood; render($('#moodBox'), moodPicker(mood)); }
      else if (b.dataset.load) await go(b.dataset.load);
      else if (b.dataset.act === 'prev') await go(addDays(date, -1));
      else if (b.dataset.act === 'next') await go(addDays(date, 1));
      else if (b.dataset.act === 'today') await go(todayYmd());
      else if (b.dataset.act === 'clear') {
        if (await confirmDialog('Clear everything written on this journal page?', { confirmLabel: 'Clear page' })) {
          await api.del(`/api/journal/${date}`); toast('Page cleared'); await loadEntry(); await loadRecent();
        }
      }
    } catch (err) { toast(err.message, 'error'); }
  });
  box.addEventListener('change', async e => { if (e.target.id === 'jdate' && e.target.value) await go(e.target.value); });
  box.addEventListener('submit', async e => {
    if (e.target.id !== 'jform') return;
    e.preventDefault();
    const fd = e.target.elements;
    try {
      await api.put(`/api/journal/${date}`, { mood: mood || '', thoughts: fd.thoughts.value, feeling: fd.feeling.value, wentWell: fd.wentWell.value, couldImprove: fd.couldImprove.value, highlights: fd.highlights.value });
      toast('Journal page saved'); await loadRecent();
    } catch (err) { toast(err.message, 'error'); }
  });

  await Promise.all([loadEntry(), loadRecent()]);
}
