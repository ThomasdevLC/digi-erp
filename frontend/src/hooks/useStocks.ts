import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
    correctStock,
    fetchAllStocks,
    fetchMovements,
    fetchStock,
    fetchStocks,
} from '@/api/stocks.api'
import type { StockCorrection, StockSearch } from '@/schemas/stock.schema'

export const useStocks = (search: StockSearch) =>
    useQuery({
        queryKey: ['stocks', search],
        queryFn: () => fetchStocks(search),
        placeholderData: keepPreviousData,
        // Quantities have to be up to date each time the page is opened
        staleTime: 0,
    })

export const useAllStocks = () =>
    useQuery({ queryKey: ['stocks', 'all'], queryFn: fetchAllStocks, staleTime: 0 })

export const useStock = (id: string) =>
    useQuery({ queryKey: ['stocks', 'detail', id], queryFn: () => fetchStock(id), staleTime: 0 })

export const useMovements = (id: string, page: number) =>
    useQuery({
        queryKey: ['stocks', 'detail', id, 'movements', page],
        queryFn: () => fetchMovements(id, page),
        placeholderData: keepPreviousData,
        staleTime: 0,
    })

// Refreshed after a refusal too: somebody else may have changed the quantity
export function useCorrectStock(id: number) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (correction: StockCorrection) => correctStock(id, correction),
        onSettled: () => queryClient.invalidateQueries({ queryKey: ['stocks'] }),
    })
}
