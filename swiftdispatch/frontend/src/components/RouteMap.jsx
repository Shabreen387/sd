import { MAP_SIZE, project } from '../lib/format.js';
import { useCities } from '../lib/useCities.js';

/** Live route plot: hub grid, planned route, distance covered, checkpoints and the parcel itself. */
export default function RouteMap({ details }) {
  const cities = useCities();
  const o = project(details.originPoint.lat, details.originPoint.lng);
  const d = project(details.destinationPoint.lat, details.destinationPoint.lng);
  const c = project(details.current.lat, details.current.lng);
  const checkpoints = details.events
    .filter((e) => e.status === 'IN_TRANSIT')
    .map((e) => ({ ...project(e.lat, e.lng), key: e.timestamp }));
  const moving = details.status === 'IN_TRANSIT' || details.status === 'PICKED_UP' || details.status === 'OUT_FOR_DELIVERY';

  return (
    <svg className="route-map" viewBox={`-20 -20 ${MAP_SIZE.width + 40} ${MAP_SIZE.height + 40}`} role="img"
      aria-label={`Route from ${details.origin} to ${details.destination}, currently ${details.currentLocation}`}>
      <defs>
        <pattern id="grid" width="40" height="40" patternUnits="userSpaceOnUse">
          <path d="M 40 0 L 0 0 0 40" fill="none" className="map-grid" />
        </pattern>
      </defs>
      <rect x="-20" y="-20" width={MAP_SIZE.width + 40} height={MAP_SIZE.height + 40} fill="url(#grid)" />

      {cities.map((city) => {
        const p = project(city.lat, city.lng);
        const near = (q) => Math.hypot(p.x - q.x, p.y - q.y) < 34;
        const hideLabel = city.name === details.origin || city.name === details.destination || near(o) || near(d);
        return (
          <g key={city.name} className="map-city">
            <circle cx={p.x} cy={p.y} r="2.5" />
            {!hideLabel && <text x={p.x + 5} y={p.y + 3}>{city.name}</text>}
          </g>
        );
      })}

      <line x1={o.x} y1={o.y} x2={d.x} y2={d.y} className="map-route-planned" />
      <line x1={o.x} y1={o.y} x2={c.x} y2={c.y} className="map-route-done" />

      {checkpoints.map((p) => <circle key={p.key} cx={p.x} cy={p.y} r="4" className="map-checkpoint" />)}

      <g className="map-endpoint">
        <circle cx={o.x} cy={o.y} r="7" />
        <text x={o.x} y={o.y - 14} textAnchor="middle">{details.origin}</text>
      </g>
      <g className="map-endpoint map-endpoint-dest">
        <rect x={d.x - 7} y={d.y - 7} width="14" height="14" />
        <text x={d.x} y={d.y + 24} textAnchor="middle">{details.destination}</text>
      </g>

      <g className={`map-parcel ${moving ? 'moving' : ''}`} transform={`translate(${c.x} ${c.y})`}>
        {moving && <circle r="18" className="map-parcel-pulse" />}
        <circle r="9" className="map-parcel-core" />
      </g>
    </svg>
  );
}
