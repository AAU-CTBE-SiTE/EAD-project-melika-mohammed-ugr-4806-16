import { useEffect, useRef, type ReactNode } from 'react'

type Props = {
  title: string
  confirmLabel: string
  onConfirm: () => void
  onClose: () => void // also runs after the Escape key
  children: ReactNode
}

// Asks before an action that cannot be undone. The browser's own <dialog> keeps the keyboard inside it.
export default function ConfirmDialog({ title, confirmLabel, onConfirm, onClose, children }: Props) {
  const dialog = useRef<HTMLDialogElement>(null)
  useEffect(() => dialog.current?.showModal(), [])

  return (
    <dialog ref={dialog} onClose={onClose} aria-labelledby="dialog-title">
      <h2 id="dialog-title">{title}</h2>
      <p>{children}</p>
      <div className="button-row">
        <button type="button" className="button secondary" onClick={() => dialog.current?.close()}>
          Go back
        </button>
        <button
          type="button"
          className="button"
          onClick={() => {
            dialog.current?.close()
            onConfirm()
          }}
        >
          {confirmLabel}
        </button>
      </div>
    </dialog>
  )
}
