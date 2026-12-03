type MetricCardProps = {
  label: string;
  value: string;
  detail: string;
  tone?: string;
};

export function MetricCard({
  label,
  value,
  detail,
  tone = "",
}: MetricCardProps) {
  return (
    <div className="metric">
      <span className="metric-label">{label}</span>
      <strong className={tone}>{value}</strong>
      <span className="metric-detail">{detail}</span>
    </div>
  );
}
