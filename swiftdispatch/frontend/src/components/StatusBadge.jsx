import { statusMeta } from '../lib/format.js';

export default function StatusBadge({ status }) {
  const meta = statusMeta(status);
  return (
    <span className={`badge tone-${meta.tone}`}>
      <span className="badge-dot" />
      {meta.label}
    </span>
  );
}
