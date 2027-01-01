type Props = { label: string; value: number; max: number }

export default function ProgressBar({ label, value, max }: Props) {
  return (
    <div className="progress">
      <span>{label}</span>
      <div role="progressbar" aria-label={label} aria-valuenow={value} aria-valuemin={0} aria-valuemax={max}>
        <div style={{ width: `${(value / max) * 100}%` }} />
      </div>
    </div>
  )
}
