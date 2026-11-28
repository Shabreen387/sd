import { useState } from 'react';

export default function TrackSearch({ onTrack }) {
  const [value, setValue] = useState('');
  return (
    <div className="track-search panel">
      <h2>Track a parcel</h2>
      <p className="muted">Enter the tracking number from your booking receipt, e.g. SD261128K7Q2MX.</p>
      <form onSubmit={(e) => { e.preventDefault(); if (value.trim()) onTrack(value.trim().toUpperCase()); }}>
        <input className="mono" value={value} onChange={(e) => setValue(e.target.value)} placeholder="SD……" aria-label="Tracking number" autoFocus />
        <button className="btn btn-primary">Track</button>
      </form>
    </div>
  );
}
