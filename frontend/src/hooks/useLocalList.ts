import { useState } from 'react'

const PAGE_SIZE = 10

// Search and pages of a list which the API gives whole
export function useLocalList<T>(all: T[], textOf: (row: T) => string) {
    const [{ text, page: asked }, setSearch] = useState({ text: '', page: 1 })
    const found = all.filter((row) => textOf(row).toLowerCase().includes(text.toLowerCase()))
    const totalPages = Math.ceil(found.length / PAGE_SIZE)
    // The list may have become shorter
    const page = Math.min(asked, Math.max(totalPages, 1))

    return {
        rows: found.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE),
        total: found.length,
        search: {
            value: text,
            onSearch: (newText: string) => setSearch({ text: newText, page: 1 }),
        },
        pagination: {
            page,
            totalPages,
            onChange: (newPage: number) => setSearch({ text, page: newPage }),
        },
    }
}
