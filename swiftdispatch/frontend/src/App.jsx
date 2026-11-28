import { useEffect, useState } from 'react';
import { clearSession, getSession, onServedBy } from './lib/api.js';
import { instanceLabel } from './lib/format.js';
import AuthScreen from './components/AuthScreen.jsx';
import BookShipment from './components/BookShipment.jsx';
import Dispatch from './components/Dispatch.jsx';
import NotificationDrawer, { useUnreadCount } from './components/Notifications.jsx';
import ShipmentList from './components/ShipmentList.jsx';
import TrackSearch from './components/TrackSearch.jsx';
import TrackView from './components/TrackView.jsx';

export default function App() {
  const [session, setSession] = useState(getSession);

  useEffect(() => {
    const logout = () => setSession(null);
    window.addEventListener('swiftdispatch:logout', logout);
    return () => window.removeEventListener('swiftdispatch:logout', logout);
  }, []);

  if (!session) return <AuthScreen onLogin={setSession} />;
  return <Shell session={session} onLogout={() => { clearSession(); setSession(null); }} />;
}

function Shell({ session, onLogout }) {
  const isAdmin = session.role === 'ADMIN';
  const [view, setView] = useState(isAdmin ? 'dispatch' : 'shipments');
  const [tracking, setTracking] = useState(null);
  const [drawer, setDrawer] = useState(false);
  const [toast, setToast] = useState('');
  const [unread, setUnread] = useUnreadCount();
  const instances = useInstances();

  const open = (tn) => { setTracking(tn); setView('track'); };
  const nav = (v) => { setTracking(null); setView(v); };

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(''), 5000);
    return () => clearTimeout(t);
  }, [toast]);

  const tabs = [
    ...(isAdmin ? [['dispatch', 'Dispatch']] : []),
    ['shipments', isAdmin ? 'All shipments' : 'My shipments'],
    ['book', 'Book'],
    ['track', 'Track'],
  ];

  return (
    <div className="shell">
      <header className="topbar">
        <div className="brand"><span className="brand-mark" />SwiftDispatch</div>
        <nav className="tabs">
          {tabs.map(([key, label]) => (
            <button key={key} className={view === key ? 'active' : ''} onClick={() => nav(key)}>{label}</button>
          ))}
        </nav>
        <div className="topbar-right">
          <button className="bell" onClick={() => setDrawer(true)} aria-label={`Alerts, ${unread} unread`}>
            <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M6 16V11a6 6 0 1 1 12 0v5l1.5 2h-15L6 16Zm4 4h4" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" /></svg>
            {unread > 0 && <span className="bell-count">{unread > 99 ? '99+' : unread}</span>}
          </button>
          <div className="user">
            <strong>{session.fullName}</strong>
            <span>{isAdmin ? 'Dispatcher' : 'Customer'} · {session.username}</span>
          </div>
          <button className="btn btn-ghost btn-small" onClick={onLogout}>Sign out</button>
        </div>
      </header>

      <main className="content">
        {view === 'shipments' && <ShipmentList onOpen={open} onBook={() => nav('book')} />}
        {view === 'dispatch' && isAdmin && <Dispatch onOpen={open} />}
        {view === 'book' && (
          <BookShipment session={session} onBooked={(s) => { setToast(`Booked ${s.trackingNumber} · ${s.origin} → ${s.destination}`); open(s.trackingNumber); }} />
        )}
        {view === 'track' && (tracking
          ? <TrackView trackingNumber={tracking} onBack={() => nav(isAdmin ? 'dispatch' : 'shipments')} />
          : <TrackSearch onTrack={open} />)}
      </main>

      <footer className="lb-strip" title="Each API response reports the instance that served it (X-Served-By).">
        <span className="lb-label">Served by</span>
        {instances.length === 0 ? <span className="muted">waiting for traffic…</span> : instances.map((i) => (
          <span key={i.id} className={`lb-chip ${i.fresh ? 'fresh' : ''}`}>{instanceLabel(i.id)}<em>{i.hits}</em></span>
        ))}
      </footer>

      {toast && <div className="toast" role="status">{toast}</div>}
      <NotificationDrawer open={drawer} onClose={() => setDrawer(false)} onOpenShipment={open} onRead={setUnread} />
    </div>
  );
}

/** Tally of backend instances seen in X-Served-By, to make gateway load balancing visible. */
function useInstances() {
  const [seen, setSeen] = useState({});
  useEffect(() => onServedBy((id) => {
    setSeen((prev) => ({ ...prev, [id]: { hits: (prev[id]?.hits || 0) + 1, at: Date.now() } }));
  }), []);
  const now = Date.now();
  return Object.entries(seen)
    .map(([id, v]) => ({ id, hits: v.hits, fresh: now - v.at < 1500 }))
    .sort((a, b) => a.id.localeCompare(b.id));
}
