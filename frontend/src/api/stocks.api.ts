import { request } from '@/lib/http-client'
import { historyEntrySchema } from '@/schemas/customer.schema'
import { pageSchema } from '@/schemas/reference.schema'
import { stockPageSchema, stockSchema } from '@/schemas/stock.schema'
import type { Stock, StockCorrection, StockSearch } from '@/schemas/stock.schema'

const PAGE_SIZE = 10

export function fetchStocks({ name, sort, direction, page = 1 }: StockSearch) {
    const params = new URLSearchParams({ page: String(page - 1), size: String(PAGE_SIZE) })
    if (name) params.set('name', name)
    if (sort) params.set('sort', sort)
    if (direction) params.set('direction', direction)
    return request(`/stocks?${params}`, stockPageSchema)
}

const MAX_PAGE_SIZE = 100

// The whole list is needed to enter an inventory
export async function fetchAllStocks(): Promise<Stock[]> {
    const fetchPage = (page: number) =>
        request(`/stocks?page=${page}&size=${MAX_PAGE_SIZE}`, stockPageSchema)
    const first = await fetchPage(0)
    const others = await Promise.all(
        Array.from({ length: Math.max(first.totalPages - 1, 0) }, (_, index) =>
            fetchPage(index + 1),
        ),
    )
    return [first, ...others].flatMap(({ content }) => content)
}

export const fetchStock = (id: string) => request(`/stocks/${id}`, stockSchema)

export const fetchMovements = (id: string, page: number) =>
    request(
        `/stocks/${id}/mouvements?page=${page - 1}&size=${PAGE_SIZE}`,
        pageSchema(historyEntrySchema),
    )

export const correctStock = (id: number, correction: StockCorrection) =>
    request(`/stocks/${id}/quantite`, stockSchema, { method: 'PUT', body: correction })
