import { useState } from 'react';
import { api } from '../lib/api.js';
import { statusMeta, timeAgo } from '../lib/format.js';
import { usePolling } from '../lib/usePolling.js';

export function useUnreadCount() {
  const [unread, setUnread] = useState(0);
  usePolling(() => api('/api/notifications/unread-count').then((r) => setUnread(r.unread)).catch(() => {}), 5000);
  return [unread, setUnread];
}

export default function NotificationDrawer({ open, onClose, onOpenShipment, onRead }) {
  const [items, setItems] = useState([]);

  usePolling(() => {
    if (open) api('/api/notifications?limit=50').then(setItems).catch(() => {});
  }, 5000, [open]);

  async function markAll() {
    await api('/api/notifications/read-all', { method: 'PUT' }).catch(() => {});
    setItems(items.map((n) => ({ ...n, read: true })));
    onRead(0);
  }

  async function openItem(n) {
    if (!n.read) {
      api(`/api/notifications/${n.id}/read`, { method: 'PUT' }).catch(() => {});
      onRead((c) => Math.max(0, c - 1));
    }
    if (n.trackingNumber) onOpenShipment(n.trackingNumber);
    onClose();
  }

  return (
    <>
      <div className={`scrim ${open ? 'show' : ''}`} onClick={onClose} />
      <aside className={`drawer ${open ? 'open' : ''}`} aria-hidden={!open}>
        <div className="drawer-head">
          <h3>Alerts</h3>
          <div>
            <button className="btn btn-ghost btn-small" onClick={markAll}>Mark all read</button>
            <button className="btn btn-ghost btn-small" onClick={onClose} aria-label="Close">×</button>
          </div>
        </div>
        {items.length === 0 && <p className="muted drawer-empty">No alerts yet. Book a shipment and they'll start arriving here.</p>}
        <ul className="alerts">
          {items.map((n) => (
            <li key={n.id} className={`alert tone-${statusMeta(n.type).tone} ${n.read ? '' : 'unread'}`} onClick={() => openItem(n)}>
              <div className="alert-top">
                <strong>{n.title}</strong>
                <span className="muted small">{timeAgo(n.createdAt)}</span>
              </div>
              <p>{n.message}</p>
              <span className="muted small mono">{n.trackingNumber} · via {n.channels.toLowerCase().replaceAll(',', ', ').replace('in_app', 'app')}</span>
            </li>
          ))}
        </ul>
      </aside>
    </>
  );
}
