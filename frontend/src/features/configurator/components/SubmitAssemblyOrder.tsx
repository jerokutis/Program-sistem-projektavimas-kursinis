import { useEffect, useRef, useState, type FormEvent } from 'react'
import { euro } from '../buildBudget'
import type { PartId } from '../savedBuild'
import type { OrderReceipt } from '../../orders/orderStatus'

type SubmitAssemblyOrderProps = {
  companyId: string
  parts: Record<PartId, number>
  budget: number
  totalCents: number
  onCancel: () => void
  onSubmitted: (order: OrderReceipt) => void
}

export default function SubmitAssemblyOrder({
                                              companyId,
                                              parts,
                                              budget,
                                              totalCents,
                                              onCancel,
                                              onSubmitted,
                                            }: SubmitAssemblyOrderProps) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (dialog.current && !dialog.current.open) {
      dialog.current.showModal()
    }
  }, [])

  function cancel() {
    if (busy) return

    dialog.current?.close()
    onCancel()
  }

  async function submitOrder(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return

    const fields = new FormData(event.currentTarget)
    setBusy(true)
    setError('')

    try {
      const response = await fetch(`/api/companies/${companyId}/orders`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          customerName: String(fields.get('customerName') ?? '').trim(),
          customerEmail: String(fields.get('customerEmail') ?? '').trim(),
          build: { ...parts, budget },
        }),
      })

      if (!response.ok) {
        const failure: { message?: string } | null = await response
            .json()
            .catch(() => null)
        throw new Error(failure?.message || 'Nepavyko pateikti užsakymo.')
      }

      const submitted: OrderReceipt = await response.json()
      dialog.current?.close()
      onSubmitted(submitted)
    } catch (cause) {
      setError(
          cause instanceof Error && !(cause instanceof TypeError)
              ? cause.message
              : 'Nepavyko susisiekti su serveriu.',
      )
    } finally {
      setBusy(false)
    }
  }

  return (
      <dialog
          ref={dialog}
          className="assembly-order-dialog"
          aria-labelledby="order-dialog-title"
          onCancel={(event) => {
            event.preventDefault()
            cancel()
          }}
      >
        <h2 id="order-dialog-title">Užsakyti komplektaciją</h2>
        <p className="live-total">
          Dalių kaina <strong>{euro.format(totalCents / 100)}</strong>
        </p>

        <form className="assembly-order-form" onSubmit={submitOrder}>
          <label htmlFor="order-customer-name">Vardas</label>
          <input
              id="order-customer-name"
              name="customerName"
              autoComplete="name"
              maxLength={100}
              required
              disabled={busy}
          />

          <label htmlFor="order-customer-email">El. paštas</label>
          <input
              id="order-customer-email"
              name="customerEmail"
              type="email"
              autoComplete="email"
              maxLength={254}
              required
              disabled={busy}
          />

          {error && <p role="alert">{error}</p>}

          <div className="order-actions">
            <button
                type="button"
                className="order-cancel"
                disabled={busy}
                onClick={cancel}
            >
              Atšaukti
            </button>
            <button type="submit" className="order-primary" disabled={busy}>
              {busy ? 'Pateikiama…' : 'Pateikti užsakymą'}
            </button>
          </div>
        </form>
      </dialog>
  )
}
