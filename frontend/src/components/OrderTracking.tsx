import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { useSaveTrackingNumber, useShipOrder } from '@/hooks/useOrders'
import { MAX_TRACKING_NUMBER_LENGTH } from '@/schemas/order.schema'
import type { Order } from '@/schemas/order.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import { FormDialog } from './FormDialog'
import styles from './OrderTracking.module.css'

// The number may be known, or corrected, before and after the shipment
export function OrderTracking({ order }: { order: Order }) {
    const { mutate, error, isPending, isSuccess } = useSaveTrackingNumber(order.id)
    // Null shows the saved number, which the shipment may change too
    const [typed, setTyped] = useState<string | null>(null)
    const value = typed ?? order.trackingNumber ?? ''
    const trackingNumber = value.trim()

    const save = (event: SubmitEvent) => {
        event.preventDefault()
        mutate(trackingNumber, { onSuccess: () => setTyped(null) })
    }

    return (
        <form onSubmit={save} aria-label="Suivi du colis" className={styles.form}>
            <Field
                label="Numéro de suivi (facultatif)"
                maxLength={MAX_TRACKING_NUMBER_LENGTH}
                value={value}
                onChange={(event) => setTyped(event.target.value)}
            />
            <button
                type="submit"
                className={styles.save}
                disabled={isPending || !trackingNumber || trackingNumber === order.trackingNumber}
            >
                Enregistrer le numéro
            </button>
            {error && <ErrorAlert error={error} />}
            {isSuccess && <p role="status">Numéro de suivi enregistré.</p>}
        </form>
    )
}

// Asks for the tracking number and confirms the shipment at the same time
export function ShipmentDialog({ order, onClose }: { order: Order; onClose: () => void }) {
    const { mutate, error, isPending } = useShipOrder(order.id)
    const [typed, setTyped] = useState(order.trackingNumber ?? '')

    return (
        <FormDialog
            title={`Expédier la commande ${order.id}`}
            isDirty={typed !== (order.trackingNumber ?? '')}
            isPending={isPending}
            submitLabel="Confirmer l’expédition"
            onSubmit={(event, close) => {
                event.preventDefault()
                mutate(typed.trim(), { onSuccess: close })
            }}
            onClose={onClose}
        >
            <p>La commande sera marquée comme expédiée, sans retour possible.</p>
            <Field
                label="Numéro de suivi (facultatif)"
                maxLength={MAX_TRACKING_NUMBER_LENGTH}
                value={typed}
                onChange={(event) => setTyped(event.target.value)}
            />
            {error && <ErrorAlert error={error} />}
        </FormDialog>
    )
}
