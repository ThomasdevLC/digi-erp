import { useId, useState } from 'react'
import type { SubmitEvent } from 'react'
import { useCorrectStock } from '@/hooks/useStocks'
import { CORRECTION_REASONS, MAX_COMMENT_LENGTH, parseQuantity } from '@/schemas/stock.schema'
import type { Stock } from '@/schemas/stock.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'

export function StockCorrectionForm({ stock }: { stock: Stock }) {
    const reasonId = useId()
    const { mutate, reset, error, isPending, isSuccess } = useCorrectStock(stock.id)
    const [typed, setTyped] = useState('')
    const [reason, setReason] = useState('')
    const [comment, setComment] = useState('')
    // Quantity displayed when the new one was typed: a later change must not go unnoticed
    const [seen, setSeen] = useState(stock.quantity)
    const quantity = parseQuantity(typed)

    const submit = (event: SubmitEvent) => {
        event.preventDefault()
        if (quantity === null || !reason) return
        mutate(
            { expectedQuantity: seen, quantity, reason, comment },
            {
                onSuccess: (saved) => {
                    setSeen(saved.quantity)
                    setTyped('')
                    setReason('')
                    setComment('')
                },
            },
        )
    }

    return (
        <form onSubmit={submit} aria-label="Correction du stock">
            <Field
                label="Nouvelle quantité"
                inputMode="numeric"
                value={typed}
                error={typed && quantity === null ? 'Nombre entier de 0 à 1 000 000' : undefined}
                onChange={(event) => {
                    setTyped(event.target.value)
                    setSeen(stock.quantity)
                }}
            />
            <div className="field">
                <label htmlFor={reasonId}>Motif</label>
                <select
                    id={reasonId}
                    value={reason}
                    onChange={(event) => setReason(event.target.value)}
                >
                    <option value="">Choisir un motif</option>
                    {Object.entries(CORRECTION_REASONS).map(([value, label]) => (
                        <option key={value} value={value}>
                            {label}
                        </option>
                    ))}
                </select>
            </div>
            <Field
                label="Commentaire (facultatif)"
                maxLength={MAX_COMMENT_LENGTH}
                value={comment}
                onChange={(event) => setComment(event.target.value)}
            />
            {error && <ErrorAlert error={error} />}
            {typed && seen !== stock.quantity && (
                <p>
                    Le stock est passé de {seen} à {stock.quantity} pendant la saisie.{' '}
                    <button
                        type="button"
                        onClick={() => {
                            setSeen(stock.quantity)
                            reset()
                        }}
                    >
                        Garder ma quantité
                    </button>
                </p>
            )}
            {isSuccess && !typed && <p role="status">Stock corrigé.</p>}
            <button type="submit" disabled={isPending || quantity === null || !reason}>
                {isPending ? 'Enregistrement…' : 'Corriger le stock'}
            </button>
        </form>
    )
}
