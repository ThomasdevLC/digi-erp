import { useState } from 'react'
import type { ReactNode } from 'react'
import type { z } from 'zod'
import { saveReference } from '@/api/reference.api'
import { useDeleteReference, useReferences } from '@/hooks/useReference'
import { useConfirm } from '@/hooks/useConfirm'
import { formatNumber } from '@/lib/format'
import { ErrorAlert } from './ErrorAlert'
import { Icon } from './Icon'
import { Pagination } from './Pagination'
import { ReferenceForm } from './ReferenceForm'
import type { FormField, FormValues } from './ReferenceForm'
import { RowActions } from './RowActions'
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
    columns: { label: string; value: (row: T) => ReactNode }[]
    nameOf: (row: T) => string
    // Without a row, the form is empty
    toForm: (row?: T) => FormValues
    note?: ReactNode
}

// List, creation, update and deletion, shared by all the reference data
export function ReferenceSection<T extends { id: number }>(reference: Reference<T>) {
    const { path, title, createLabel, searchLabel, schema, nameOf, toForm } = reference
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
        if (confirmed) deletion.mutate(deleted.id)
    }

    const actions = (current: T) => (
        <RowActions
            name={nameOf(current)}
            isDeleting={deletion.isPending}
            onEdit={() => setEdited(current)}
            onDelete={() => void remove(current)}
        />
    )

    return (
        <section className="panel" aria-label={title}>
            {dialog}
            {edited && (
                <ReferenceForm
                    title={row ? `Modifier ${nameOf(row)}` : createLabel}
                    inputSchema={reference.inputSchema}
                    fields={reference.fields}
                    values={toForm(row)}
                    save={(input) => saveReference(path, schema, row?.id, input)}
                    onClose={() => setEdited(null)}
                />
            )}
            <div className="toolbar">
                <SearchField
                    label={searchLabel}
                    placeholder={searchLabel}
                    value={search.search}
                    onSearch={(text) => setSearch({ search: text, page: 1 })}
                />
                <button
                    type="button"
                    className="button-accent button-small"
                    onClick={() => setEdited('new')}
                >
                    <Icon name="plus" size={16} />
                    {createLabel}
                </button>
            </div>
            {reference.note && <p className="note">{reference.note}</p>}
            {deletion.error && <ErrorAlert error={deletion.error} />}
            {references.isPending && <p role="status">Chargement…</p>}
            {references.isError && (
                <ErrorAlert error={references.error} onRetry={() => void references.refetch()} />
            )}
            {references.data?.content.length === 0 && <p role="status">Aucun résultat.</p>}
            {references.data && references.data.content.length > 0 && (
                <Results
                    columns={reference.columns}
                    rows={references.data.content}
                    total={`${formatNumber(references.data.totalElements)} résultat(s)`}
                    isBusy={references.isFetching}
                    actions={actions}
                />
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

interface ResultsProps<T> extends Pick<Reference<T>, 'columns'> {
    rows: T[]
    total: string
    isBusy: boolean
    actions: (row: T) => ReactNode
}

function Results<T extends { id: number }>({
    columns,
    rows,
    total,
    isBusy,
    actions,
}: ResultsProps<T>) {
    return (
        <Table aria-busy={isBusy}>
            <caption>{total}</caption>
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
                {rows.map((row) => (
                    <tr key={row.id}>
                        {columns.map(({ label, value }) => (
                            <td key={label}>{value(row)}</td>
                        ))}
                        <td>{actions(row)}</td>
                    </tr>
                ))}
            </tbody>
        </Table>
    )
}
