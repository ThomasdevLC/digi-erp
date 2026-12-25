import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { createInventory, fetchInventories, fetchInventory } from '@/api/inventories.api'
import { useInventoryDraftStore } from '@/store/inventory-draft.store'

export const useInventories = (page: number) =>
    useQuery({
        queryKey: ['inventories', page],
        queryFn: () => fetchInventories(page),
        placeholderData: keepPreviousData,
        staleTime: 0,
    })

// Never changes once saved
export const useInventory = (id: string) =>
    useQuery({ queryKey: ['inventories', 'detail', id], queryFn: () => fetchInventory(id) })

// The draft is only dropped once saved. Stocks are refreshed after a refusal too, to show what has changed.
export function useCreateInventory() {
    const queryClient = useQueryClient()
    const clearDraft = useInventoryDraftStore((state) => state.clear)
    return useMutation({
        mutationFn: createInventory,
        onSuccess: clearDraft,
        onSettled: () => queryClient.invalidateQueries({ queryKey: ['stocks'] }),
    })
}
