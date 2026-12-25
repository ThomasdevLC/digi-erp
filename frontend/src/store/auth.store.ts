import { create } from 'zustand'
import { createJSONStorage, persist } from 'zustand/middleware'

interface AuthState {
    token: string | null
    sessionExpired: boolean
    openSession: (token: string) => void
    closeSession: () => void
    expireSession: () => void
}

export const useAuthStore = create<AuthState>()(
    persist(
        (set) => ({
            token: null,
            sessionExpired: false,
            openSession: (token) => set({ token, sessionExpired: false }),
            closeSession: () => set({ token: null, sessionExpired: false }),
            expireSession: () => set({ token: null, sessionExpired: true }),
        }),
        {
            name: 'digicheese-session',
            storage: createJSONStorage(() => sessionStorage),
            partialize: ({ token }) => ({ token }),
        },
    ),
)
