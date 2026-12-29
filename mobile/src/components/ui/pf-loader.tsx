interface PfLoaderProps {
  className?: string;
}

const PfLoader = ({ className }: PfLoaderProps) => (
  <div className={`pf-loader ${className || ''}`} aria-hidden="true">
    <div className="pf-face" />
    <div className="pf-face" />
    <div className="pf-face" />
    <div className="pf-face" />
  </div>
);

export default PfLoader;
