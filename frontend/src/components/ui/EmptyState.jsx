import { Inbox } from 'lucide-react';

export default function EmptyState({ icon: Icon = Inbox, title, description, action }) {
  return (
    <div className="lumi-state">
      <div className="lumi-state__icon">
        <Icon size={24} />
      </div>
      <div className="lumi-state__title">{title}</div>
      {description && <p className="lumi-state__text">{description}</p>}
      {action}
    </div>
  );
}
