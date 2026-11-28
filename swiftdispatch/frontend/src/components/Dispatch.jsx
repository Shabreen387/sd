import { useState } from 'react';
import { api } from '../lib/api.js';
import { LIFECYCLE, statusMeta } from '../lib/format.js';
import { usePolling } from '../lib/usePolling.js';
import StatusBadge from './StatusBadge.jsx';

/** Dispatcher console (ADMIN): every shipment, with manual checkpoint controls. */
export default function Dispatch({ onOpen }) {
  const [shipments, setShipments] = useState([]);
  const [editing, setEditing] = useState(null);
  const [update, setUpdate] = useState({ status: 'IN_TRANSIT', location: '', note: '' });
  const [message, setMessage] = useState('');

  async function load() {
    try {
      setShipments(await api('/api/shipments'));
    } catch (err) {
      setMessage(err.message);
    }
  }
  usePolling(load, 4000);

  async function advance(tn) {
    try {
      const d = await api(`/api/tracking/${tn}/advance`, { method: 'POST' });
      setMessage(`${tn} → ${statusMeta(d.status).label} at ${d.currentLocation}`);
      load();
    } catch (err) {
      setMessage(err.message);
    }
  }

  async function save(tn) {
    try {
      const body = { status: update.status, location: update.location || null, note: update.note || null };
      const d = await api(`/api/tracking/${tn}/status`, { method: 'PUT', body });
      setMessage(`${tn} set to ${statusMeta(d.status).label}`);
      setEditing(null);
      load();
    } catch (err) {
      setMessage(err.message);
    }
  }

  const counts = LIFECYCLE.map((s) => [s, shipments.filter((x) => x.liveStatus === s).length]);

  return (
    <div>
      <div className="section-head">
        <div>
          <h2>Dispatch console</h2>
          <p className="muted">All customer shipments. The simulator moves active parcels automatically; you can push a checkpoint or override status.</p>
        </div>
      </div>
      <div className="kpis">
        {counts.map(([s, n]) => (
          <div key={s} className={`kpi tone-${statusMeta(s).tone}`}><strong>{n}</strong><span>{statusMeta(s).label}</span></div>
        ))}
      </div>
      {message && <p className="notice">{message}</p>}
      <div className="panel table-wrap">
        <table className="table">
          <thead>
            <tr><th>Tracking #</th><th>Customer</th><th>Route</th><th>Status</th><th>Location</th><th aria-label="Actions" /></tr>
          </thead>
          <tbody>
            {shipments.map((s) => {
              const closed = ['DELIVERED', 'CANCELLED', 'UNKNOWN'].includes(s.liveStatus);
              return (
                <tr key={s.trackingNumber}>
                  <td><button className="link mono" onClick={() => onOpen(s.trackingNumber)}>{s.trackingNumber}</button></td>
                  <td>{s.ownerUsername}</td>
                  <td>{s.origin} → {s.destination}</td>
                  <td><StatusBadge status={s.liveStatus} /></td>
                  <td>{s.currentLocation}</td>
                  <td className="actions">
                    {editing === s.trackingNumber ? (
                      <div className="inline-form">
                        <select value={update.status} onChange={(e) => setUpdate({ ...update, status: e.target.value })}>
                          {LIFECYCLE.slice(1).map((x) => <option key={x} value={x}>{statusMeta(x).label}</option>)}
                        </select>
                        <input placeholder="Location" value={update.location} onChange={(e) => setUpdate({ ...update, location: e.target.value })} />
                        <input placeholder="Note to customer" value={update.note} onChange={(e) => setUpdate({ ...update, note: e.target.value })} />
                        <button className="btn btn-primary btn-small" onClick={() => save(s.trackingNumber)}>Save</button>
                        <button className="btn btn-ghost btn-small" onClick={() => setEditing(null)}>×</button>
                      </div>
                    ) : (
                      <>
                        <button className="btn btn-small" disabled={closed} onClick={() => advance(s.trackingNumber)}>Next checkpoint</button>
                        <button className="btn btn-ghost btn-small" disabled={closed} onClick={() => { setEditing(s.trackingNumber); setUpdate({ status: s.liveStatus === 'BOOKED' ? 'PICKED_UP' : s.liveStatus, location: '', note: '' }); }}>Override</button>
                      </>
                    )}
                  </td>
                </tr>
              );
            })}
            {shipments.length === 0 && <tr><td colSpan="6" className="muted">No shipments booked yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}
