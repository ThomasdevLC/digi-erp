import { useQuery } from '@tanstack/react-query'
import { fetchActivity, fetchCurrentState, fetchParcelStatistics } from '@/api/statistics.api'
import type { Period } from '@/schemas/statistics.schema'

export const useActivity = (period: Period) =>
    useQuery({
        queryKey: ['statistics', 'activity', period],
        queryFn: () => fetchActivity(period),
        staleTime: 0,
    })

export const useParcelStatistics = (period: Period) =>
    useQuery({
        queryKey: ['statistics', 'parcels', period],
        queryFn: () => fetchParcelStatistics(period),
        staleTime: 0,
    })

export const useCurrentState = () =>
    useQuery({ queryKey: ['statistics', 'state'], queryFn: fetchCurrentState, staleTime: 0 })
