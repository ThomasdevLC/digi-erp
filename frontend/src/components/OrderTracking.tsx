import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { useConfirm } from '@/hooks/useConfirm'
import { useSaveTrackingNumber, useShipOrder } from '@/hooks/useOrders'
import { MAX_TRACKING_NUMBER_LENGTH } from '@/schemas/order.schema'
import type { Order } from '@/schemas/order.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'

// Actions depend on the status, the API checks them again
export function OrderTracking({ order }: { order: Order }) {
    const saving = useSaveTrackingNumber(order.id)
    const shipment = useShipOrder(order.id)
    const { confirm, dialog } = useConfirm()
    const [typed, setTyped] = useState(order.trackingNumber ?? '')
    const trackingNumber = typed.trim()
    const isPending = saving.isPending || shipment.isPending
    const error = shipment.error ?? saving.error

    if (order.status === 'PENDING') {
        return <p>L’expédition sera possible après la validation du conditionnement.</p>
    }

    const save = (event: SubmitEvent) => {
        event.preventDefault()
        shipment.reset()
        saving.mutate(trackingNumber)
    }

    const ship = async () => {
        const message = `La commande ${order.id} sera marquée comme expédiée.`
        if (!(await confirm({ message }))) return
        saving.reset()
        shipment.mutate(trackingNumber)
    }

    return (
        <form onSubmit={save} aria-label="Suivi du colis">
            {dialog}
            <Field
                label="Numéro de suivi (facultatif)"
                maxLength={MAX_TRACKING_NUMBER_LENGTH}
                value={typed}
                onChange={(event) => setTyped(event.target.value)}
            />
            {error && <ErrorAlert error={error} />}
            {saving.isSuccess && <p role="status">Numéro de suivi enregistré.</p>}
            <button
                type="submit"
                disabled={isPending || !trackingNumber || trackingNumber === order.trackingNumber}
            >
                Enregistrer le numéro
            </button>
            {order.status === 'ONGOING' && (
                <button type="button" disabled={isPending} onClick={() => void ship()}>
                    Expédier la commande
                </button>
            )}
        </form>
    )
}
