import { useId, useState } from 'react'
import { useTowns } from '@/hooks/useReference'
import type { Town } from '@/schemas/reference.schema'
import { ErrorAlert } from './ErrorAlert'
import { SearchField } from './SearchField'

type PickedTown = Pick<Town, 'id' | 'name' | 'postalCode'>

interface TownPickerProps {
    value: PickedTown | null
    onChange: (town: PickedTown | null) => void
    error?: string
}

export function TownPicker({ value, onChange, error }: TownPickerProps) {
    const id = useId()
    const [search, setSearch] = useState('')
    const towns = useTowns(search)
    const found = search ? (towns.data?.content ?? []) : []
    const options = value && !found.some((town) => town.id === value.id) ? [value, ...found] : found

    return (
        <>
            <SearchField
                label="Rechercher une commune (début du nom ou du code postal)"
                value={search}
                onSearch={setSearch}
            />
            {towns.isError && (
                <ErrorAlert error={towns.error} onRetry={() => void towns.refetch()} />
            )}
            {search && towns.isSuccess && (
                <p role="status">{towns.data.totalElements} commune(s) trouvée(s)</p>
            )}
            <div className="field">
                <label htmlFor={id}>Commune</label>
                <select
                    id={id}
                    value={value?.id ?? ''}
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? `${id}-error` : undefined}
                    onChange={(event) =>
                        onChange(
                            options.find((town) => String(town.id) === event.target.value) ?? null,
                        )
                    }
                >
                    <option value="">Choisissez une commune</option>
                    {options.map((town) => (
                        <option key={town.id} value={town.id}>
                            {town.postalCode} {town.name}
                        </option>
                    ))}
                </select>
                {error && (
                    <span id={`${id}-error`} className="error">
                        {error}
                    </span>
                )}
            </div>
        </>
    )
}
