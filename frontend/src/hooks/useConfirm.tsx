import { useState } from 'react'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import type { Confirmation } from '@/components/ConfirmDialog'

// The page shows "dialog", which disappears with it, and waits for the answer of "confirm"
export function useConfirm() {
    const [request, setRequest] = useState<
        (Confirmation & { answer: (confirmed: boolean) => void }) | null
    >(null)

    const confirm = (confirmation: Confirmation) =>
        new Promise<boolean>((resolve) => setRequest({ ...confirmation, answer: resolve }))

    const dialog = request && (
        <ConfirmDialog
            title={request.title}
            message={request.message}
            danger={request.danger}
            onAnswer={(confirmed) => {
                setRequest(null)
                request.answer(confirmed)
            }}
        />
    )

    return { confirm, dialog }
}
