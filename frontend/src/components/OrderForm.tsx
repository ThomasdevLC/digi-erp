import { useId } from 'react'
import { useFieldArray, useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { fetchStocks } from '@/api/stocks.api'
import { useConfirm } from '@/hooks/useConfirm'
import { useSaveOrder } from '@/hooks/useOrders'
import { formatAddress, formatEuros, formatNumber } from '@/lib/format'
import { ApiError } from '@/lib/http-client'
import type { Customer } from '@/schemas/customer.schema'
import { newOrderFormSchema, orderFormSchema } from '@/schemas/order.schema'
import type { Order, OrderFormInput, OrderFormOutput } from '@/schemas/order.schema'
import type { Stock } from '@/schemas/stock.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import { Panel } from './Panel'
import { SearchSelect } from './SearchSelect'
import { Table } from './Table'
import styles from './OrderForm.module.css'

interface OrderFormProps {
    customer: Customer
    // Order to update, a new one is created without it
    order?: Order
    onSaved: (order: Order) => void
    onCancel: () => void
    // Impossible once the order is created
    onChangeCustomer?: () => void
}

const toForm = (customer: Customer, order?: Order): OrderFormInput => ({
    addressId: !order && customer.addresses.length === 1 ? String(customer.addresses[0].id) : '',
    comment: order?.comment ?? '',
    lines: order?.lines.map((line) => ({ ...line, quantity: String(line.quantity) })) ?? [],
})

// A quantity being typed may not be a number yet
const sumOf = (field: 'points' | 'valueCents', lines: OrderFormInput['lines']) =>
    lines.reduce((sum, line) => {
        const quantity = Number(line.quantity)
        return Number.isInteger(quantity) && quantity > 0 ? sum + line[field] * quantity : sum
    }, 0)

export function OrderForm({
    customer,
    order,
    onSaved,
    onCancel,
    onChangeCustomer,
}: OrderFormProps) {
    const id = useId()
    const { confirm, dialog } = useConfirm()
    const { mutate, reset, error, isPending } = useSaveOrder(
        order ? { orderId: order.id } : { customerId: customer.id },
    )
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}
    const {
        control,
        register,
        handleSubmit,
        formState: { errors, isDirty },
    } = useForm<OrderFormInput, unknown, OrderFormOutput>({
        resolver: zodResolver(order ? orderFormSchema : newOrderFormSchema),
        defaultValues: toForm(customer, order),
    })
    const { fields, append, remove } = useFieldArray({ control, name: 'lines' })
    const lines = useWatch({ control, name: 'lines' })

    const total = (field: 'points' | 'valueCents') => sumOf(field, lines)
    const addressError = errors.addressId?.message ?? fieldErrors.addressId
    const commentError = errors.comment?.message ?? fieldErrors.comment
    const linesError = errors.lines?.message ?? errors.lines?.root?.message ?? fieldErrors.lines

    const renderLine = (line: (typeof fields)[number], index: number) => {
        const quantityError =
            errors.lines?.[index]?.quantity?.message ?? fieldErrors[`lines[${index}].quantity`]
        const errorId = `${id}-quantity-${line.id}`
        return (
            <tr key={line.id}>
                <td>{line.itemName}</td>
                <td>{formatNumber(line.availableQuantity)}</td>
                <td>
                    <input
                        inputMode="numeric"
                        aria-label={`Quantité de ${line.itemName}`}
                        aria-invalid={Boolean(quantityError)}
                        aria-describedby={quantityError ? errorId : undefined}
                        onFocus={(event) => event.target.select()}
                        {...register(`lines.${index}.quantity`)}
                    />
                    {quantityError && (
                        <span id={errorId} className="error">
                            {quantityError}
                        </span>
                    )}
                </td>
                <td>{formatNumber(sumOf('points', [lines[index] ?? line]))}</td>
                <td>
                    <button
                        type="button"
                        className="button-quiet button-danger"
                        aria-label={`Retirer ${line.itemName}`}
                        onClick={() => {
                            remove(index)
                            // The errors of the API follow the previous numbering
                            reset()
                        }}
                    >
                        Retirer
                    </button>
                </td>
            </tr>
        )
    }

    const leave = async (action: () => void) => {
        const confirmed =
            !isDirty ||
            (await confirm({
                title: 'Abandonner la saisie ?',
                message: 'Ce que vous avez saisi n’est pas enregistré et sera perdu.',
                danger: true,
            }))
        if (confirmed) action()
    }

    const add = (stock: Stock) =>
        // The quantity to fill in gets the focus
        append({
            itemId: stock.itemId,
            itemName: stock.itemName,
            points: stock.points,
            valueCents: stock.valueCents,
            availableQuantity: stock.quantity,
            quantity: '1',
        })
    const isAdded = (stock: Stock) => lines.some(({ itemId }) => itemId === stock.itemId)

    const stockDetail = (stock: Stock) => {
        if (isAdded(stock)) return 'Déjà ajouté'
        if (stock.quantity === 0) return <span className="shortage">Rupture</span>
        return `${formatNumber(stock.quantity)} en stock · ${formatNumber(stock.points)} points`
    }

    return (
        <>
            {dialog}
            <form
                className="split"
                onSubmit={(event) =>
                    void handleSubmit((form) => mutate(form, { onSuccess: onSaved }))(event)
                }
                aria-label={order ? `Modifier la commande ${order.id}` : 'Nouvelle commande'}
                noValidate
            >
                <Panel title="Articles">
                    <div className={styles.articles}>
                        <SearchSelect
                            name="stocks"
                            label="Ajouter un article"
                            placeholder="Rechercher un article"
                            fetchOptions={(name) => fetchStocks({ name })}
                            optionLabel={({ itemName }) => itemName}
                            optionDetail={stockDetail}
                            isUnavailable={(stock) => stock.quantity === 0 || isAdded(stock)}
                            value={null}
                            onChange={add}
                        />
                        {fields.length === 0 ? (
                            <p className={styles.empty}>
                                Aucun article pour l’instant. Ajoutez-en un avec la recherche
                                ci-dessus.
                            </p>
                        ) : (
                            <Table aria-label="Articles choisis">
                                <thead>
                                    <tr>
                                        <th scope="col">Article</th>
                                        <th scope="col">En stock</th>
                                        <th scope="col">Quantité</th>
                                        <th scope="col">Points</th>
                                        <th scope="col">
                                            <span className="visually-hidden">Actions</span>
                                        </th>
                                    </tr>
                                </thead>
                                <tbody>{fields.map(renderLine)}</tbody>
                            </Table>
                        )}
                        {linesError && (
                            <p role="alert" className="error">
                                {linesError}
                            </p>
                        )}
                    </div>
                </Panel>
                <div className={styles.summary}>
                    <Panel title="Récapitulatif">
                        <div className={styles.customer}>
                            <strong>
                                {customer.firstname} {customer.lastname}
                            </strong>
                            {onChangeCustomer && (
                                <button
                                    type="button"
                                    className="button-quiet"
                                    aria-label="Changer de client"
                                    onClick={() => void leave(onChangeCustomer)}
                                >
                                    Changer
                                </button>
                            )}
                        </div>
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
                        <Field
                            label="Commentaire (facultatif)"
                            error={commentError}
                            {...register('comment')}
                        />
                        <p className={styles.total}>
                            <span>Total</span>{' '}
                            <strong>
                                {formatNumber(total('points'))} points,{' '}
                                {formatEuros(total('valueCents'))}
                            </strong>
                        </p>
                        {error && <ErrorAlert error={error} />}
                        <div className={styles.buttons}>
                            <button type="button" onClick={() => void leave(onCancel)}>
                                Annuler
                            </button>
                            <button type="submit" disabled={isPending}>
                                {isPending ? 'Enregistrement…' : 'Enregistrer'}
                            </button>
                        </div>
                    </Panel>
                </div>
            </form>
        </>
    )
}
