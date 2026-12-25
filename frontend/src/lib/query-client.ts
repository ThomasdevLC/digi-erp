import { QueryClient } from '@tanstack/react-query'
import { ApiError } from './http-client'

const isClientError = (error: Error) =>
    error instanceof ApiError && error.status >= 400 && error.status < 500

export const createQueryClient = () =>
    new QueryClient({
        defaultOptions: {
            queries: {
                staleTime: 1000 * 60 * 5,
                retry: (failureCount, error) => !isClientError(error) && failureCount < 1,
            },
        },
    })
