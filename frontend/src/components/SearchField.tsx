import { useEffect, useEffectEvent, useState } from 'react'
import { SEARCH_DELAY_MS } from '@/lib/search'
import { Field } from './Field'

interface SearchFieldProps {
    label: string
    value: string
    onSearch: (text: string) => void
}

// Waits for the end of the typing before searching
export function SearchField({ label, value, onSearch }: SearchFieldProps) {
    const [typed, setTyped] = useState(value)
    const search = useEffectEvent((text: string) => {
        if (text !== value) onSearch(text)
    })

    useEffect(() => {
        const timer = setTimeout(() => search(typed.trim()), SEARCH_DELAY_MS)
        return () => clearTimeout(timer)
    }, [typed])

    return (
        <Field
            label={label}
            type="search"
            placeholder={label}
            value={typed}
            onChange={(event) => setTyped(event.target.value)}
        />
    )
}
