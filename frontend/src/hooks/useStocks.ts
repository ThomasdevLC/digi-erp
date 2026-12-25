import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { fetchStocks } from '@/api/stocks.api'
import type { StockSearch } from '@/schemas/stock.schema'

export const useStocks = (search: StockSearch) =>
    useQuery({
        queryKey: ['stocks', search],
        queryFn: () => fetchStocks(search),
        placeholderData: keepPreviousData,
        // Quantities have to be up to date each time the page is opened
        staleTime: 0,
    })
