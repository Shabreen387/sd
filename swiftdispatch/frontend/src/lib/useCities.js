import { useEffect, useState } from 'react';
import { api } from './api.js';

let cache = null;

export function useCities() {
  const [cities, setCities] = useState(cache || []);
  useEffect(() => {
    if (cache) return;
    api('/api/tracking/cities')
      .then((list) => {
        cache = list;
        setCities(list);
      })
      .catch(() => {});
  }, []);
  return cities;
}
