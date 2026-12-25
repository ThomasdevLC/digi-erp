interface PaginationProps {
    page: number
    totalPages: number
    onChange: (page: number) => void
}

// Pages start at 1 on screen, a single page needs no pagination
export function Pagination({ page, totalPages, onChange }: PaginationProps) {
    if (totalPages <= 1 && page <= 1) return null

    return (
        <nav aria-label="Pagination" className="pagination">
            <button type="button" disabled={page <= 1} onClick={() => onChange(page - 1)}>
                Page précédente
            </button>
            <span>
                Page {page} sur {Math.max(totalPages, 1)}
            </span>
            <button type="button" disabled={page >= totalPages} onClick={() => onChange(page + 1)}>
                Page suivante
            </button>
        </nav>
    )
}
