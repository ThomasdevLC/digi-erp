import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import type { z } from 'zod'
import { useSaveReference } from '@/hooks/useReference'
import { ApiError } from '@/lib/http-client'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import { FormDialog } from './FormDialog'

export type FormValues = Record<string, string>

export interface FormField {
    name: string
    label: string
    inputMode?: 'numeric' | 'decimal'
}

interface ReferenceFormProps {
    title: string
    inputSchema: z.ZodType<Record<string, unknown>, FormValues>
    fields: FormField[]
    values: FormValues
    save: (input: unknown) => Promise<unknown>
    onClose: () => void
}

export function ReferenceForm({
    title,
    inputSchema,
    fields,
    values,
    save,
    onClose,
}: ReferenceFormProps) {
    const { mutate, error, isPending } = useSaveReference(save)
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const {
        register,
        handleSubmit,
        setFocus,
        formState: { errors, isDirty },
    } = useForm<FormValues, unknown, Record<string, unknown>>({
        resolver: zodResolver(inputSchema),
        defaultValues: values,
    })
    const firstField = fields[0].name

    useEffect(() => setFocus(firstField), [setFocus, firstField])

    return (
        <FormDialog
            title={title}
            isDirty={isDirty}
            isPending={isPending}
            submitLabel="Valider"
            onSubmit={(event, close) =>
                void handleSubmit((input) => mutate(input, { onSuccess: close }))(event)
            }
            onClose={onClose}
        >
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
        </FormDialog>
    )
}
