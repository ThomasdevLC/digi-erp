import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import type { z } from 'zod'
import { useSaveReference } from '@/hooks/useReference'
import { ApiError } from '@/lib/http-client'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'

export type FormValues = Record<string, string>

export interface FormField {
    name: string
    label: string
    inputMode?: 'numeric' | 'decimal'
}

interface ReferenceFormProps<T> {
    title: string
    path: string
    schema: z.ZodType<T>
    inputSchema: z.ZodType<Record<string, unknown>, FormValues>
    fields: FormField[]
    values: FormValues
    // Data to update, new ones are created without it
    id?: number
    onClose: () => void
}

export function ReferenceForm<T>({
    title,
    path,
    schema,
    inputSchema,
    fields,
    values,
    id,
    onClose,
}: ReferenceFormProps<T>) {
    const { mutate, error, isPending } = useSaveReference(path, schema, id)
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const {
        register,
        handleSubmit,
        setFocus,
        formState: { errors },
    } = useForm<FormValues, unknown, Record<string, unknown>>({
        resolver: zodResolver(inputSchema),
        defaultValues: values,
    })
    const firstField = fields[0].name

    useEffect(() => setFocus(firstField), [setFocus, firstField])

    return (
        <form
            onSubmit={handleSubmit((input) => mutate(input, { onSuccess: onClose }))}
            aria-labelledby="reference-form-title"
            noValidate
        >
            <h3 id="reference-form-title">{title}</h3>
            {fields.map(({ name, label, inputMode }) => (
                <Field
                    key={name}
                    label={label}
                    inputMode={inputMode}
                    error={errors[name]?.message ?? fieldErrors[name]}
                    {...register(name)}
                />
            ))}
            {error && <ErrorAlert error={error} />}
            <button type="submit" disabled={isPending}>
                {isPending ? 'Enregistrement…' : 'Enregistrer'}
            </button>
            <button type="button" onClick={onClose}>
                Annuler
            </button>
        </form>
    )
}
