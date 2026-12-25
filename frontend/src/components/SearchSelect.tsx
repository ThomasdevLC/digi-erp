import { useEffect, useId, useRef, useState } from 'react'
import type { KeyboardEvent, ReactNode } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { SEARCH_DELAY_MS } from '@/lib/search'
import type { PageOf } from '@/schemas/reference.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import styles from './SearchSelect.module.css'

interface SearchSelectProps<T> {
    // Identifies the searched data in the cache
    name: string
    label: string
    placeholder: string
    fetchOptions: (search: string) => Promise<PageOf<T>>
    optionLabel: (option: T) => string
    optionDetail?: (option: T) => ReactNode
    // An option which cannot be chosen stays in the list, with its explanation as detail
    isUnavailable?: (option: T) => boolean
    value: T | null
    onChange: (option: T) => void
    error?: string
}

// Finds one element among many: a single field, whose results open below
export function SearchSelect<T extends { id: number }>({
    name,
    label,
    placeholder,
    fetchOptions,
    optionLabel,
    optionDetail,
    isUnavailable = () => false,
    value,
    onChange,
    error,
}: SearchSelectProps<T>) {
    const listId = useId()
    const popup = useRef<HTMLDivElement>(null)
    const [isOpen, setOpen] = useState(false)
    // Null shows the chosen element again
    const [typed, setTyped] = useState<string | null>(null)
    const [search, setSearch] = useState('')
    const [movedTo, setMovedTo] = useState<number | null>(null)
    const wanted = typed?.trim() ?? ''

    useEffect(() => {
        const timer = setTimeout(() => setSearch(wanted), wanted ? SEARCH_DELAY_MS : 0)
        return () => clearTimeout(timer)
    }, [wanted])

    const results = useQuery({
        queryKey: ['search-select', name, search],
        queryFn: () => fetchOptions(search),
        enabled: isOpen,
        placeholderData: keepPreviousData,
        staleTime: 0,
    })
    const options = results.data?.content ?? []
    // The options are still those of the previous text: Enter must not choose one
    const isLate = wanted !== search || results.isPlaceholderData
    const first = wanted ? options.find((option) => !isUnavailable(option)) : undefined
    const active = isLate ? undefined : (options.find(({ id }) => id === movedTo) ?? first)
    const activeId = active && `${listId}-${active.id}`

    useEffect(() => {
        if (isOpen) popup.current?.scrollIntoView({ block: 'nearest' })
    }, [isOpen, options.length])
    useEffect(() => {
        if (activeId) document.getElementById(activeId)?.scrollIntoView({ block: 'nearest' })
    }, [activeId])

    const open = () => {
        setOpen(true)
        setMovedTo(null)
    }
    const close = () => {
        setOpen(false)
        setTyped(null)
    }
    const choose = (option: T) => {
        if (isUnavailable(option)) return
        close()
        onChange(option)
    }

    const move = (step: 1 | -1) => {
        if (!isOpen) return open()
        if (isLate || options.length === 0) return
        const index = options.findIndex(({ id }) => id === active?.id)
        const next = index < 0 && step < 0 ? options.length - 1 : index + step
        setMovedTo(options[(next + options.length) % options.length].id)
    }

    const onKeyDown = (event: KeyboardEvent) => {
        if (event.key === 'ArrowDown') move(1)
        else if (event.key === 'ArrowUp') move(-1)
        // Never saves the form around the field
        else if (event.key === 'Enter') {
            if (isOpen && active) choose(active)
        } else if (event.key === 'Escape' && isOpen) {
            close()
            // The dialog around the field stays open
            event.stopPropagation()
        } else return
        event.preventDefault()
    }

    const status = () => {
        if (!isOpen || results.isError) return ''
        if (!results.data || isLate) return 'Recherche…'
        if (options.length === 0) return 'Aucun résultat.'
        const more =
            results.data.totalPages > 1 ? ', précisez la recherche pour voir les autres' : ''
        return `${results.data.totalElements} résultat(s)${more}`
    }

    return (
        <div
            className={styles.container}
            onBlur={({ currentTarget, relatedTarget }) => {
                if (!currentTarget.contains(relatedTarget)) close()
            }}
        >
            <Field
                label={label}
                placeholder={placeholder}
                error={error}
                role="combobox"
                autoComplete="off"
                aria-autocomplete="list"
                aria-expanded={isOpen && options.length > 0}
                aria-controls={listId}
                aria-activedescendant={isOpen ? activeId : undefined}
                value={typed ?? (value ? optionLabel(value) : '')}
                onClick={() => !isOpen && open()}
                onChange={(event) => {
                    setTyped(event.target.value)
                    open()
                }}
                onKeyDown={onKeyDown}
            />
            <div
                ref={popup}
                className={isOpen ? styles.popup : undefined}
                // The field keeps the focus
                onMouseDown={(event) => event.preventDefault()}
            >
                {isOpen && results.isError && (
                    <ErrorAlert error={results.error} onRetry={() => void results.refetch()} />
                )}
                {isOpen && options.length > 0 && (
                    <ul id={listId} role="listbox" aria-label={label}>
                        {options.map((option) => (
                            <li
                                key={option.id}
                                id={`${listId}-${option.id}`}
                                role="option"
                                aria-selected={option === active}
                                aria-disabled={isUnavailable(option)}
                                onClick={() => choose(option)}
                            >
                                <span>{optionLabel(option)}</span>{' '}
                                {optionDetail && (
                                    <span className={styles.detail}>{optionDetail(option)}</span>
                                )}
                            </li>
                        ))}
                    </ul>
                )}
                <p role="status" className={styles.empty}>
                    {status()}
                </p>
            </div>
        </div>
    )
}
