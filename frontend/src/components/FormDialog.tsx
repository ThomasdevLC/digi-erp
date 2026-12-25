import { useEffect, useId, useRef } from 'react'
import type { KeyboardEvent, ReactNode, SubmitEvent } from 'react'
import { useConfirm } from '@/hooks/useConfirm'
import { Icon } from './Icon'
import styles from './FormDialog.module.css'

interface FormDialogProps {
    title: string
    size?: 'small' | 'medium' | 'large'
    // Something typed would be lost
    isDirty?: boolean
    isPending: boolean
    // Without it, there is nothing to submit
    submitLabel?: string
    pendingLabel?: string
    canSubmit?: boolean
    cancelLabel?: string
    // Other buttons, before the main one
    extraButtons?: ReactNode
    // "close" ends the dialog without any question, once the form is saved
    onSubmit: (event: SubmitEvent<HTMLFormElement>, close: () => void) => void
    onClose: () => void
    children: ReactNode
}

// Every way out goes through the closing of the dialog, which gives the focus back
export function FormDialog({
    title,
    size = 'small',
    isDirty = false,
    isPending,
    submitLabel,
    pendingLabel = 'Enregistrement…',
    canSubmit = true,
    cancelLabel = 'Annuler',
    extraButtons,
    onSubmit,
    onClose,
    children,
}: FormDialogProps) {
    const titleId = useId()
    const dialog = useRef<HTMLDialogElement>(null)
    const { confirm, dialog: confirmation } = useConfirm()

    useEffect(() => dialog.current?.showModal(), [])

    const leave = async () => {
        // A refusal of the API must not go unnoticed
        if (isPending) return
        const confirmed =
            !isDirty ||
            (await confirm({
                title: 'Abandonner la saisie ?',
                message: 'Ce que vous avez saisi n’est pas enregistré et sera perdu.',
                danger: true,
            }))
        if (confirmed) dialog.current?.close()
    }

    // Browsers let a repeated Escape close the dialog without asking: the key is handled here
    const leaveOnEscape = (event: KeyboardEvent) => {
        if (event.key !== 'Escape') return
        event.preventDefault()
        void leave()
    }

    return (
        <>
            <dialog
                ref={dialog}
                className={styles.dialog}
                data-size={size}
                aria-labelledby={titleId}
                onKeyDown={leaveOnEscape}
                onCancel={(event) => {
                    event.preventDefault()
                    void leave()
                }}
                onClose={onClose}
            >
                <header className={styles.header}>
                    <h2 id={titleId}>{title}</h2>
                    <button
                        type="button"
                        aria-label="Fermer"
                        disabled={isPending}
                        onClick={() => void leave()}
                    >
                        <Icon name="close" />
                    </button>
                </header>
                <form
                    className={styles.form}
                    onSubmit={(event) => onSubmit(event, () => dialog.current?.close())}
                    aria-labelledby={titleId}
                    noValidate
                >
                    <div className={styles.body}>{children}</div>
                    <div className={styles.buttons}>
                        <button type="button" disabled={isPending} onClick={() => void leave()}>
                            {cancelLabel}
                        </button>
                        {extraButtons}
                        {submitLabel && (
                            <button type="submit" disabled={isPending || !canSubmit}>
                                {isPending ? pendingLabel : submitLabel}
                            </button>
                        )}
                    </div>
                </form>
            </dialog>
            {/* Beside the dialog and not inside, for its events not to reach it */}
            {confirmation}
        </>
    )
}
