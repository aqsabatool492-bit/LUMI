export default function Card({ children, className = '', hover = false, ...rest }) {
  return (
    <div className={`lumi-card ${hover ? 'lumi-card--hover' : ''} ${className}`} {...rest}>
      {children}
    </div>
  );
}
