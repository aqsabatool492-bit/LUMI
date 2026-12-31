export default function Button({
  children,
  variant = 'primary',
  size = 'md',
  block = false,
  loading = false,
  type = 'button',
  className = '',
  disabled,
  ...rest
}) {
  const classes = [
    'lumi-btn',
    `lumi-btn--${variant}`,
    size === 'sm' ? 'lumi-btn--sm' : '',
    block ? 'lumi-btn--block' : '',
    className,
  ]
    .filter(Boolean)
    .join(' ');

  return (
    <button type={type} className={classes} disabled={disabled || loading} {...rest}>
      {loading && <span className="lumi-spinner" aria-hidden="true" />}
      {children}
    </button>
  );
}
