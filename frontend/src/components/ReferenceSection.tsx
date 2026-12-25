import { useState } from 'react'
import type { z } from 'zod'
import { useDeleteReference, useReferences } from '@/hooks/useReference'
import { formatNumber } from '@/lib/format'
import { ErrorAlert } from './ErrorAlert'
import { Pagination } from './Pagination'
import { ReferenceForm } from './ReferenceForm'
import type { FormField, FormValues } from './ReferenceForm'
import { SearchField } from './SearchField'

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
    const row = edited === 'new' || edited === null ? undefined : edited

    const remove = (deleted: T) => {
        if (!window.confirm(`Supprimer définitivement « ${nameOf(deleted)} » ?`)) return
        deletion.mutate(deleted.id, {
            onSuccess: () => setEdited((current) => (current === deleted ? null : current)),
        })
    }

    return (
        <section aria-labelledby="reference-title">
            <h2 id="reference-title">{title}</h2>
            <button type="button" onClick={() => setEdited('new')}>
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
                <table aria-busy={references.isFetching}>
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
                                        aria-label={`Supprimer ${nameOf(current)}`}
                                        disabled={deletion.isPending}
                                        onClick={() => remove(current)}
                                    >
                                        Supprimer
                                    </button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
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
