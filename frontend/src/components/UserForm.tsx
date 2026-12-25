import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useCreateUser, useRoles, useUpdateUser } from '@/hooks/useUsers'
import { ApiError } from '@/lib/http-client'
import { createUserSchema, roleName, updateUserSchema } from '@/schemas/user.schema'
import type { User, UserFormInput } from '@/schemas/user.schema'
import { ErrorAlert } from './ErrorAlert'
import { Field } from './Field'
import { FormDialog } from './FormDialog'

interface UserFormProps {
    // User to update, a new one is created without it.
    user?: User
    onClose: () => void
}

export function UserForm({ user, onClose }: UserFormProps) {
    const roles = useRoles()
    const createUser = useCreateUser()
    const updateUser = useUpdateUser()
    const { error, isPending } = user ? updateUser : createUser
    const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}

    const {
        register,
        handleSubmit,
        setFocus,
        formState: { errors, isDirty },
    } = useForm<UserFormInput>({
        resolver: zodResolver(user ? updateUserSchema : createUserSchema),
        defaultValues: {
            firstname: user?.firstname ?? '',
            lastname: user?.lastname ?? '',
            email: user?.email ?? '',
            password: '',
            roles: user?.roles ?? [],
        },
    })

    useEffect(() => setFocus('firstname'), [setFocus])

    const save = ({ password, ...input }: UserFormInput, close: () => void) => {
        if (user) {
            const changes = password ? { ...input, password } : input
            updateUser.mutate({ id: user.id, changes }, { onSuccess: close })
        } else {
            createUser.mutate({ ...input, password }, { onSuccess: close })
        }
    }

    const messageOf = (field: keyof UserFormInput) => errors[field]?.message ?? fieldErrors[field]

    return (
        <FormDialog
            title={user ? `Modifier ${user.email}` : 'Créer un utilisateur'}
            size="medium"
            isDirty={isDirty}
            isPending={isPending}
            canSubmit={roles.isSuccess}
            submitLabel="Valider"
            onSubmit={(event, close) => void handleSubmit((form) => save(form, close))(event)}
            onClose={onClose}
        >
            <div className="form-row">
                <Field label="Prénom" error={messageOf('firstname')} {...register('firstname')} />
                <Field label="Nom" error={messageOf('lastname')} {...register('lastname')} />
            </div>
            <Field label="Email" type="email" error={messageOf('email')} {...register('email')} />
            <Field
                label="Mot de passe"
                type="password"
                autoComplete="new-password"
                hint={user ? 'Laissez vide pour garder le mot de passe actuel' : undefined}
                error={messageOf('password')}
                {...register('password')}
            />
            <fieldset
                className="choices"
                aria-describedby={messageOf('roles') ? 'roles-error' : undefined}
            >
                <legend>Rôles</legend>
                {roles.isPending && <p role="status">Chargement des rôles…</p>}
                {roles.isError && (
                    <ErrorAlert error={roles.error} onRetry={() => void roles.refetch()} />
                )}
                {roles.data?.map(({ id, roleLabel }) => (
                    <label key={id}>
                        <input type="checkbox" value={roleLabel} {...register('roles')} />
                        {roleName(roleLabel)}
                    </label>
                ))}
                {messageOf('roles') && (
                    <span id="roles-error" className="error">
                        {messageOf('roles')}
                    </span>
                )}
            </fieldset>
            {error && <ErrorAlert error={error} />}
        </FormDialog>
    )
}
