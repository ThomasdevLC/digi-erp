import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { createRoute } from '@tanstack/react-router'
import { DownloadButton } from '@/components/DownloadButton'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Field } from '@/components/Field'
import { MessagePreview } from '@/components/MessagePreview'
import { useReplenishment, useSendReplenishment } from '@/hooks/useMessages'
import { checkAccess } from '@/lib/access'
import { ApiError } from '@/lib/http-client'
import { Route as authenticatedRoute } from './authenticated'

export const Route = createRoute({
    getParentRoute: () => authenticatedRoute,
    path: '/reapprovisionnement',
    beforeLoad: ({ context }) => checkAccess(context.user, '/reapprovisionnement'),
    component: ReplenishmentPage,
})

function ReplenishmentPage() {
    const { data: message, isPending, error, refetch } = useReplenishment()

    return (
        <>
            <h1>Réapprovisionnement</h1>
            {isPending && <p role="status">Chargement…</p>}
            {error && <ErrorAlert error={error} onRetry={() => void refetch()} />}
            {message && !error && (
                <>
                    <MessagePreview message={message} />
                    <DownloadButton
                        path="/reapprovisionnement/message.txt"
                        label="Télécharger le message (texte)"
                    />
                    {message.unavailableReason ? <p>{message.unavailableReason}</p> : <SendForm />}
                </>
            )}
        </>
    )
}

function SendForm() {
    const [recipient, setRecipient] = useState('')
    const { mutate, error, isPending, isSuccess, reset } = useSendReplenishment()
    const fieldError = error instanceof ApiError ? error.fieldErrors.recipient : undefined

    const send = (event: SubmitEvent) => {
        event.preventDefault()
        mutate(recipient)
    }

    return (
        <form onSubmit={send} aria-label="Envoi du message" noValidate>
            <Field
                label="Adresse email du destinataire"
                type="email"
                value={recipient}
                error={fieldError}
                onChange={(event) => {
                    setRecipient(event.target.value)
                    reset()
                }}
            />
            {error && !fieldError && <ErrorAlert error={error} />}
            {isSuccess && <p role="status">Email envoyé.</p>}
            <button type="submit" disabled={isPending}>
                {isPending ? 'Envoi…' : 'Envoyer'}
            </button>
        </form>
    )
}
