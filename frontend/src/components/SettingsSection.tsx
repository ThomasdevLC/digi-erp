import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { useSettings, useUpdateSetting } from '@/hooks/useReference'
import { wholeNumber } from '@/schemas/reference.schema'
import type { Setting } from '@/schemas/reference.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'

export function SettingsSection() {
    const settings = useSettings()

    return (
        <section className="panel padded" aria-labelledby="settings-title">
            <h2 id="settings-title">Paramètres</h2>
            {settings.isPending && <p role="status">Chargement…</p>}
            {settings.isError && (
                <ErrorAlert error={settings.error} onRetry={() => void settings.refetch()} />
            )}
            {settings.data?.map((setting) => (
                <SettingForm key={setting.code} setting={setting} />
            ))}
        </section>
    )
}

function SettingForm({ setting }: { setting: Setting }) {
    const { code, label, min, max } = setting
    const { mutate, error, isPending, isSuccess, reset } = useUpdateSetting()
    const [value, setValue] = useState(String(setting.value))
    const [invalid, setInvalid] = useState<string>()

    const save = (event: SubmitEvent) => {
        event.preventDefault()
        const parsed = wholeNumber(min, max).safeParse(value)
        setInvalid(parsed.error?.issues[0].message)
        if (parsed.success) mutate({ code, value: parsed.data })
    }

    return (
        <form onSubmit={save} noValidate>
            <Field
                label={label}
                inputMode="numeric"
                hint={`Nombre entier entre ${min} et ${max}`}
                value={value}
                error={invalid}
                onChange={(event) => {
                    setValue(event.target.value)
                    reset()
                }}
            />
            {error && <ErrorAlert error={error} />}
            {isSuccess && <p role="status">Paramètre enregistré.</p>}
            <button type="submit" disabled={isPending}>
                Enregistrer
            </button>
        </form>
    )
}
