import { ORDER_STATUSES } from '@/schemas/order.schema'
import type { OrderStatus } from '@/schemas/order.schema'
import styles from './StatusBadge.module.css'

export const StatusBadge = ({ status }: { status: OrderStatus }) => (
    <span className={`${styles.badge} ${styles[status]}`}>{ORDER_STATUSES[status]}</span>
)
