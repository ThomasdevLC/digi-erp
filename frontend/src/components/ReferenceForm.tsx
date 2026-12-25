import { useEffect, useId, useRef } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import type { z } from 'zod'
import { useSaveReference } from '@/hooks/useReference'
import { ApiError } from '@/lib/http-client'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import { Icon } from './Icon'
import styles from './ReferenceForm.module.css'

export type FormValues = Record<string, string>

export interface FormField {
    name: string
    label: string
    inputMode?: 'numeric' | 'decimal'
}

interface ReferenceFormProps {
    title: string
    inputSchema: z.ZodType<Record<string, unknown>, FormValues>
    fields: FormField[]
    values: FormValues
    save: (input: unknown) => Promise<unknown>
    onClose: () => void
}

// Creation or update in a dialog, whose closing gives the focus back
export function ReferenceForm({
    title,
    inputSchema,
    fields,
    values,
    save,
    onClose,
}: ReferenceFormProps) {
    const titleId = useId()
    const dialog = useRef<HTMLDialogElement>(null)
    const { mutate, error, isPending } = useSaveReference(save)
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const {
        register,
        handleSubmit,
        setFocus,
        formState: { errors },
    } = useForm<FormValues, unknown, Record<string, unknown>>({
        resolver: zodResolver(inputSchema),
        defaultValues: values,
    })
    const firstField = fields[0].name
    const close = () => dialog.current?.close()

    useEffect(() => {
        dialog.current?.showModal()
        setFocus(firstField)
    }, [setFocus, firstField])

    return (
        <dialog
            ref={dialog}
            className={styles.dialog}
            aria-labelledby={titleId}
            // A refusal of the API must not go unnoticed
            onCancel={(event) => isPending && event.preventDefault()}
            onClose={onClose}
        >
            <header className={styles.header}>
                <h2 id={titleId}>{title}</h2>
                <button type="button" aria-label="Fermer" disabled={isPending} onClick={close}>
                    <Icon name="close" />
                </button>
            </header>
            <form
                className={styles.form}
                onSubmit={(event) =>
                    void handleSubmit((input) => mutate(input, { onSuccess: close }))(event)
                }
                aria-labelledby={titleId}
                noValidate
            >
                {fields.map(({ name, label, inputMode }) => (
                    <Field
                        key={name}
                        label={label}
                        inputMode={inputMode}
                        error={errors[name]?.message ?? fieldErrors[name]}
                        {...register(name)}
                    />
                ))}
                {error && <ErrorAlert error={error} />}
                <div className={styles.buttons}>
                    <button type="button" disabled={isPending} onClick={close}>
                        Annuler
                    </button>
                    <button type="submit" className="button-accent" disabled={isPending}>
                        {isPending ? 'Enregistrement…' : 'Valider'}
                    </button>
                </div>
            </form>
        </dialog>
    )
}
