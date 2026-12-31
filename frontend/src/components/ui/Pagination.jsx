import { ChevronLeft, ChevronRight } from 'lucide-react';

/**
 * Pagination control for the backend's PageResponse shape:
 * { content, page, size, totalElements, totalPages, first, last }
 */
export default function Pagination({ page, totalPages, totalElements, onChange, disabled = false }) {
  if (!totalPages || totalPages <= 1) return null;
  const current = (page ?? 0) + 1;
  return (
    <div className="lumi-pagination">
      <span className="lumi-muted" style={{ fontSize: 12.5 }}>
        Page {current} of {totalPages}
        {typeof totalElements === 'number' ? ` · ${totalElements} total` : ''}
      </span>
      <div style={{ display: 'flex', gap: 8 }}>
        <button
          className="lumi-btn lumi-btn--secondary lumi-btn--sm"
          disabled={disabled || page <= 0}
          onClick={() => onChange(page - 1)}
        >
          <ChevronLeft size={14} /> Previous
        </button>
        <button
          className="lumi-btn lumi-btn--secondary lumi-btn--sm"
          disabled={disabled || current >= totalPages}
          onClick={() => onChange(page + 1)}
        >
          Next <ChevronRight size={14} />
        </button>
      </div>
    </div>
  );
}
