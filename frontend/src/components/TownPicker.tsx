import { fetchTowns } from '@/api/reference.api'
import type { Town } from '@/schemas/reference.schema'
import { SearchSelect } from './SearchSelect'

type PickedTown = Pick<Town, 'id' | 'name' | 'postalCode'>

interface TownPickerProps {
    value: PickedTown | null
    onChange: (town: PickedTown) => void
    error?: string
}

export const TownPicker = (props: TownPickerProps) => (
    <SearchSelect<PickedTown>
        name="towns"
        label="Commune"
        placeholder="Nom ou code postal"
        fetchOptions={fetchTowns}
        optionLabel={(town) => `${town.postalCode} ${town.name}`}
        {...props}
    />
)
