import type { ReactNode } from 'react'
import type { UseQueryResult } from '@tanstack/react-query'
import type { PageOf } from '@/schemas/reference.schema'
import { Pagination } from './Pagination'
import { QueryStatus } from './QueryStatus'

interface PagedListProps<T> {
    query: UseQueryResult<PageOf<T>>
    page: number
    empty: string
    onPageChange: (page: number) => void
    // The table, once there is something to show
    children: (data: PageOf<T>) => ReactNode
}

export const PagedList = <T,>({
    query,
    page,
    empty,
    onPageChange,
    children,
}: PagedListProps<T>) => (
    <>
        <QueryStatus query={query} />
        {query.data?.content.length === 0 && <p role="status">{empty}</p>}
        {query.data && query.data.content.length > 0 && children(query.data)}
        {query.data && (
            <Pagination page={page} totalPages={query.data.totalPages} onChange={onPageChange} />
        )}
    </>
)
