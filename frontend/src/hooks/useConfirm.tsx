import { useRef, useState } from 'react'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import type { Confirmation } from '@/components/ConfirmDialog'

interface Request extends Confirmation {
    id: number
    answer: (confirmed: boolean) => void
}

// The page shows "dialog", which disappears with it, and waits for the answer of "confirm"
export function useConfirm() {
    // A closed dialog stays here until its "close" event, which browsers send a little later:
    // a question asked in between needs its own dialog, and both need their own answer
    const [requests, setRequests] = useState<Request[]>([])
    const lastId = useRef(0)

    const confirm = (confirmation: Confirmation) =>
        new Promise<boolean>((resolve) => {
            const request = { ...confirmation, id: ++lastId.current, answer: resolve }
            setRequests((current) => [...current, request])
        })

    const confirmLoss = (isDirty: boolean) =>
        isDirty
            ? confirm({
                  title: 'Abandonner la saisie ?',
                  message: 'Ce que vous avez saisi n’est pas enregistré et sera perdu.',
                  danger: true,
              })
            : Promise.resolve(true)

    const dialog = requests.map(({ id, title, message, danger, answer }) => (
        <ConfirmDialog
            key={id}
            title={title}
            message={message}
            danger={danger}
            onAnswer={(confirmed) => {
                setRequests((current) => current.filter((request) => request.id !== id))
                answer(confirmed)
            }}
        />
    ))

    return { confirm, confirmLoss, dialog }
}
