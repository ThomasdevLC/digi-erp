import type { z } from 'zod'
import { request } from '@/lib/http-client'
import { pageSchema } from '@/schemas/reference.schema'
import type { PageOf } from '@/schemas/reference.schema'

const PAGE_SIZE = 10
const MAX_PAGE_SIZE = 100

type Filters = Record<string, string | number | undefined>

// Pages start at 1 on screen and at 0 in the API, an empty filter is left out
export function fetchPage<T>(
    path: string,
    schema: z.ZodType<T>,
    { page = 1, ...filters }: Filters & { page?: number },
    size = PAGE_SIZE,
): Promise<PageOf<T>> {
    const params = new URLSearchParams({ page: String(page - 1), size: String(size) })
    for (const [name, value] of Object.entries(filters)) {
        if (value !== undefined && value !== '') params.set(name, String(value))
    }
    return request(`${path}?${params}`, pageSchema(schema))
}

export async function fetchAllPages<T>(path: string, schema: z.ZodType<T>) {
    const first = await fetchPage(path, schema, {}, MAX_PAGE_SIZE)
    const others = await Promise.all(
        Array.from({ length: Math.max(first.totalPages - 1, 0) }, (_, index) =>
            fetchPage(path, schema, { page: index + 2 }, MAX_PAGE_SIZE),
        ),
    )
    const content = [first, ...others].flatMap((page) => page.content)
    return { content, totalElements: first.totalElements }
}
