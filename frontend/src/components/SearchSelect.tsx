import { useId, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import type { PageOf } from '@/schemas/reference.schema'
import { ErrorAlert } from './ErrorAlert'
import { SearchField } from './SearchField'

interface SearchSelectProps<T> {
    // Identifies the searched data in the cache
    name: string
    searchLabel: string
    label: string
    placeholder: string
    fetchOptions: (search: string) => Promise<PageOf<T>>
    optionLabel: (option: T) => string
    value: T | null
    onChange: (option: T | null) => void
    error?: string
}

// Finds one element among many: the search fills the list
export function SearchSelect<T extends { id: number }>({
    name,
    searchLabel,
    label,
    placeholder,
    fetchOptions,
    optionLabel,
    value,
    onChange,
    error,
}: SearchSelectProps<T>) {
    const id = useId()
    const [search, setSearch] = useState('')
    const results = useQuery({
        queryKey: ['search-select', name, search],
        queryFn: () => fetchOptions(search),
        enabled: search !== '',
        staleTime: 0,
    })
    const found = search ? (results.data?.content ?? []) : []
    const options =
        value && !found.some((option) => option.id === value.id) ? [value, ...found] : found

    return (
        <>
            <SearchField label={searchLabel} value={search} onSearch={setSearch} />
            {results.isError && (
                <ErrorAlert error={results.error} onRetry={() => void results.refetch()} />
            )}
            {search && results.isSuccess && (
                <p role="status">
                    {results.data.totalElements} résultat(s)
                    {results.data.totalPages > 1 && ', précisez la recherche pour tous les voir'}
                </p>
            )}
            <div className="field">
                <label htmlFor={id}>{label}</label>
                <select
                    id={id}
                    value={value?.id ?? ''}
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? `${id}-error` : undefined}
                    onChange={(event) =>
                        onChange(
                            options.find((option) => String(option.id) === event.target.value) ??
                                null,
                        )
                    }
                >
                    <option value="">{placeholder}</option>
                    {options.map((option) => (
                        <option key={option.id} value={option.id}>
                            {optionLabel(option)}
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
