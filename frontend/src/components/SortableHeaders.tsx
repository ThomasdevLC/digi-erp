import { Icon } from './Icon'

export type Direction = 'ASC' | 'DESC'

interface SortableHeadersProps<S extends string> {
    columns: { label: string; sort?: S }[]
    sort: S
    direction: Direction
    onSort: (sort: S, direction: Direction) => void
}

export function SortableHeaders<S extends string>({
    columns,
    sort,
    direction,
    onSort,
}: SortableHeadersProps<S>) {
    const sortBy = (newSort: S) =>
        onSort(newSort, newSort === sort && direction === 'ASC' ? 'DESC' : 'ASC')

    return (
        <tr>
            {columns.map((column) => {
                const order =
                    column.sort !== sort
                        ? undefined
                        : direction === 'ASC'
                          ? 'ascending'
                          : 'descending'
                return (
                    <th key={column.label} scope="col" aria-sort={order}>
                        {column.sort ? (
                            <button type="button" onClick={() => sortBy(column.sort!)}>
                                {column.label}
                                <Icon name={order ?? 'sortable'} size={16} />
                            </button>
                        ) : (
                            column.label
                        )}
                    </th>
                )
            })}
        </tr>
    )
}
