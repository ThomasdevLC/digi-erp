import { useState } from 'react'
import type { z } from 'zod'
import { useDeleteReference, useReferences } from '@/hooks/useReference'
import { useConfirm } from '@/hooks/useConfirm'
import { formatNumber } from '@/lib/format'
import { ErrorAlert } from './ErrorAlert'
import { Pagination } from './Pagination'
import { ReferenceForm } from './ReferenceForm'
import type { FormField, FormValues } from './ReferenceForm'
import { SearchField } from './SearchField'
import { Table } from './Table'

export interface Reference<T> {
    path: string
    title: string
    createLabel: string
    searchLabel: string
    schema: z.ZodType<T>
    inputSchema: z.ZodType<Record<string, unknown>, FormValues>
    fields: FormField[]
    columns: { label: string; value: (row: T) => string }[]
    nameOf: (row: T) => string
    // Without a row, the form is empty
    toForm: (row?: T) => FormValues
}

// List, creation, update and deletion, shared by all the reference data
export function ReferenceSection<T extends { id: number }>(reference: Reference<T>) {
    const { path, title, createLabel, searchLabel, schema, columns, nameOf, toForm } = reference
    const [search, setSearch] = useState({ search: '', page: 1 })
    const [edited, setEdited] = useState<T | 'new' | null>(null)
    const references = useReferences(path, schema, search)
    const deletion = useDeleteReference(path)
    const { confirm, dialog } = useConfirm()
    const row = edited === 'new' || edited === null ? undefined : edited

    const remove = async (deleted: T) => {
        const confirmed = await confirm({
            title: 'Êtes-vous sûr de vouloir supprimer cet élément ?',
            message: `« ${nameOf(deleted)} » sera supprimé définitivement.`,
            danger: true,
        })
        if (!confirmed) return
        deletion.mutate(deleted.id, {
            onSuccess: () => setEdited((current) => (current === deleted ? null : current)),
        })
    }

    return (
        <section aria-labelledby="reference-title">
            {dialog}
            <h2 id="reference-title">{title}</h2>
            <button type="button" className="button-accent" onClick={() => setEdited('new')}>
                {createLabel}
            </button>
            {edited && (
                <ReferenceForm
                    key={row?.id ?? 'new'}
                    title={row ? `Modifier ${nameOf(row)}` : createLabel}
                    path={path}
                    schema={schema}
                    inputSchema={reference.inputSchema}
                    fields={reference.fields}
                    values={toForm(row)}
                    id={row?.id}
                    onClose={() => setEdited(null)}
                />
            )}
            <SearchField
                label={searchLabel}
                value={search.search}
                onSearch={(text) => setSearch({ search: text, page: 1 })}
            />
            {deletion.error && <ErrorAlert error={deletion.error} />}
            {references.isPending && <p role="status">Chargement…</p>}
            {references.isError && (
                <ErrorAlert error={references.error} onRetry={() => void references.refetch()} />
            )}
            {references.data?.content.length === 0 && <p role="status">Aucun résultat.</p>}
            {references.data && references.data.content.length > 0 && (
                <Table aria-busy={references.isFetching}>
                    <caption>{formatNumber(references.data.totalElements)} résultat(s)</caption>
                    <thead>
                        <tr>
                            {columns.map(({ label }) => (
                                <th key={label} scope="col">
                                    {label}
                                </th>
                            ))}
                            <th scope="col">Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {references.data.content.map((current) => (
                            <tr key={current.id}>
                                {columns.map(({ label, value }) => (
                                    <td key={label}>{value(current)}</td>
                                ))}
                                <td>
                                    <button
                                        type="button"
                                        aria-label={`Modifier ${nameOf(current)}`}
                                        onClick={() => setEdited(current)}
                                    >
                                        Modifier
                                    </button>
                                    <button
                                        type="button"
                                        className="button-danger"
                                        aria-label={`Supprimer ${nameOf(current)}`}
                                        disabled={deletion.isPending}
                                        onClick={() => void remove(current)}
                                    >
                                        Supprimer
                                    </button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </Table>
            )}
            {references.data && (
                <Pagination
                    page={search.page}
                    totalPages={references.data.totalPages}
                    onChange={(page) => setSearch({ ...search, page })}
                />
            )}
        </section>
    )
}
