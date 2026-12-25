import { z } from 'zod'
import { request, send } from '@/lib/http-client'
import { settingSchema, townSchema } from '@/schemas/reference.schema'
import { fetchAllPages, fetchPage } from './pages'

const PAGE_SIZE = 20

export interface ListSearch {
    search: string
    page: number
}

export const fetchReferences = <T>(path: string, schema: z.ZodType<T>, search: ListSearch) =>
    fetchPage(path, schema, { ...search }, PAGE_SIZE)

// A figure about the whole list needs every page of it, or fails
export async function fetchAllReferences<T>(path: string, schema: z.ZodType<T>) {
    const { content, totalElements } = await fetchAllPages(path, schema)
    if (content.length !== totalElements) throw new Error('The list changed during the reading')
    return content
}

export const saveReference = <T>(
    path: string,
    schema: z.ZodType<T>,
    id: number | undefined,
    input: unknown,
) =>
    id === undefined
        ? request(path, schema, { method: 'POST', body: input })
        : request(`${path}/${id}`, schema, { method: 'PUT', body: input })

export const deleteReference = (path: string, id: number) =>
    send(`${path}/${id}`, { method: 'DELETE' })

export const fetchTowns = (search: string) =>
    fetchReferences('/communes', townSchema, { search, page: 1 })

export const fetchSettings = () => request('/parametres', z.array(settingSchema))

export const updateSetting = ({ code, value }: { code: string; value: number }) =>
    request(`/parametres/${code}`, settingSchema, { method: 'PUT', body: { value } })
