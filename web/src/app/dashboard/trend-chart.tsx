export type TrendSeries = { name: string; color: string; values: Array<number | null> };

function lineSegments(values: Array<number | null>, width: number, height: number) {
  const left = 54;
  const right = width - 18;
  const top = 18;
  const bottom = height - 42;
  const xStep = values.length > 1 ? (right - left) / (values.length - 1) : 0;
  const segments: string[] = [];
  let current = "";

  values.forEach((value, index) => {
    if (value === null) {
      if (current) segments.push(current);
      current = "";
      return;
    }
    const x = left + xStep * index;
    const y = bottom - (Math.max(0, Math.min(100, value)) / 100) * (bottom - top);
    current += `${current ? " L" : "M"}${x.toFixed(1)} ${y.toFixed(1)}`;
  });
  if (current) segments.push(current);
  return { segments, left, right, top, bottom, xStep };
}

export function TrendChart({ labels, series }: { labels: string[]; series: TrendSeries[] }) {
  const width = 760;
  const height = 300;
  const plotTop = 18;
  const plotBottom = height - 42;
  const geometry = series.map((item) => ({ item, ...lineSegments(item.values, width, height) }));
  return (
    <div className="chart-frame">
      <svg className="trend-chart" viewBox={`0 0 ${width} ${height}`} role="img" aria-label="Weekly average correct answers by activity domain, measured as a percentage">
        {[0, 25, 50, 75, 100].map((value) => {
          const y = plotBottom - (value / 100) * (plotBottom - plotTop);
          return <g key={value}>
            <line x1="54" y1={y} x2={width - 18} y2={y} className="chart-grid" />
            <text x="42" y={y + 4} textAnchor="end" className="chart-axis">{value}</text>
          </g>;
        })}
        {labels.map((label, index) => {
          const x = 54 + (labels.length > 1 ? ((width - 72) / (labels.length - 1)) * index : 0);
          return <text key={`${label}-${index}`} x={x} y={height - 12} textAnchor="middle" className="chart-axis">{label}</text>;
        })}
        {geometry.map(({ item, segments, left, bottom, top, xStep }) => <g key={item.name}>
          {segments.map((segment, index) => <path key={index} d={segment} fill="none" stroke={item.color} strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />)}
          {item.values.map((value, index) => value === null ? null : (
            <circle key={`${item.name}-${index}`} cx={left + xStep * index} cy={bottom - (value / 100) * (bottom - top)} r="4.5" fill={item.color} stroke="white" strokeWidth="2" />
          ))}
        </g>)}
      </svg>
      <div className="chart-legend">
        {series.map((item) => <span key={item.name}><i style={{ backgroundColor: item.color }} />{item.name}</span>)}
      </div>
    </div>
  );
}
