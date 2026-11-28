import { useState } from 'react';
import { api } from '../lib/api.js';
import { formatDateTime, formatTime, statusMeta, timeAgo } from '../lib/format.js';
import { usePolling } from '../lib/usePolling.js';
import ProgressRail from './ProgressRail.jsx';
import RouteMap from './RouteMap.jsx';
import StatusBadge from './StatusBadge.jsx';

export default function TrackView({ trackingNumber, onBack }) {
  const [details, setDetails] = useState(null);
  const [error, setError] = useState('');
  const [lastSync, setLastSync] = useState(null);

  usePolling(async () => {
    try {
      const data = await api(`/api/tracking/${encodeURIComponent(trackingNumber)}`);
      setDetails(data);
      setError('');
      setLastSync(new Date().toISOString());
    } catch (err) {
      setError(err.message);
    }
  }, 4000, [trackingNumber]);

  if (error && !details) {
    return (
      <div className="panel empty">
        <p className="form-error">{error}</p>
        <button className="btn" onClick={onBack}>Back</button>
      </div>
    );
  }
  if (!details) return <div className="panel empty"><div className="loader" />Locating shipment…</div>;

  const events = [...details.events].reverse();
  const live = !['DELIVERED', 'CANCELLED'].includes(details.status);

  return (
    <div className="track">
      <div className="track-head">
        <button className="link-back" onClick={onBack}>← Back</button>
        <div className="track-title">
          <span className="eyebrow">Tracking number</span>
          <h2 className="mono">{details.trackingNumber}</h2>
        </div>
        <div className="track-head-right">
          <StatusBadge status={details.status} />
          <span className={`live-pill ${live ? 'on' : ''}`}>{live ? 'LIVE' : 'FINAL'} · synced {formatTime(lastSync)}</span>
        </div>
      </div>

      <div className="track-grid">
        <section className="panel map-panel">
          <RouteMap details={details} />
          <div className="map-caption">
            <div>
              <span className="eyebrow">Now</span>
              <strong>{details.currentLocation}</strong>
              <span className="muted">updated {timeAgo(details.lastUpdated)}</span>
            </div>
            <div>
              <span className="eyebrow">Route</span>
              <strong>{details.origin} → {details.destination}</strong>
              <span className="muted">{Math.round(details.distanceKm)} km · {details.serviceType.toLowerCase()}</span>
            </div>
            <div>
              <span className="eyebrow">{details.status === 'DELIVERED' ? 'Delivered' : 'Expected by'}</span>
              <strong>{details.status === 'DELIVERED' ? formatDateTime(details.lastUpdated) : formatDateTime(details.estimatedDelivery)}</strong>
              <span className="muted">{details.receiverName ? `to ${details.receiverName}` : ''}</span>
            </div>
          </div>
          <ProgressRail status={details.status} progress={details.progress} />
          {details.status === 'IN_TRANSIT' && (
            <p className="muted small">Checkpoint {details.currentStep} of {details.totalSteps}</p>
          )}
        </section>

        <section className="panel timeline-panel">
          <h3>Journey log</h3>
          <ol className="timeline">
            {events.map((e, i) => (
              <li key={`${e.timestamp}-${i}`} className={`tone-${statusMeta(e.status).tone} ${i === 0 ? 'latest' : ''}`}>
                <span className="timeline-dot" />
                <div className="timeline-body">
                  <div className="timeline-top">
                    <strong>{statusMeta(e.status).label}</strong>
                    <time>{formatDateTime(e.timestamp)}</time>
                  </div>
                  <p>{e.description}</p>
                  <span className="muted small">{e.location}{e.actor && e.actor !== 'SYSTEM' ? ` · by ${e.actor}` : ''}</span>
                </div>
              </li>
            ))}
          </ol>
        </section>
      </div>
    </div>
  );
}
