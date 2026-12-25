import { useEffect, useId, useRef } from 'react'
import { Icon } from './Icon'
import styles from './ConfirmDialog.module.css'

export interface Confirmation {
    title?: string
    message: string
    // Something is lost or cut off
    danger?: boolean
}

interface ConfirmDialogProps extends Confirmation {
    onAnswer: (confirmed: boolean) => void
}

const CONFIRMED = 'confirmed'

// Every way out goes through the closing of the dialog, which gives the focus back
export function ConfirmDialog({
    title = 'Souhaitez-vous continuer ?',
    message,
    danger = false,
    onAnswer,
}: ConfirmDialogProps) {
    const id = useId()
    const dialog = useRef<HTMLDialogElement>(null)
    const close = (answer = '') => dialog.current?.close(answer)

    useEffect(() => dialog.current?.showModal(), [])

    return (
        <dialog
            ref={dialog}
            className={styles.dialog}
            data-danger={danger}
            aria-labelledby={`${id}-title`}
            aria-describedby={`${id}-message`}
            onClose={(event) => onAnswer(event.currentTarget.returnValue === CONFIRMED)}
        >
            <h2 id={`${id}-title`}>{title.replace(' ?', '\u00a0?')}</h2>
            <p id={`${id}-message`}>{message}</p>
            <div className={styles.buttons}>
                <button type="button" onClick={() => close()}>
                    Revenir
                </button>
                <button type="button" className={styles.confirm} onClick={() => close(CONFIRMED)}>
                    Continuer
                </button>
            </div>
            <button
                type="button"
                className={styles.close}
                aria-label="Fermer"
                onClick={() => close()}
            >
                <Icon name="close" />
            </button>
        </dialog>
    )
}
