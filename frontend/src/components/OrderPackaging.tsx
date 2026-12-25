import { useId, useState } from 'react'
import type { SubmitEvent } from 'react'
import { useConfirm } from '@/hooks/useConfirm'
import { useCalculatePackaging, useValidatePackaging } from '@/hooks/useOrders'
import { formatEuros, formatNumber, formatVolume } from '@/lib/format'
import type { Order, PackagingProposal } from '@/schemas/order.schema'
import { ErrorAlert } from './ErrorAlert'
import { Table } from './Table'

export function OrderPackaging({ order }: { order: Order }) {
    const calculation = useCalculatePackaging(order.id)

    if (order.parcel) return <ParcelDetail parcel={order.parcel} />
    if (order.status !== 'PENDING') return <p>Aucun conditionnement enregistré.</p>

    return (
        <>
            <button
                type="button"
                disabled={calculation.isPending}
                onClick={() => calculation.mutate()}
            >
                {calculation.isPending ? 'Calcul…' : 'Calculer le conditionnement'}
            </button>
            {calculation.error && <ErrorAlert error={calculation.error} />}
            {calculation.data && (
                <PackagingChoice
                    key={calculation.submittedAt}
                    orderId={order.id}
                    proposal={calculation.data}
                />
            )}
        </>
    )
}

function ParcelDetail({ parcel }: { parcel: NonNullable<Order['parcel']> }) {
    return (
        <dl>
            <dt>Emballage</dt>
            <dd>
                {parcel.packagingName}, {parcel.packagingLengthMm} × {parcel.packagingWidthMm} ×{' '}
                {parcel.packagingHeightMm} mm, {formatNumber(parcel.packagingWeightGrams)} g
            </dd>
            <dt>Volume des articles</dt>
            <dd>
                {formatVolume(parcel.itemsVolumeMm3)} cm³ (remplissage autorisé :{' '}
                {parcel.fillRatePercent} %)
            </dd>
            <dt>Poids total</dt>
            <dd>{formatNumber(parcel.totalWeightGrams)} g</dd>
            <dt>Frais d’envoi</dt>
            <dd>
                {formatEuros(parcel.shippingCents)} ({parcel.shippingFeeLabel})
            </dd>
        </dl>
    )
}

interface PackagingChoiceProps {
    orderId: number
    proposal: PackagingProposal
}

function PackagingChoice({ orderId, proposal }: PackagingChoiceProps) {
    const id = useId()
    const { mutate, error, isPending } = useValidatePackaging(orderId)
    const { recommendedPackagingId, packagings, rejectedPackagings } = proposal
    const { confirm, dialog } = useConfirm()
    const [chosenId, setChosenId] = useState(recommendedPackagingId)

    const validate = async (event: SubmitEvent) => {
        event.preventDefault()
        const chosen = packagings.find(({ packagingId }) => packagingId === chosenId)
        if (!chosen) return
        const message = `L’emballage « ${chosen.name} » sera validé, le stock sera déduit et la commande ne sera plus modifiable.`
        if (await confirm({ message })) mutate(chosen.packagingId)
    }

    return (
        <form onSubmit={(event) => void validate(event)} aria-label="Choix de l’emballage">
            {dialog}
            <p>
                Articles : {formatVolume(proposal.itemsVolumeMm3)} cm³,{' '}
                {formatNumber(proposal.itemsWeightGrams)} g. Remplissage autorisé :{' '}
                {proposal.fillRatePercent} %.
            </p>
            {recommendedPackagingId === null && (
                <p role="status">Aucune tranche de frais d’envoi ne couvre le poids du colis.</p>
            )}
            <Table>
                <caption>Emballages valides, du plus petit au plus grand</caption>
                <thead>
                    <tr>
                        <th scope="col">Emballage</th>
                        <th scope="col">Dimensions (mm)</th>
                        <th scope="col">Remplissage</th>
                        <th scope="col">Poids total (g)</th>
                        <th scope="col">Frais d’envoi</th>
                    </tr>
                </thead>
                <tbody>
                    {packagings.map((packaging) => (
                        <tr key={packaging.packagingId}>
                            <td>
                                <label>
                                    <input
                                        type="radio"
                                        name={id}
                                        checked={packaging.packagingId === chosenId}
                                        disabled={packaging.unavailableReason !== null}
                                        onChange={() => setChosenId(packaging.packagingId)}
                                    />
                                    {packaging.name}
                                    {packaging.packagingId === recommendedPackagingId &&
                                        ' (recommandé)'}
                                </label>
                            </td>
                            <td>
                                {packaging.lengthMm} × {packaging.widthMm} × {packaging.heightMm}
                            </td>
                            <td>{packaging.fillPercent} %</td>
                            <td>{formatNumber(packaging.totalWeightGrams)}</td>
                            <td>
                                {packaging.shippingCents === null
                                    ? packaging.unavailableReason
                                    : formatEuros(packaging.shippingCents)}
                            </td>
                        </tr>
                    ))}
                </tbody>
            </Table>
            {rejectedPackagings.length > 0 && (
                <>
                    <h3>Emballages écartés</h3>
                    <ul>
                        {rejectedPackagings.map(({ packagingId, name, reason }) => (
                            <li key={packagingId}>
                                {name} : {reason}
                            </li>
                        ))}
                    </ul>
                </>
            )}
            {error && <ErrorAlert error={error} />}
            <button type="submit" disabled={isPending || chosenId === null}>
                {isPending ? 'Validation…' : 'Valider le conditionnement'}
            </button>
        </form>
    )
}
