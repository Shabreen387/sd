import { useState } from 'react';
import { api, saveSession } from '../lib/api.js';

export default function AuthScreen({ onLogin }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ username: '', password: '', fullName: '', email: '', phone: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const body = mode === 'login'
        ? { username: form.username, password: form.password }
        : form;
      const session = await api(`/auth/${mode === 'login' ? 'login' : 'register'}`, { method: 'POST', body, auth: false });
      saveSession(session);
      onLogin(session);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  function useDemo(username, password) {
    setMode('login');
    setForm({ ...form, username, password });
  }

  return (
    <div className="auth">
      <section className="auth-hero">
        <div className="brand brand-large">
          <span className="brand-mark" />
          SwiftDispatch
        </div>
        <h1>Every parcel,<br />every checkpoint,<br /><em>as it happens.</em></h1>
        <p>Book shipments, follow them hub by hub across the country, and get an alert the moment anything changes.</p>
        <div className="auth-stats">
          <div><strong>30</strong><span>hub cities</span></div>
          <div><strong>5</strong><span>lifecycle stages</span></div>
          <div><strong>Live</strong><span>location updates</span></div>
        </div>
      </section>

      <section className="auth-panel">
        <div className="auth-tabs" role="tablist">
          <button role="tab" aria-selected={mode === 'login'} className={mode === 'login' ? 'active' : ''} onClick={() => setMode('login')}>Sign in</button>
          <button role="tab" aria-selected={mode === 'register'} className={mode === 'register' ? 'active' : ''} onClick={() => setMode('register')}>Create account</button>
        </div>
        <form onSubmit={submit} className="form">
          <label>Username<input value={form.username} onChange={set('username')} autoComplete="username" required /></label>
          <label>Password<input type="password" value={form.password} onChange={set('password')} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} required minLength={mode === 'register' ? 6 : undefined} /></label>
          {mode === 'register' && (
            <>
              <label>Full name<input value={form.fullName} onChange={set('fullName')} required /></label>
              <label>Email<input type="email" value={form.email} onChange={set('email')} required /></label>
              <label>Phone <span className="optional">optional</span><input value={form.phone} onChange={set('phone')} /></label>
            </>
          )}
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="btn btn-primary btn-block" disabled={busy}>
            {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
          </button>
        </form>
        <div className="demo-accounts">
          <span>Demo accounts</span>
          <button type="button" onClick={() => useDemo('demo', 'demo123')}>Customer · demo / demo123</button>
          <button type="button" onClick={() => useDemo('admin', 'admin123')}>Dispatcher · admin / admin123</button>
        </div>
      </section>
    </div>
  );
}
