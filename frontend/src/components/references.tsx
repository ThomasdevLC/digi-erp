import { useParcelStatistics } from '@/hooks/useStatistics'
import { centsToEuros, formatDay, formatEuros, formatNumber, formatVolume } from '@/lib/format'
import {
    itemInputSchema,
    itemSchema,
    packagingInputSchema,
    packagingSchema,
    shippingFeeInputSchema,
    shippingFeeSchema,
    townInputSchema,
    townSchema,
} from '@/schemas/reference.schema'
import type { Period } from '@/schemas/statistics.schema'
import type { FormField } from './ReferenceForm'
import { PackagingUsage } from './PackagingUsage'
import { ReferenceSection } from './ReferenceSection'
import type { ReferenceView } from './ReferenceSection'

interface Box {
    lengthMm: number
    widthMm: number
    heightMm: number
    volumeMm3: number
}

const dimensionFields: FormField[] = [
    { name: 'lengthMm', label: 'Longueur (mm)', inputMode: 'numeric' },
    { name: 'widthMm', label: 'Largeur (mm)', inputMode: 'numeric' },
    { name: 'heightMm', label: 'Hauteur (mm)', inputMode: 'numeric' },
]

const boxColumns = [
    {
        label: 'Dimensions (mm)',
        value: (box: Box) => `${box.lengthMm} × ${box.widthMm} × ${box.heightMm}`,
    },
    { label: 'Volume (cm³)', value: (box: Box) => formatVolume(box.volumeMm3) },
]

const boxValues = (box?: Box) => ({
    lengthMm: String(box?.lengthMm ?? ''),
    widthMm: String(box?.widthMm ?? ''),
    heightMm: String(box?.heightMm ?? ''),
})

export const ItemsSection = ({ view }: { view: ReferenceView }) => (
    <ReferenceSection
        view={view}
        path="/articles"
        title="Articles"
        createLabel="Ajouter un article"
        searchLabel="Rechercher un article"
        schema={itemSchema}
        inputSchema={itemInputSchema}
        fields={[
            { name: 'name', label: 'Nom' },
            { name: 'weightGrams', label: 'Poids (g)', inputMode: 'numeric' },
            ...dimensionFields,
            { name: 'points', label: 'Points', inputMode: 'numeric' },
            { name: 'valueCents', label: 'Valeur (€)', inputMode: 'decimal' },
        ]}
        columns={[
            { label: 'Nom', value: (item) => item.name },
            { label: 'Poids (g)', value: (item) => formatNumber(item.weightGrams) },
            ...boxColumns,
            { label: 'Points', value: (item) => formatNumber(item.points) },
            { label: 'Valeur', value: (item) => formatEuros(item.valueCents) },
        ]}
        nameOf={(item) => item.name}
        toForm={(item) => ({
            name: item?.name ?? '',
            weightGrams: String(item?.weightGrams ?? ''),
            ...boxValues(item),
            points: String(item?.points ?? ''),
            valueCents: item ? centsToEuros(item.valueCents) : '',
        })}
    />
)

export function PackagingsSection({ period }: { period: Period }) {
    const { data, isError } = useParcelStatistics(period)
    const usages = data?.packagings
    const unnamed = usages?.find(({ packagingName }) => packagingName === null)?.parcels ?? 0

    return (
        <ReferenceSection
            path="/emballages"
            title="Emballages"
            createLabel="Ajouter un emballage"
            searchLabel="Rechercher un emballage"
            note={
                <>
                    Utilisations : colis expédiés du {formatDay(period.start)} au{' '}
                    {formatDay(period.end)}.
                    {unnamed > 0 &&
                        ` ${formatNumber(unnamed)} colis sans emballage enregistré ne sont pas répartis.`}
                </>
            }
            schema={packagingSchema}
            inputSchema={packagingInputSchema}
            fields={[
                { name: 'name', label: 'Nom' },
                ...dimensionFields.map((field) => ({
                    ...field,
                    label: field.label.replace(' (', ' intérieure ('),
                })),
                { name: 'weightGrams', label: 'Poids à vide (g)', inputMode: 'numeric' },
            ]}
            columns={[
                { label: 'Nom', value: (packaging) => packaging.name },
                { ...boxColumns[0], label: 'Dimensions intérieures (mm)' },
                boxColumns[1],
                {
                    label: 'Poids à vide (g)',
                    value: (packaging) => formatNumber(packaging.weightGrams),
                },
                {
                    label: 'Utilisations (12 mois)',
                    value: ({ name }) => (
                        <PackagingUsage name={name} usages={usages} isError={isError} />
                    ),
                },
            ]}
            nameOf={(packaging) => packaging.name}
            toForm={(packaging) => ({
                name: packaging?.name ?? '',
                ...boxValues(packaging),
                weightGrams: String(packaging?.weightGrams ?? ''),
            })}
        />
    )
}

export const TownsSection = () => (
    <ReferenceSection
        path="/communes"
        title="Communes"
        createLabel="Ajouter une commune"
        searchLabel="Rechercher par début de nom ou de code postal"
        schema={townSchema}
        inputSchema={townInputSchema}
        fields={[
            { name: 'name', label: 'Nom' },
            { name: 'postalCode', label: 'Code postal', inputMode: 'numeric' },
        ]}
        columns={[
            { label: 'Nom', value: (town) => town.name },
            { label: 'Code postal', value: (town) => town.postalCode },
        ]}
        nameOf={(town) => `${town.name} (${town.postalCode})`}
        toForm={(town) => ({ name: town?.name ?? '', postalCode: town?.postalCode ?? '' })}
    />
)

export const ShippingFeesSection = () => (
    <ReferenceSection
        path="/frais-envoi"
        title="Frais d’envoi"
        createLabel="Ajouter une tranche"
        searchLabel="Rechercher une tranche"
        schema={shippingFeeSchema}
        inputSchema={shippingFeeInputSchema}
        fields={[
            { name: 'label', label: 'Libellé' },
            { name: 'maxWeightGrams', label: 'Poids maximum (g)', inputMode: 'numeric' },
            { name: 'priceCents', label: 'Prix (€)', inputMode: 'decimal' },
        ]}
        columns={[
            { label: 'Libellé', value: (fee) => fee.label },
            { label: 'Poids maximum (g)', value: (fee) => formatNumber(fee.maxWeightGrams) },
            { label: 'Prix', value: (fee) => formatEuros(fee.priceCents) },
        ]}
        nameOf={(fee) => fee.label}
        toForm={(fee) => ({
            label: fee?.label ?? '',
            maxWeightGrams: String(fee?.maxWeightGrams ?? ''),
            priceCents: fee ? centsToEuros(fee.priceCents) : '',
        })}
    />
)
