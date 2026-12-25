import { useState } from 'react'
import { orderMessagePath } from '@/api/messages.api'
import type { OrderMessageType } from '@/api/messages.api'
import { useOrderMessage, useSendOrderMessage } from '@/hooks/useMessages'
import type { Order } from '@/schemas/order.schema'
import { DownloadButton } from './DownloadButton'
import { ErrorAlert } from './ErrorAlert'
import { MessagePreview } from './MessagePreview'

export function OrderCommunication({ order }: { order: Order }) {
    const [type, setType] = useState<OrderMessageType>()

    return (
        <>
            <div className="actions">
                <button type="button" onClick={() => setType('confirmation')}>
                    Aperçu de la confirmation
                </button>
                {order.status === 'DONE' && (
                    <button type="button" onClick={() => setType('avis-expedition')}>
                        Aperçu de l’avis d’expédition
                    </button>
                )}
                {order.status !== 'PENDING' && (
                    <DownloadButton
                        path={`/commandes/${order.id}/bon-de-preparation.pdf`}
                        label="Bon de préparation (PDF)"
                    />
                )}
            </div>
            {type && <OrderMessage key={type} orderId={order.id} type={type} />}
        </>
    )
}

function OrderMessage({ orderId, type }: { orderId: number; type: OrderMessageType }) {
    const { data: message, isPending, error, refetch } = useOrderMessage(orderId, type)
    const sending = useSendOrderMessage(orderId, type)

    if (isPending) return <p role="status">Chargement…</p>
    if (error) return <ErrorAlert error={error} onRetry={() => void refetch()} />

    return (
        <>
            <MessagePreview message={message} />
            <div className="actions">
                {message.unavailableReason ? (
                    <p>{message.unavailableReason}</p>
                ) : (
                    <button
                        type="button"
                        disabled={sending.isPending}
                        onClick={() => sending.mutate()}
                    >
                        {sending.isPending ? 'Envoi…' : `Envoyer à ${message.recipient}`}
                    </button>
                )}
                <DownloadButton
                    path={`${orderMessagePath(orderId, type)}/courrier.pdf`}
                    label="Courrier (PDF)"
                />
            </div>
            {sending.error && <ErrorAlert error={sending.error} />}
            {sending.isSuccess && <p role="status">Email envoyé.</p>}
        </>
    )
}
