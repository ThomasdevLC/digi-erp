import { z } from 'zod'
import { useAuthStore } from '@/store/auth.store'

const BASE = '/api'
const DEFAULT_MESSAGE = 'Une erreur est survenue, réessayez plus tard'

const errorSchema = z.object({
    message: z.string(),
    fieldErrors: z.record(z.string(), z.string()).nullish(),
})

export class ApiError extends Error {
    readonly status: number
    readonly fieldErrors: Record<string, string>

    constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
        super(message)
        this.name = 'ApiError'
        this.status = status
        this.fieldErrors = fieldErrors
    }
}

interface RequestOptions {
    method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
    body?: unknown
    // Login and logout handle a 401 themselves instead of ending the session.
    ignoreUnauthorized?: boolean
}

export async function request<T>(
    path: string,
    schema: z.ZodType<T>,
    options: RequestOptions = {},
): Promise<T> {
    const response = await send(path, options)
    return schema.parse(await response.json())
}

export async function send(
    path: string,
    { method = 'GET', body, ignoreUnauthorized = false }: RequestOptions = {},
): Promise<Response> {
    const { token } = useAuthStore.getState()
    const headers = new Headers()
    if (token) headers.set('Authorization', `Bearer ${token}`)
    if (body !== undefined) headers.set('Content-Type', 'application/json')

    let response: Response
    try {
        response = await fetch(`${BASE}${path}`, {
            method,
            headers,
            body: body === undefined ? undefined : JSON.stringify(body),
        })
    } catch {
        throw new ApiError(0, 'Serveur injoignable, vérifiez votre connexion')
    }

    if (response.ok) return response

    // A late answer to a previous session must not close the current one
    if (response.status === 401 && !ignoreUnauthorized && useAuthStore.getState().token === token) {
        useAuthStore.getState().expireSession()
    }
    throw await toApiError(response)
}

// The token stays in the header: a plain link to the file would need it in the address
export async function download(path: string): Promise<void> {
    const response = await send(path)
    const [, filename = 'document'] =
        /filename="([^"]+)"/.exec(response.headers.get('Content-Disposition') ?? '') ?? []
    const url = URL.createObjectURL(await response.blob())
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    link.click()
    URL.revokeObjectURL(url)
}

async function toApiError(response: Response): Promise<ApiError> {
    const body: unknown = await response.json().catch(() => null)
    const error = errorSchema.safeParse(body)
    return error.success
        ? new ApiError(response.status, error.data.message, error.data.fieldErrors ?? {})
        : new ApiError(response.status, DEFAULT_MESSAGE)
}

export const fieldErrorsOf = (error: unknown): Record<string, string | undefined> =>
    error instanceof ApiError ? error.fieldErrors : {}

export function errorMessage(error: unknown): string {
    return error instanceof ApiError ? error.message : DEFAULT_MESSAGE
}
