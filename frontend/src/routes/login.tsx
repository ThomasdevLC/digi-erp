import { createRoute, redirect, useRouter } from '@tanstack/react-router'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ErrorAlert } from '@/components/ErrorAlert'
import { Field } from '@/components/Field'
import { useLogin } from '@/hooks/useAuth'
import { loginSchema } from '@/schemas/auth.schema'
import type { LoginInput } from '@/schemas/auth.schema'
import { useAuthStore } from '@/store/auth.store'
import { Route as rootRoute } from './__root'
import styles from './login.module.css'

// Only addresses of this application, never another site
const INTERNAL_ADDRESS = /^\/(?![/\\])/

export const Route = createRoute({
    getParentRoute: () => rootRoute,
    path: '/connexion',
    validateSearch: z.object({
        redirect: z.string().regex(INTERNAL_ADDRESS).optional().catch(undefined),
    }),
    beforeLoad: () => {
        if (useAuthStore.getState().token) throw redirect({ to: '/' })
    },
    component: LoginPage,
})

function LoginPage() {
    const router = useRouter()
    const { redirect: target = '/' } = Route.useSearch()
    const sessionExpired = useAuthStore((state) => state.sessionExpired)
    const login = useLogin()
    const {
        register,
        handleSubmit,
        formState: { errors },
    } = useForm<LoginInput>({ resolver: zodResolver(loginSchema) })

    const onSubmit = (input: LoginInput) =>
        login.mutate(input, { onSuccess: () => router.history.push(target) })

    return (
        <main className={styles.page}>
            <div className={styles.card}>
                <img src="/logo.png" alt="Digicheese" width="112" height="112" />
                <h1>Connexion</h1>
                {sessionExpired && !login.error && (
                    <p role="status">Votre session est terminée, reconnectez-vous.</p>
                )}
                <form onSubmit={handleSubmit(onSubmit)} noValidate>
                    <Field
                        label="Adresse de messagerie"
                        type="email"
                        autoComplete="username"
                        error={errors.email?.message}
                        {...register('email')}
                    />
                    <Field
                        label="Mot de passe"
                        type="password"
                        autoComplete="current-password"
                        error={errors.password?.message}
                        {...register('password')}
                    />
                    {login.error && <ErrorAlert error={login.error} />}
                    <button type="submit" disabled={login.isPending}>
                        {login.isPending ? 'Connexion…' : 'Se connecter'}
                    </button>
                </form>
            </div>
        </main>
    )
}
