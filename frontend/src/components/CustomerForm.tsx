import { useEffect, useId } from 'react'
import { Controller, useFieldArray, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useSaveCustomer } from '@/hooks/useCustomers'
import { ApiError } from '@/lib/http-client'
import { CIVILITIES, customerFormSchema } from '@/schemas/customer.schema'
import type {
    Customer,
    CustomerForm as FormOutput,
    CustomerFormInput,
} from '@/schemas/customer.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import { FormDialog } from './FormDialog'
import { Icon } from './Icon'
import { TownPicker } from './TownPicker'
import styles from './CustomerForm.module.css'

const EMPTY_ADDRESS: CustomerFormInput['addresses'][number] = {
    streetNumber: '',
    streetName: '',
    addition1: '',
    addition2: '',
    addition3: '',
    town: null,
}

const toForm = (customer?: Customer): CustomerFormInput => ({
    civility: customer?.civility ?? '',
    lastname: customer?.lastname ?? '',
    firstname: customer?.firstname ?? '',
    email: customer?.email ?? '',
    phone: customer?.phone ?? '',
    addresses: customer?.addresses.map((address) => ({
        id: address.id,
        streetNumber: address.streetNumber,
        streetName: address.streetName,
        addition1: address.addition1 ?? '',
        addition2: address.addition2 ?? '',
        addition3: address.addition3 ?? '',
        town: { id: address.townId, name: address.townName, postalCode: address.postalCode },
    })) ?? [EMPTY_ADDRESS],
})

interface CustomerFormProps {
    // Customer to update, a new one is created without it
    customer?: Customer
    onSaved?: (customer: Customer) => void
    onClose: () => void
}

export function CustomerForm({ customer, onSaved, onClose }: CustomerFormProps) {
    const civilityId = useId()
    const { mutate, error, isPending } = useSaveCustomer(customer?.id)
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const {
        control,
        register,
        handleSubmit,
        setFocus,
        formState: { errors, isDirty },
    } = useForm<CustomerFormInput, unknown, FormOutput>({
        resolver: zodResolver(customerFormSchema),
        defaultValues: toForm(customer),
    })
    // "id" is the identifier of a saved address, the list needs its own key
    const addresses = useFieldArray({ control, name: 'addresses', keyName: 'key' })

    useEffect(() => setFocus('lastname'), [setFocus])

    const messageOf = (field: 'lastname' | 'firstname' | 'email' | 'phone') =>
        errors[field]?.message ?? fieldErrors[field]

    return (
        <FormDialog
            title={customer ? 'Modifier le client' : 'Créer un client'}
            size="large"
            isDirty={isDirty}
            isPending={isPending}
            submitLabel="Valider"
            onSubmit={(event, close) =>
                void handleSubmit((form) =>
                    mutate(form, {
                        onSuccess: (saved) => {
                            close()
                            onSaved?.(saved)
                        },
                    }),
                )(event)
            }
            onClose={onClose}
        >
            <div className={styles.identity}>
                <div className="field">
                    <label htmlFor={civilityId}>Civilité (facultatif)</label>
                    <select id={civilityId} {...register('civility')}>
                        <option value="">Non précisée</option>
                        {Object.entries(CIVILITIES).map(([value, label]) => (
                            <option key={value} value={value}>
                                {label}
                            </option>
                        ))}
                    </select>
                </div>
                <Field label="Nom" error={messageOf('lastname')} {...register('lastname')} />
                <Field label="Prénom" error={messageOf('firstname')} {...register('firstname')} />
            </div>
            <div className="form-row">
                <Field
                    label="Email (facultatif)"
                    type="email"
                    error={messageOf('email')}
                    {...register('email')}
                />
                <Field
                    label="Téléphone (facultatif)"
                    type="tel"
                    error={messageOf('phone')}
                    {...register('phone')}
                />
            </div>
            {addresses.fields.map((address, index) => {
                const addressErrors = errors.addresses?.[index]
                const input = (
                    field: Exclude<keyof typeof EMPTY_ADDRESS, 'id' | 'town'>,
                    label: string,
                ) => (
                    <Field
                        label={label}
                        error={
                            addressErrors?.[field]?.message ??
                            fieldErrors[`addresses[${index}].${field}`]
                        }
                        {...register(`addresses.${index}.${field}`)}
                    />
                )
                return (
                    <fieldset key={address.key} className={styles.address}>
                        <legend>Adresse {index + 1}</legend>
                        {addresses.fields.length > 1 && (
                            <button
                                type="button"
                                className={`button-quiet button-danger ${styles.remove}`}
                                aria-label={`Retirer l’adresse ${index + 1}`}
                                onClick={() => addresses.remove(index)}
                            >
                                Retirer
                            </button>
                        )}
                        <div className={styles.street}>
                            {input('streetNumber', 'Numéro')}
                            {input('streetName', 'Voie')}
                            <Controller
                                control={control}
                                name={`addresses.${index}.town`}
                                render={({ field }) => (
                                    <TownPicker
                                        value={field.value}
                                        onChange={field.onChange}
                                        error={addressErrors?.town?.message}
                                    />
                                )}
                            />
                        </div>
                        <div className={styles.additions}>
                            {input('addition1', 'Complément 1 (facultatif)')}
                            {input('addition2', 'Complément 2 (facultatif)')}
                            {input('addition3', 'Complément 3 (facultatif)')}
                        </div>
                    </fieldset>
                )
            })}
            <button
                type="button"
                className={`button-quiet ${styles.add}`}
                onClick={() => addresses.append(EMPTY_ADDRESS)}
            >
                <Icon name="plus" size={16} />
                Ajouter une adresse
            </button>
            {error && <ErrorAlert error={error} />}
        </FormDialog>
    )
}
