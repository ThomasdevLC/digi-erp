import { Icon } from './Icon'
import styles from './RowActions.module.css'

interface RowActionsProps {
    // Says what the icons act on: "Modifier Tasse"
    name: string
    isDeleting: boolean
    onEdit: () => void
    onDelete: () => void
}

export const RowActions = ({ name, isDeleting, onEdit, onDelete }: RowActionsProps) => (
    <span className={styles.actions}>
        <button type="button" title="Modifier" aria-label={`Modifier ${name}`} onClick={onEdit}>
            <Icon name="edit" size={18} />
        </button>
        <button
            type="button"
            title="Supprimer"
            aria-label={`Supprimer ${name}`}
            className={styles.delete}
            disabled={isDeleting}
            onClick={onDelete}
        >
            <Icon name="close" size={22} />
        </button>
    </span>
)
