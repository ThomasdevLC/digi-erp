import styles from './Avatar.module.css'

export const Avatar = ({ name, isLarge = false }: { name: string; isLarge?: boolean }) => (
    <span className={styles.avatar} data-large={isLarge} aria-hidden="true">
        {name
            .split(' ')
            .slice(0, 2)
            .map((word) => word[0])
            .join('')
            .toUpperCase()}
    </span>
)
