type Props<Status extends string> = {
  options: { value: Status | null; label: string }[] // null means "no filter"
  current: Status | null
  onChange: (status: Status | null) => void
}

export default function StatusFilter<Status extends string>({ options, current, onChange }: Props<Status>) {
  return (
    <div className="filter" role="group" aria-label="Filter by status">
      {options.map(({ value, label }) => (
        <button key={label} type="button" aria-pressed={value === current} onClick={() => onChange(value)}>
          {label}
        </button>
      ))}
    </div>
  )
}
