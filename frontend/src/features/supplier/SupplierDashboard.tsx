import { useEffect, useRef, useState, type FormEvent } from 'react'
import PowerReserveSettings from './PowerReserveSettings'
import SupplierOrders from './SupplierOrders'
import SupplierProducts from './SupplierProducts'
import './supplier.css'

type Account = {
  username: string
  companyId: number
  role: 'EMPLOYEE' | 'ADMIN'
}

export type SupplierLogin = {
  account: Account
  authorization: string
}

export type SupplierSection = 'orders' | 'products' | 'settings'

const sectionName: Record<SupplierSection, string> = {
  orders: 'Užsakymai',
  products: 'Prekės',
  settings: 'Nustatymai',
}

type SupplierDashboardProps = {
  companyId: string
  login: SupplierLogin | null
  section: SupplierSection
  onLogin: (login: SupplierLogin) => void
}

export default function SupplierDashboard({
                                            companyId,
                                            login,
                                            section,
                                            onLogin,
                                          }: SupplierDashboardProps) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const loginRequest = useRef<AbortController | null>(null)

  useEffect(() => () => loginRequest.current?.abort(), [])

  async function openDashboard(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (loginRequest.current) return

    const fields = new FormData(event.currentTarget)
    const username = String(fields.get('username') ?? '').trim()
    const password = String(fields.get('password') ?? '')
    const bytes = new TextEncoder().encode(`${username}:${password}`)
    const encoded = btoa(
        Array.from(bytes, (byte) => String.fromCharCode(byte)).join(''),
    )
    const authorization = `Basic ${encoded}`

    const controller = new AbortController()
    loginRequest.current = controller
    setBusy(true)
    setError('')

    try {
      const response = await fetch('/api/auth/me', {
        headers: { Authorization: authorization },
        signal: controller.signal,
      })
      if (response.status === 401) {
        throw new Error('Neteisingas naudotojo vardas arba slaptažodis.')
      }
      if (!response.ok) {
        throw new Error('Nepavyko prisijungti prie tiekėjo valdymo.')
      }

      const account: Account = await response.json()
      if (String(account.companyId) !== companyId) {
        throw new Error('Ši paskyra priklauso kitai įmonei.')
      }

      if (!controller.signal.aborted) onLogin({ account, authorization })
    } catch (cause) {
      if (controller.signal.aborted) return

      setError(
          cause instanceof Error && !(cause instanceof TypeError)
              ? cause.message
              : 'Nepavyko susisiekti su serveriu.',
      )
    } finally {
      loginRequest.current = null
      if (!controller.signal.aborted) setBusy(false)
    }
  }

  if (!login) {
    return (
        <main className="supplier-dashboard">
          <h1>Tiekėjo valdymas</h1>
          <form className="supplier-form" onSubmit={openDashboard}>
            <label htmlFor="supplier-username">Naudotojo vardas</label>
            <input
                id="supplier-username"
                name="username"
                autoComplete="username"
                required
            />

            <label htmlFor="supplier-password">Slaptažodis</label>
            <input
                id="supplier-password"
                name="password"
                type="password"
                autoComplete="current-password"
                required
            />

            {error && <p role="alert">{error}</p>}
            <button type="submit" disabled={busy}>
              Prisijungti
            </button>
          </form>
        </main>
    )
  }

  const canManage = login.account.role === 'ADMIN'

  return (
      <main className="supplier-dashboard">
        <h1>{sectionName[section]}</h1>
        {section === 'orders' && (
            <SupplierOrders
                companyId={companyId}
                authorization={login.authorization}
                canManage={canManage}
            />
        )}
        {section === 'products' && (
            <SupplierProducts
                companyId={companyId}
                authorization={login.authorization}
                canManage={canManage}
            />
        )}
        {section === 'settings' && canManage && (
            <PowerReserveSettings
                companyId={companyId}
                authorization={login.authorization}
            />
        )}
      </main>
  )
}
