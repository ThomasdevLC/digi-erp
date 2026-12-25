import { request } from '@/lib/http-client'
import { historyEntrySchema } from '@/schemas/customer.schema'
import { stockSchema } from '@/schemas/stock.schema'
import type { StockCorrection, StockSearch } from '@/schemas/stock.schema'
import { fetchAllPages, fetchPage } from './pages'

export const fetchStocks = (search: StockSearch) => fetchPage('/stocks', stockSchema, search)

// The whole list is needed to enter an inventory
export const fetchAllStocks = async () => (await fetchAllPages('/stocks', stockSchema)).content

export const fetchStock = (id: string) => request(`/stocks/${id}`, stockSchema)

export const fetchMovements = (id: string, page: number) =>
    fetchPage(`/stocks/${id}/mouvements`, historyEntrySchema, { page })

export const correctStock = (id: number, correction: StockCorrection) =>
    request(`/stocks/${id}/quantite`, stockSchema, { method: 'PUT', body: correction })
