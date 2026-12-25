import styles from './Avatar.module.css'

export const Avatar = ({ name }: { name: string }) => (
    <span className={styles.avatar} aria-hidden="true">
        {name
            .split(' ')
            .slice(0, 2)
            .map((word) => word[0])
            .join('')
            .toUpperCase()}
    </span>
)
