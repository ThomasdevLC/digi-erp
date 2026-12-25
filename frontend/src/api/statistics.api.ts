import { request } from '@/lib/http-client'
import {
    activitySchema,
    currentStateSchema,
    parcelStatisticsSchema,
} from '@/schemas/statistics.schema'
import type { Period } from '@/schemas/statistics.schema'

export const fetchActivity = ({ start, end }: Period) =>
    request(`/indicateurs/activite?${new URLSearchParams({ start, end })}`, activitySchema)

export const fetchParcelStatistics = ({ start, end }: Period) =>
    request(`/statistiques/colis?${new URLSearchParams({ start, end })}`, parcelStatisticsSchema)

export const fetchCurrentState = () => request('/indicateurs/etat-actuel', currentStateSchema)
