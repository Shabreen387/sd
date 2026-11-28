import { useEffect, useState } from 'react';
import { api } from '../lib/api.js';
import { formatMoney } from '../lib/format.js';
import { useCities } from '../lib/useCities.js';

const EMPTY = {
  senderName: '', senderPhone: '', receiverName: '', receiverPhone: '', receiverAddress: '',
  origin: 'Mumbai', destination: 'Delhi', weightKg: 1, packageDescription: '', serviceType: 'STANDARD',
};

export default function BookShipment({ session, onBooked }) {
  const cities = useCities();
  const [form, setForm] = useState({ ...EMPTY, senderName: session.fullName || '' });
  const [quote, setQuote] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  useEffect(() => {
    const weight = Number(form.weightKg);
    if (!(weight > 0 && weight <= 500)) {
      setQuote(null);
      return;
    }
    const t = setTimeout(() => {
      api(`/api/shipments/quote?weightKg=${weight}&serviceType=${form.serviceType}`)
        .then(setQuote)
        .catch(() => setQuote(null));
    }, 250);
    return () => clearTimeout(t);
  }, [form.weightKg, form.serviceType]);

  async function submit(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const booked = await api('/api/shipments', { method: 'POST', body: { ...form, weightKg: Number(form.weightKg) } });
      onBooked(booked);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="book" onSubmit={submit}>
      <div className="section-head">
        <div>
          <h2>Book a shipment</h2>
          <p className="muted">Pickup is scheduled as soon as you confirm. You'll get an alert at every milestone.</p>
        </div>
      </div>

      <datalist id="hub-cities">
        {cities.map((c) => <option key={c.name} value={c.name} />)}
      </datalist>

      <div className="book-grid">
        <fieldset className="panel">
          <legend>Route</legend>
          <div className="row">
            <label>From<input list="hub-cities" value={form.origin} onChange={set('origin')} required /></label>
            <label>To<input list="hub-cities" value={form.destination} onChange={set('destination')} required /></label>
          </div>
          <div className="service-toggle" role="radiogroup" aria-label="Service">
            {[
              ['STANDARD', 'Standard', 'Economical, road network'],
              ['EXPRESS', 'Express', 'Priority handling, ~2× faster'],
            ].map(([value, title, hint]) => (
              <label key={value} className={form.serviceType === value ? 'selected' : ''}>
                <input type="radio" name="serviceType" value={value} checked={form.serviceType === value} onChange={set('serviceType')} />
                <strong>{title}</strong>
                <span>{hint}</span>
              </label>
            ))}
          </div>
        </fieldset>

        <fieldset className="panel">
          <legend>Parcel</legend>
          <div className="row">
            <label>Weight (kg)<input type="number" min="0.1" max="500" step="0.1" value={form.weightKg} onChange={set('weightKg')} required /></label>
            <label>Contents<input value={form.packageDescription} onChange={set('packageDescription')} placeholder="e.g. Documents" /></label>
          </div>
        </fieldset>

        <fieldset className="panel">
          <legend>Sender</legend>
          <div className="row">
            <label>Name<input value={form.senderName} onChange={set('senderName')} required /></label>
            <label>Phone<input value={form.senderPhone} onChange={set('senderPhone')} required placeholder="+91 98765 43210" /></label>
          </div>
        </fieldset>

        <fieldset className="panel">
          <legend>Receiver</legend>
          <div className="row">
            <label>Name<input value={form.receiverName} onChange={set('receiverName')} required /></label>
            <label>Phone<input value={form.receiverPhone} onChange={set('receiverPhone')} required placeholder="+91 91234 56789" /></label>
          </div>
          <label>Address<input value={form.receiverAddress} onChange={set('receiverAddress')} placeholder="Street, area" /></label>
        </fieldset>
      </div>

      <div className="book-bar">
        <div>
          <span className="eyebrow">Price</span>
          <strong className="price">{quote ? formatMoney(quote.price) : '—'}</strong>
        </div>
        {error && <p className="form-error">{error}</p>}
        <button className="btn btn-primary" disabled={busy}>{busy ? 'Booking…' : 'Confirm booking'}</button>
      </div>
    </form>
  );
}
