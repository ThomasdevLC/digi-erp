import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { z } from 'zod'
import {
    deleteReference,
    fetchReferences,
    fetchSettings,
    fetchTowns,
    saveReference,
    updateSetting,
} from '@/api/reference.api'
import type { ListSearch } from '@/api/reference.api'

export const useReferences = <T>(path: string, schema: z.ZodType<T>, search: ListSearch) =>
    useQuery({
        queryKey: ['references', path, search],
        queryFn: () => fetchReferences(path, schema, search),
        placeholderData: keepPreviousData,
    })

export const useTowns = (search: string) =>
    useQuery({
        queryKey: ['references', '/communes', 'picker', search],
        queryFn: () => fetchTowns(search),
        enabled: search !== '',
    })

export const useSettings = () => useQuery({ queryKey: ['settings'], queryFn: fetchSettings })

// Reference data are shown on many pages: everything loaded has to be refreshed
function useRefreshingMutation<V>(mutationFn: (variables: V) => Promise<unknown>) {
    const queryClient = useQueryClient()
    return useMutation({ mutationFn, onSuccess: () => queryClient.invalidateQueries() })
}

export const useSaveReference = <T>(path: string, schema: z.ZodType<T>, id?: number) =>
    useRefreshingMutation((input: unknown) => saveReference(path, schema, id, input))

export const useDeleteReference = (path: string) =>
    useRefreshingMutation((id: number) => deleteReference(path, id))

export const useUpdateSetting = () => useRefreshingMutation(updateSetting)
