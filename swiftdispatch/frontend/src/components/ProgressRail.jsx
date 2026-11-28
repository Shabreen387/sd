import { LIFECYCLE, statusMeta } from '../lib/format.js';

/** Five-stage rail: Booked → Picked up → In transit → Out for delivery → Delivered. */
export default function ProgressRail({ status, progress, compact = false }) {
  const cancelled = status === 'CANCELLED';
  const current = LIFECYCLE.indexOf(status);
  return (
    <div className={`rail ${compact ? 'rail-compact' : ''} ${cancelled ? 'rail-cancelled' : ''}`}>
      <div className="rail-track">
        <div className="rail-fill" style={{ width: `${cancelled ? 0 : progress}%` }} />
      </div>
      {!compact && (
        <ol className="rail-stops">
          {LIFECYCLE.map((s, i) => (
            <li key={s} className={i < current ? 'done' : i === current ? 'current' : ''}>
              <span className="rail-stop-dot" />
              <span className="rail-stop-label">{statusMeta(s).label}</span>
            </li>
          ))}
        </ol>
      )}
    </div>
  );
}
