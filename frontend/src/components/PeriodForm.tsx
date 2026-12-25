import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { ApiError } from '@/lib/http-client'
import type { Period } from '@/schemas/statistics.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'

interface PeriodFormProps {
    period: Period
    error: unknown
    onShow: (period: Period) => void
    onRetry: () => void
}

// The API checks the period and explains what is wrong
export function PeriodForm({ period, error, onShow, onRetry }: PeriodFormProps) {
    const [typed, setTyped] = useState(period)
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const hasFieldErrors = Object.keys(fieldErrors).length > 0

    const show = (event: SubmitEvent) => {
        event.preventDefault()
        if (typed.start === period.start && typed.end === period.end) onRetry()
        else onShow(typed)
    }

    return (
        <>
            <form onSubmit={show} noValidate>
                <Field
                    label="Du"
                    type="date"
                    value={typed.start}
                    error={fieldErrors.start}
                    onChange={(event) => setTyped({ ...typed, start: event.target.value })}
                />
                <Field
                    label="Au (inclus)"
                    type="date"
                    value={typed.end}
                    error={fieldErrors.end}
                    onChange={(event) => setTyped({ ...typed, end: event.target.value })}
                />
                <button type="submit">Afficher</button>
            </form>
            {error != null && (
                <ErrorAlert error={error} onRetry={hasFieldErrors ? undefined : onRetry} />
            )}
        </>
    )
}
