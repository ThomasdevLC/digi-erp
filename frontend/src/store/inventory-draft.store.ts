import { create } from 'zustand'
import { createJSONStorage, persist } from 'zustand/middleware'

export interface Count {
    // Stock displayed when the count was typed
    expected: number
    counted: string
}

interface InventoryDraft {
    ownerId: number | null
    comment: string
    counts: Record<number, Count>
}

interface InventoryDraftState extends InventoryDraft {
    setComment: (ownerId: number, comment: string) => void
    setCount: (ownerId: number, itemId: number, count: Count) => void
    clear: () => void
}

const EMPTY: InventoryDraft = { ownerId: null, comment: '', counts: {} }

// Another user of the same browser starts from an empty draft
const ownedBy = (draft: InventoryDraft, ownerId: number): InventoryDraft =>
    draft.ownerId === ownerId ? draft : { ...EMPTY, ownerId }

// Survives an error, a change of page, a reload and the end of the session
export const useInventoryDraftStore = create<InventoryDraftState>()(
    persist(
        (set) => ({
            ...EMPTY,
            setComment: (ownerId, comment) =>
                set((draft) => ({ ...ownedBy(draft, ownerId), comment })),
            setCount: (ownerId, itemId, count) =>
                set((draft) => {
                    const owned = ownedBy(draft, ownerId)
                    const counts = { ...owned.counts, [itemId]: count }
                    // An item without any count is left out of the inventory
                    if (count.counted.trim() === '') delete counts[itemId]
                    return { ...owned, counts }
                }),
            clear: () => set(EMPTY),
        }),
        {
            name: 'digicheese-inventory-draft',
            storage: createJSONStorage(() => sessionStorage),
        },
    ),
)

export function useInventoryDraft(ownerId: number): InventoryDraft {
    const state = useInventoryDraftStore()
    return state.ownerId === ownerId ? state : EMPTY
}
