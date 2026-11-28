const SESSION_KEY = 'swiftdispatch.session';
const BASE = import.meta.env?.VITE_API_BASE || '';

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY));
  } catch {
    return null;
  }
}

export function saveSession(session) {
  try {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  } catch {
    /* storage unavailable: session lives only in memory */
  }
}

export function clearSession() {
  try {
    localStorage.removeItem(SESSION_KEY);
  } catch {
    /* ignore */
  }
}

// Every backend response carries X-Served-By; listeners use it to show load balancing live.
const servedByListeners = new Set();
export function onServedBy(listener) {
  servedByListeners.add(listener);
  return () => servedByListeners.delete(listener);
}

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export async function api(path, { method = 'GET', body, auth = true } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const session = getSession();
  if (auth && session?.token) headers.Authorization = `Bearer ${session.token}`;

  let res;
  try {
    res = await fetch(BASE + path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'Cannot reach SwiftDispatch. Is the API Gateway running?');
  }

  const servedBy = res.headers.get('X-Served-By');
  if (servedBy) servedByListeners.forEach((fn) => fn(servedBy, path));

  if (res.status === 401 && auth) {
    clearSession();
    window.dispatchEvent(new Event('swiftdispatch:logout'));
  }

  const text = await res.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }
  if (!res.ok) {
    throw new ApiError(res.status, (data && data.message) || `Request failed (${res.status})`);
  }
  return data;
}
