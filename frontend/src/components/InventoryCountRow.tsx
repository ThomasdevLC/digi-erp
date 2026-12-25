import { useId } from 'react'
import { formatGap, formatNumber } from '@/lib/format'
import { parseQuantity } from '@/schemas/stock.schema'
import type { Stock } from '@/schemas/stock.schema'
import type { Count } from '@/store/inventory-draft.store'

interface InventoryCountRowProps {
    stock: Stock
    count: Count | undefined
    error: string | undefined
    onChange: (count: Count) => void
}

export function InventoryCountRow({ stock, count, error, onChange }: InventoryCountRowProps) {
    const errorId = useId()
    const quantity = count ? parseQuantity(count.counted) : null
    const hasChanged = count !== undefined && count.expected !== stock.quantity
    const isInvalid = count !== undefined && quantity === null

    let message: string | undefined
    if (isInvalid) message = 'Nombre entier de 0 à 1 000 000'
    else if (hasChanged)
        message = `Le stock est passé de ${count.expected} à ${stock.quantity} depuis la saisie`
    else message = error

    return (
        <tr>
            <td>{stock.itemName}</td>
            <td>{formatNumber(stock.quantity)}</td>
            <td>
                <input
                    aria-label={`Quantité comptée de ${stock.itemName}`}
                    aria-invalid={message !== undefined}
                    aria-describedby={message ? errorId : undefined}
                    inputMode="numeric"
                    value={count?.counted ?? ''}
                    onChange={(event) =>
                        onChange({ expected: stock.quantity, counted: event.target.value })
                    }
                />
                {message && (
                    <span id={errorId} className="error">
                        {message}
                    </span>
                )}
                {hasChanged && !isInvalid && (
                    <button
                        type="button"
                        aria-label={`Garder la quantité comptée de ${stock.itemName}`}
                        onClick={() => onChange({ ...count, expected: stock.quantity })}
                    >
                        Garder ma quantité
                    </button>
                )}
            </td>
            <td>{quantity !== null && formatGap(quantity - stock.quantity)}</td>
        </tr>
    )
}
