import { useId } from 'react'
import type { ComponentProps } from 'react'

interface FieldProps extends ComponentProps<'input'> {
    label: string
    error?: string
    hint?: string
}

export function Field({ label, error, hint, ...input }: FieldProps) {
    const id = useId()
    const description = [hint && `${id}-hint`, error && `${id}-error`].filter(Boolean).join(' ')

    return (
        <div className="field">
            <label htmlFor={id}>{label}</label>
            <input
                id={id}
                aria-invalid={Boolean(error)}
                aria-describedby={description || undefined}
                {...input}
            />
            {hint && <small id={`${id}-hint`}>{hint}</small>}
            {error && (
                <span id={`${id}-error`} className="error">
                    {error}
                </span>
            )}
        </div>
    )
}
