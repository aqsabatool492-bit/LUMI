import { AlertTriangle, RefreshCw } from 'lucide-react';
import Button from './Button';

export default function ErrorState({ title = 'Something went wrong', message, onRetry }) {
  return (
    <div className="lumi-state">
      <div className="lumi-state__icon" style={{ background: 'var(--lumi-danger-bg)', color: 'var(--lumi-danger)' }}>
        <AlertTriangle size={24} />
      </div>
      <div className="lumi-state__title">{title}</div>
      {message && <p className="lumi-state__text">{message}</p>}
      {onRetry && (
        <Button variant="secondary" size="sm" onClick={onRetry}>
          <RefreshCw size={14} /> Try again
        </Button>
      )}
    </div>
  );
}
