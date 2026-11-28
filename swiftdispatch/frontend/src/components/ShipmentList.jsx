import { useState } from 'react';
import { api } from '../lib/api.js';
import { formatDateTime, formatMoney } from '../lib/format.js';
import { usePolling } from '../lib/usePolling.js';
import ProgressRail from './ProgressRail.jsx';
import StatusBadge from './StatusBadge.jsx';

export default function ShipmentList({ onOpen, onBook }) {
  const [shipments, setShipments] = useState(null);
  const [error, setError] = useState('');
  const [filter, setFilter] = useState('active');

  async function load() {
    try {
      setShipments(await api('/api/shipments'));
      setError('');
    } catch (err) {
      setError(err.message);
    }
  }
  usePolling(load, 5000);

  async function cancel(tn) {
    if (!window.confirm(`Cancel shipment ${tn}? This only works before pickup.`)) return;
    try {
      await api(`/api/shipments/${tn}/cancel`, { method: 'POST' });
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  if (!shipments) return <div className="panel empty">{error ? <p className="form-error">{error}</p> : <><div className="loader" />Loading shipments…</>}</div>;

  const active = shipments.filter((s) => !['DELIVERED', 'CANCELLED'].includes(s.liveStatus));
  const shown = filter === 'active' ? active : shipments;

  return (
    <div>
      <div className="section-head">
        <div>
          <h2>My shipments</h2>
          <p className="muted">{active.length} on the move · {shipments.length} total · refreshes every 5 s</p>
        </div>
        <div className="segmented">
          <button className={filter === 'active' ? 'active' : ''} onClick={() => setFilter('active')}>Active</button>
          <button className={filter === 'all' ? 'active' : ''} onClick={() => setFilter('all')}>All</button>
        </div>
      </div>
      {error && <p className="form-error">{error}</p>}

      {shown.length === 0 ? (
        <div className="panel empty">
          <p>{filter === 'active' ? 'Nothing in transit right now.' : 'No shipments yet.'}</p>
          <button className="btn btn-primary" onClick={onBook}>Book a shipment</button>
        </div>
      ) : (
        <ul className="shipment-list">
          {shown.map((s) => (
            <li key={s.trackingNumber} className="shipment-card" onClick={() => onOpen(s.trackingNumber)}>
              <div className="shipment-card-top">
                <span className="mono tn">{s.trackingNumber}</span>
                <StatusBadge status={s.liveStatus} />
              </div>
              <div className="shipment-route">
                <span>{s.origin}</span>
                <span className="route-arrow" aria-hidden="true" />
                <span>{s.destination}</span>
              </div>
              <ProgressRail status={s.liveStatus} progress={s.progress} compact />
              <div className="shipment-meta">
                <span>{s.currentLocation || '—'}</span>
                <span>ETA {formatDateTime(s.estimatedDelivery)}</span>
              </div>
              <div className="shipment-foot">
                <span className="muted small">To {s.receiverName} · {s.weightKg} kg · {s.serviceType.toLowerCase()} · {formatMoney(s.price)}</span>
                {s.liveStatus === 'BOOKED' && s.bookingStatus !== 'CANCELLED' && (
                  <button className="btn btn-ghost btn-small" onClick={(e) => { e.stopPropagation(); cancel(s.trackingNumber); }}>Cancel</button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
