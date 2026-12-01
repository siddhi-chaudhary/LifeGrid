// Thin fetch wrapper: JSON in/out, CSRF header, uniform errors, redirect on expired session.
export class ApiError extends Error {
  constructor(status, body) {
    super((body && body.message) || 'Something went wrong. Please try again.');
    this.status = status;
    this.fieldErrors = (body && body.fieldErrors) || {};
  }
}

function csrfToken() {
  const part = document.cookie.split('; ').find(c => c.startsWith('XSRF-TOKEN='));
  return part ? decodeURIComponent(part.split('=')[1]) : null;
}

async function request(method, url, body) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (method !== 'GET') {
    const token = csrfToken();
    if (token) headers['X-XSRF-TOKEN'] = token;
  }
  let res;
  try {
    res = await fetch(url, { method, headers, credentials: 'same-origin', body: body !== undefined ? JSON.stringify(body) : undefined });
  } catch (e) {
    throw new ApiError(0, { message: 'Cannot reach the LifeGrid server. Is it running?' });
  }
  if (res.status === 204) return null;
  let data = null;
  const text = await res.text();
  if (text) { try { data = JSON.parse(text); } catch (e) { data = null; } }
  if (!res.ok) {
    if (res.status === 401 && !url.startsWith('/api/auth/')) {
      window.location.href = '/login.html';
    }
    if (res.status === 403 && !data) data = { message: 'Your session expired. Please refresh the page.' };
    throw new ApiError(res.status, data);
  }
  return data;
}

export function qs(params) {
  const p = new URLSearchParams();
  Object.entries(params || {}).forEach(([k, v]) => { if (v !== undefined && v !== null && v !== '') p.set(k, v); });
  const s = p.toString();
  return s ? '?' + s : '';
}

export const api = {
  get: url => request('GET', url),
  post: (url, body) => request('POST', url, body === undefined ? {} : body),
  put: (url, body) => request('PUT', url, body),
  patch: (url, body) => request('PATCH', url, body),
  del: (url, body) => request('DELETE', url, body),
};
