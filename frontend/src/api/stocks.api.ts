import { request } from '@/lib/http-client'
import { stockPageSchema } from '@/schemas/stock.schema'
import type { StockSearch } from '@/schemas/stock.schema'

const PAGE_SIZE = 10

export function fetchStocks({ name, sort, direction, page = 1 }: StockSearch) {
    const params = new URLSearchParams({ page: String(page - 1), size: String(PAGE_SIZE) })
    if (name) params.set('name', name)
    if (sort) params.set('sort', sort)
    if (direction) params.set('direction', direction)
    return request(`/stocks?${params}`, stockPageSchema)
}
