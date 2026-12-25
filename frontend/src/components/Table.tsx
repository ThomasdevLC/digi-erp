import type { ComponentProps } from 'react'

// A wide table scrolls alone on a small screen, not the whole page
export const Table = (props: ComponentProps<'table'>) => (
    <div className="panel table-wrapper">
        <table {...props} />
    </div>
)
