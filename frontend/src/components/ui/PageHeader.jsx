export default function PageHeader({ title, subtitle, actions }) {
  return (
    <div className="lumi-page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="lumi-page-header__sub">{subtitle}</p>}
      </div>
      {actions && <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>{actions}</div>}
    </div>
  );
}
