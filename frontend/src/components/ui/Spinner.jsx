export default function Spinner({ large = false, label = 'Loading' }) {
  return (
    <span
      className={`lumi-spinner ${large ? 'lumi-spinner--lg' : ''}`}
      role="status"
      aria-label={label}
    />
  );
}
