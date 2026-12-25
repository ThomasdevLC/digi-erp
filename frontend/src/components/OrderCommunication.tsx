import { useState } from 'react'
import { orderMessagePath } from '@/api/messages.api'
import type { OrderMessageType } from '@/api/messages.api'
import { useOrderMessage, useSendOrderMessage } from '@/hooks/useMessages'
import type { Order } from '@/schemas/order.schema'
import { DownloadButton } from './DownloadButton'
import { ErrorAlert } from './ErrorAlert'
import { FormDialog } from './FormDialog'
import { MessagePreview } from './MessagePreview'
import { Panel } from './Panel'
import styles from './OrderCommunication.module.css'

const TITLES: Record<OrderMessageType, string> = {
    confirmation: 'Aperçu de la confirmation',
    'avis-expedition': 'Aperçu de l’avis d’expédition',
}

export function OrderCommunication({ order }: { order: Order }) {
    const [type, setType] = useState<OrderMessageType>()

    const preview = (previewed: OrderMessageType) => (
        <button type="button" onClick={() => setType(previewed)}>
            {TITLES[previewed]}
        </button>
    )

    return (
        <Panel title="Documents et messages">
            <div className={styles.documents}>
                {order.status !== 'PENDING' && (
                    <DownloadButton
                        path={`/commandes/${order.id}/bon-de-preparation.pdf`}
                        label="Bon de préparation (PDF)"
                    />
                )}
                {preview('confirmation')}
                {order.status === 'DONE' && preview('avis-expedition')}
            </div>
            {type && (
                <OrderMessage orderId={order.id} type={type} onClose={() => setType(undefined)} />
            )}
        </Panel>
    )
}

interface OrderMessageProps {
    orderId: number
    type: OrderMessageType
    onClose: () => void
}

function OrderMessage({ orderId, type, onClose }: OrderMessageProps) {
    const { data: message, isPending, error, refetch } = useOrderMessage(orderId, type)
    const sending = useSendOrderMessage(orderId, type)
    const canSend = message && !message.unavailableReason

    return (
        <FormDialog
            title={TITLES[type]}
            size="large"
            isPending={sending.isPending}
            cancelLabel="Revenir"
            submitLabel={canSend ? `Envoyer à ${message.recipient}` : undefined}
            pendingLabel="Envoi…"
            extraButtons={
                message && (
                    <DownloadButton
                        path={`${orderMessagePath(orderId, type)}/courrier.pdf`}
                        label="Courrier (PDF)"
                    />
                )
            }
            onSubmit={(event) => {
                event.preventDefault()
                sending.mutate()
            }}
            onClose={onClose}
        >
            {isPending && <p role="status">Chargement…</p>}
            {error && <ErrorAlert error={error} onRetry={() => void refetch()} />}
            {message && <MessagePreview message={message} />}
            {message?.unavailableReason && <p>{message.unavailableReason}</p>}
            {sending.error && <ErrorAlert error={sending.error} />}
            {sending.isSuccess && <p role="status">Email envoyé.</p>}
        </FormDialog>
    )
}
