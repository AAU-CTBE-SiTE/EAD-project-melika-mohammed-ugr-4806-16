import type { ComponentProps } from 'react'

type Props = { label: string; error?: string } & ComponentProps<'input'>

// A label, an input and the backend's message for this field.
export default function TextField({ label, error, ...input }: Props) {
  const errorId = `${input.name}-error`
  return (
    <div className="field">
      <label htmlFor={input.name}>{label}</label>
      <input {...input} id={input.name} aria-invalid={!!error} aria-describedby={error ? errorId : undefined} />
      {error && (
        <p id={errorId} className="field-error">
          {error}
        </p>
      )}
    </div>
  )
}
