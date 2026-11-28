import { describe, expect, it } from 'vitest';
import { instanceLabel, project, statusMeta, timeAgo, MAP_SIZE } from './format.js';

describe('format helpers', () => {
  it('maps statuses to labels and falls back for unknown ones', () => {
    expect(statusMeta('IN_TRANSIT').label).toBe('In transit');
    expect(statusMeta('SOMETHING_NEW').label).toBe('Unavailable');
  });

  it('projects north-west corner to origin and south-east to the far corner', () => {
    expect(project(33, 68)).toEqual({ x: 0, y: 0 });
    expect(project(7, 94)).toEqual({ x: MAP_SIZE.width, y: MAP_SIZE.height });
  });

  it('places Delhi north of Mumbai on the map', () => {
    const delhi = project(28.7, 77.1);
    const mumbai = project(19.07, 72.87);
    expect(delhi.y).toBeLessThan(mumbai.y);
    expect(delhi.x).toBeGreaterThan(mumbai.x);
  });

  it('renders relative times', () => {
    const now = Date.parse('2026-11-28T10:00:00Z');
    expect(timeAgo('2026-11-28T09:59:55Z', now)).toBe('just now');
    expect(timeAgo('2026-11-28T09:59:00Z', now)).toBe('1 min ago');
    expect(timeAgo('2026-11-28T07:00:00Z', now)).toBe('3 h ago');
  });

  it('shortens instance ids for the load-balancing ticker', () => {
    expect(instanceLabel('tracking-service@abc123:8083')).toBe('tracking · abc123:8083');
  });
});
