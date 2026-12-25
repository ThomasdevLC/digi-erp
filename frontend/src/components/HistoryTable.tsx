import { formatDate } from '@/lib/format'
import type { History } from '@/schemas/customer.schema'
import { Table } from './Table'

const ACTIONS = { CREATED: 'Création', UPDATED: 'Modification', DELETED: 'Suppression' }

export function HistoryTable({ entries }: { entries: History }) {
    if (entries.length === 0) return <p>Aucune action enregistrée.</p>

    return (
        <Table>
            <caption>Actions, de la plus récente à la plus ancienne</caption>
            <thead>
                <tr>
                    <th scope="col">Date</th>
                    <th scope="col">Action</th>
                    <th scope="col">Auteur</th>
                    <th scope="col">Détail</th>
                </tr>
            </thead>
            <tbody>
                {entries.map(({ id, createdAt, action, author, detail }) => (
                    <tr key={id}>
                        <td>{formatDate(createdAt)}</td>
                        <td>{ACTIONS[action]}</td>
                        <td>{author}</td>
                        <td>{detail}</td>
                    </tr>
                ))}
            </tbody>
        </Table>
    )
}
