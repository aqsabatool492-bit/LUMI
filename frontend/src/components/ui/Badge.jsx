export default function Badge({ children, tone = 'default', className = '' }) {
  const toneClass = tone === 'default' ? '' : `lumi-badge--${tone}`;
  return <span className={`lumi-badge ${toneClass} ${className}`}>{children}</span>;
}
