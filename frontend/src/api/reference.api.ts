import { z } from 'zod'
import { request, send } from '@/lib/http-client'
import { pageSchema, settingSchema, townSchema } from '@/schemas/reference.schema'
import type { PageOf } from '@/schemas/reference.schema'

const PAGE_SIZE = 20

export interface ListSearch {
    search: string
    page: number
}

export function fetchReferences<T>(
    path: string,
    schema: z.ZodType<T>,
    { search, page }: ListSearch,
): Promise<PageOf<T>> {
    const params = new URLSearchParams({ page: String(page - 1), size: String(PAGE_SIZE) })
    if (search) params.set('search', search)
    return request(`${path}?${params}`, pageSchema(schema))
}

const MAX_PAGE_SIZE = 100

// A figure about the whole list needs every page of it, or fails
export async function fetchAllReferences<T>(path: string, schema: z.ZodType<T>): Promise<T[]> {
    const fetchPage = (page: number) =>
        request(`${path}?page=${page}&size=${MAX_PAGE_SIZE}`, pageSchema(schema))
    const first = await fetchPage(0)
    const others = await Promise.all(
        Array.from({ length: Math.max(first.totalPages - 1, 0) }, (_, index) =>
            fetchPage(index + 1),
        ),
    )
    const all = [first, ...others].flatMap(({ content }) => content)
    if (all.length !== first.totalElements) throw new Error('The list changed during the reading')
    return all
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
