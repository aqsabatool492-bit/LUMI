import { Construction } from 'lucide-react';
import PageHeader from './ui/PageHeader';
import Card from './ui/Card';
import EmptyState from './ui/EmptyState';

/**
 * Honest placeholder for a module that is in the approved scope but not yet
 * implemented. It never shows fake data or pretends an action succeeded.
 */
export default function ModulePlaceholder({ title, subtitle, description, phase = 'Phase 5' }) {
  return (
    <>
      <PageHeader title={title} subtitle={subtitle} />
      <Card>
        <EmptyState
          icon={Construction}
          title={`${title} — coming in ${phase}`}
          description={description}
        />
      </Card>
    </>
  );
}
