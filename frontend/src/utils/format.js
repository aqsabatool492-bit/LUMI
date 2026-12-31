/** Small formatting helpers shared by the LUMI modules. */

export function formatDateTime(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatDate(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: '2-digit' });
}

export function titleCase(value) {
  if (!value) return '';
  return String(value)
    .toLowerCase()
    .split(/[_\s]+/)
    .filter(Boolean)
    .map((w) => w[0].toUpperCase() + w.slice(1))
    .join(' ');
}

export const TICKET_STATUSES = ['OPEN', 'IN_PROGRESS', 'PENDING', 'RESOLVED', 'CLOSED'];
export const TICKET_PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];
export const FEEDBACK_STATUSES = ['NEW', 'REVIEWED', 'RESOLVED', 'DISMISSED'];

export function statusTone(status) {
  switch (String(status || '').toUpperCase()) {
    case 'OPEN':
    case 'NEW':
      return 'indigo';
    case 'IN_PROGRESS':
    case 'PENDING':
    case 'REVIEWED':
      return 'warning';
    case 'RESOLVED':
    case 'CLOSED':
    case 'DISMISSED':
      return 'success';
    default:
      return 'default';
  }
}

export function priorityTone(priority) {
  switch (String(priority || '').toUpperCase()) {
    case 'URGENT':
      return 'danger';
    case 'HIGH':
      return 'warning';
    case 'MEDIUM':
      return 'indigo';
    default:
      return 'default';
  }
}
