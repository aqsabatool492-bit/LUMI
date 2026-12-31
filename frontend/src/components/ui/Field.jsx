export default function Field({ label, htmlFor, error, hint, children }) {
  return (
    <div className="lumi-field">
      {label && (
        <label className="lumi-label" htmlFor={htmlFor}>
          {label}
        </label>
      )}
      {children}
      {hint && !error && <span className="lumi-hint">{hint}</span>}
      {error && <span className="lumi-error-text">{error}</span>}
    </div>
  );
}
