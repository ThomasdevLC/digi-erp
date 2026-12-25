import { useMutation } from '@tanstack/react-query'
import { download } from '@/lib/http-client'
import { ErrorAlert } from './ErrorAlert'

export function DownloadButton({ path, label }: { path: string; label: string }) {
    const { mutate, error, isPending } = useMutation({ mutationFn: () => download(path) })

    return (
        <div>
            <button type="button" disabled={isPending} onClick={() => mutate()}>
                {isPending ? 'Téléchargement…' : label}
            </button>
            {error && <ErrorAlert error={error} />}
        </div>
    )
}
