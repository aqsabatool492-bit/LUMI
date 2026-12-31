import { AlertCircle, CheckCircle2, Info, TriangleAlert } from 'lucide-react';

const ICONS = {
  error: AlertCircle,
  success: CheckCircle2,
  info: Info,
  warning: TriangleAlert,
};

export default function Alert({ variant = 'info', children, className = '' }) {
  const Icon = ICONS[variant] ?? Info;
  return (
    <div className={`lumi-alert lumi-alert--${variant} ${className}`} role="alert">
      <Icon size={17} style={{ flexShrink: 0, marginTop: 1 }} />
      <div>{children}</div>
    </div>
  );
}
