import { useId } from 'react'
import { useFieldArray, useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { fetchStocks } from '@/api/stocks.api'
import { useSaveOrder } from '@/hooks/useOrders'
import { formatAddress, formatEuros, formatNumber } from '@/lib/format'
import { ApiError } from '@/lib/http-client'
import type { Customer } from '@/schemas/customer.schema'
import { newOrderFormSchema, orderFormSchema } from '@/schemas/order.schema'
import type { Order, OrderFormInput, OrderFormOutput } from '@/schemas/order.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import { SearchSelect } from './SearchSelect'

interface OrderFormProps {
    customer: Customer
    // Order to update, a new one is created without it
    order?: Order
    onSaved: (order: Order) => void
    onCancel: () => void
}

const toForm = (customer: Customer, order?: Order): OrderFormInput => ({
    addressId: !order && customer.addresses.length === 1 ? String(customer.addresses[0].id) : '',
    comment: order?.comment ?? '',
    lines: order?.lines.map((line) => ({ ...line, quantity: String(line.quantity) })) ?? [],
})

export function OrderForm({ customer, order, onSaved, onCancel }: OrderFormProps) {
    const id = useId()
    const { mutate, reset, error, isPending } = useSaveOrder(
        order ? { orderId: order.id } : { customerId: customer.id },
    )
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const {
        control,
        register,
        handleSubmit,
        formState: { errors },
    } = useForm<OrderFormInput, unknown, OrderFormOutput>({
        resolver: zodResolver(order ? orderFormSchema : newOrderFormSchema),
        defaultValues: toForm(customer, order),
    })
    const { fields, append, remove } = useFieldArray({ control, name: 'lines' })
    const lines = useWatch({ control, name: 'lines' })

    const total = (field: 'points' | 'valueCents') =>
        lines.reduce((sum, line) => {
            const quantity = Number(line.quantity)
            return Number.isInteger(quantity) && quantity > 0 ? sum + line[field] * quantity : sum
        }, 0)
    const addressError = errors.addressId?.message ?? fieldErrors.addressId
    const commentError = errors.comment?.message ?? fieldErrors.comment
    const linesError = errors.lines?.message ?? errors.lines?.root?.message ?? fieldErrors.lines

    return (
        <form
            onSubmit={handleSubmit((form) => mutate(form, { onSuccess: onSaved }))}
            aria-label={order ? `Modifier la commande ${order.id}` : 'Nouvelle commande'}
            noValidate
        >
            <div className="field">
                <label htmlFor={`${id}-address`}>Adresse de livraison</label>
                <select
                    id={`${id}-address`}
                    aria-invalid={Boolean(addressError)}
                    aria-describedby={addressError ? `${id}-address-error` : undefined}
                    {...register('addressId')}
                >
                    <option value="">
                        {order
                            ? `Garder : ${formatAddress(order.deliveryAddress)}`
                            : 'Choisissez une adresse'}
                    </option>
                    {customer.addresses.map((address) => (
                        <option key={address.id} value={address.id}>
                            {formatAddress(address)}
                        </option>
                    ))}
                </select>
                {addressError && (
                    <span id={`${id}-address-error`} className="error">
                        {addressError}
                    </span>
                )}
            </div>
            <fieldset>
                <legend>Articles</legend>
                <SearchSelect
                    name="stocks"
                    searchLabel="Rechercher un article"
                    label="Ajouter un article"
                    placeholder="Choisissez un article"
                    fetchOptions={(name) => fetchStocks({ name })}
                    optionLabel={(stock) => `${stock.itemName} (en stock : ${stock.quantity})`}
                    value={null}
                    onChange={(stock) => {
                        if (!stock || lines.some(({ itemId }) => itemId === stock.itemId)) return
                        append({
                            itemId: stock.itemId,
                            itemName: stock.itemName,
                            points: stock.points,
                            valueCents: stock.valueCents,
                            availableQuantity: stock.quantity,
                            quantity: '1',
                        })
                    }}
                />
                {fields.map((line, index) => (
                    <div key={line.id}>
                        <Field
                            label={`Quantité de ${line.itemName}`}
                            inputMode="numeric"
                            hint={`En stock : ${formatNumber(line.availableQuantity)} · ${formatNumber(line.points)} points · ${formatEuros(line.valueCents)} l’unité`}
                            error={
                                errors.lines?.[index]?.quantity?.message ??
                                fieldErrors[`lines[${index}].quantity`]
                            }
                            {...register(`lines.${index}.quantity`)}
                        />
                        <button
                            type="button"
                            aria-label={`Retirer ${line.itemName}`}
                            onClick={() => {
                                remove(index)
                                // The errors of the API follow the previous numbering
                                reset()
                            }}
                        >
                            Retirer
                        </button>
                    </div>
                ))}
                {linesError && <p className="error">{linesError}</p>}
            </fieldset>
            <p>
                Total : {formatNumber(total('points'))} points, {formatEuros(total('valueCents'))}
            </p>
            <Field label="Commentaire (facultatif)" error={commentError} {...register('comment')} />
            {error && <ErrorAlert error={error} />}
            <button type="submit" disabled={isPending}>
                {isPending ? 'Enregistrement…' : 'Enregistrer'}
            </button>
            <button type="button" onClick={onCancel}>
                Annuler
            </button>
        </form>
    )
}
