import { fetchTowns } from '@/api/reference.api'
import type { Town } from '@/schemas/reference.schema'
import { SearchSelect } from './SearchSelect'

type PickedTown = Pick<Town, 'id' | 'name' | 'postalCode'>

interface TownPickerProps {
    value: PickedTown | null
    onChange: (town: PickedTown | null) => void
    error?: string
}

export const TownPicker = (props: TownPickerProps) => (
    <SearchSelect<PickedTown>
        name="towns"
        searchLabel="Rechercher une commune (début du nom ou du code postal)"
        label="Commune"
        placeholder="Choisissez une commune"
        fetchOptions={fetchTowns}
        optionLabel={(town) => `${town.postalCode} ${town.name}`}
        {...props}
    />
)
