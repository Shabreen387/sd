export const STATUS = {
  BOOKED: { label: 'Booked', tone: 'neutral' },
  PICKED_UP: { label: 'Picked up', tone: 'info' },
  IN_TRANSIT: { label: 'In transit', tone: 'signal' },
  OUT_FOR_DELIVERY: { label: 'Out for delivery', tone: 'warn' },
  DELIVERED: { label: 'Delivered', tone: 'ok' },
  CANCELLED: { label: 'Cancelled', tone: 'danger' },
  UNKNOWN: { label: 'Unavailable', tone: 'neutral' },
};

export const LIFECYCLE = ['BOOKED', 'PICKED_UP', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED'];

export function statusMeta(status) {
  return STATUS[status] || STATUS.UNKNOWN;
}

export function formatDateTime(iso) {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '—';
  return d.toLocaleString(undefined, { weekday: 'short', day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' });
}

export function formatTime(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  return d.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit', second: '2-digit' });
}

export function timeAgo(iso, now = Date.now()) {
  if (!iso) return '';
  const seconds = Math.max(0, Math.round((now - new Date(iso).getTime()) / 1000));
  if (seconds < 10) return 'just now';
  if (seconds < 60) return `${seconds}s ago`;
  const minutes = Math.round(seconds / 60);
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours} h ago`;
  return `${Math.round(hours / 24)} d ago`;
}

export function formatMoney(value) {
  if (value == null) return '—';
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(value);
}

// Equirectangular projection of the Indian subcontinent into the map's viewBox.
export const MAP_BOUNDS = { minLat: 7, maxLat: 33, minLng: 68, maxLng: 94 };
export const MAP_SIZE = { width: 520, height: 520 };

export function project(lat, lng, bounds = MAP_BOUNDS, size = MAP_SIZE) {
  const x = ((lng - bounds.minLng) / (bounds.maxLng - bounds.minLng)) * size.width;
  const y = ((bounds.maxLat - lat) / (bounds.maxLat - bounds.minLat)) * size.height;
  return { x: Math.round(x * 10) / 10, y: Math.round(y * 10) / 10 };
}

/** Short instance label from "tracking-service@host:8083" → "tracking · host:8083". */
export function instanceLabel(servedBy) {
  if (!servedBy) return '';
  const [app, rest] = servedBy.split('@');
  return `${app.replace('-service', '')} · ${rest ?? ''}`;
}
