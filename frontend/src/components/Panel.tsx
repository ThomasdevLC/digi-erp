import { useId } from 'react'
import type { ReactNode } from 'react'
import styles from './Dashboard.module.css'

interface PanelProps {
    title: string
    // A table touches the edges, other contents need a space around them
    isFlush?: boolean
    children: ReactNode
}

export function Panel({ title, isFlush = false, children }: PanelProps) {
    const id = useId()

    return (
        <section className="panel" aria-labelledby={id}>
            <header className={styles.header}>
                <h2 id={id}>{title}</h2>
            </header>
            {isFlush ? children : <div className={styles.body}>{children}</div>}
        </section>
    )
}
