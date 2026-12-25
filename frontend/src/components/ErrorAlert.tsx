import { errorMessage } from '@/lib/http-client'

interface ErrorAlertProps {
    error: unknown
    onRetry?: () => void
}

export function ErrorAlert({ error, onRetry }: ErrorAlertProps) {
    return (
        <div role="alert" className="error">
            <p>{errorMessage(error)}</p>
            {onRetry && (
                <button type="button" onClick={onRetry}>
                    Réessayer
                </button>
            )}
        </div>
    )
}
