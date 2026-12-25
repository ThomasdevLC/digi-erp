import { roleName } from '@/schemas/user.schema'
import styles from './RoleBadges.module.css'

export const RoleBadges = ({ roles }: { roles: string[] }) => (
    <span className={styles.badges}>
        {roles.map((role) => (
            <span key={role} className={styles.badge} data-role={role}>
                {roleName(role)}
            </span>
        ))}
    </span>
)
