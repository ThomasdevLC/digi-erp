import type { ComponentProps, ReactNode } from 'react'

interface TableProps extends ComponentProps<'table'> {
    caption?: ReactNode
    // Without it, the table brings its own headers
    columns?: string[]
}

// A wide table scrolls alone on a small screen, not the whole page
export const Table = ({ caption, columns, children, ...table }: TableProps) => (
    <div className="panel table-wrapper">
        <table {...table}>
            {caption && <caption>{caption}</caption>}
            {columns && (
                <thead>
                    <tr>
                        {columns.map((column) => (
                            <th key={column} scope="col">
                                {column}
                            </th>
                        ))}
                    </tr>
                </thead>
            )}
            {children}
        </table>
    </div>
)
