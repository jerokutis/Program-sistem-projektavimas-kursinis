import { useState } from 'react'
import ComputerConfigurator from './features/configurator/ComputerConfigurator'
import SavedBuildPage from './features/configurator/SavedBuildPage'
import useCatalogOptions from './features/configurator/hooks/useCatalogOptions'
import type { SelectedParts } from './features/configurator/savedBuild'
import SupplierDashboard, {
  type SupplierLogin,
  type SupplierSection,
} from './features/supplier/SupplierDashboard'
import './layout/workspace.css'

type Company = {
  id: number
  name: string
}

type View = 'configurator' | 'saved' | 'supplier'

export default function App() {
  const companies = useCatalogOptions<Company>('/api/companies')
  const [chosenId, setChosenId] = useState('')
  const [budget, setBudget] = useState('')
  const [view, setView] = useState<View>('configurator')
  const [initialParts, setInitialParts] = useState<SelectedParts>()
  const [supplierLogin, setSupplierLogin] = useState<SupplierLogin | null>(null)
  const [supplierSection, setSupplierSection] = useState<SupplierSection>('orders')

  let companyId = ''
  let companyName = ''
  let status = 'Kraunami tiekėjai...'

  if (companies.status === 'error') {
    status = 'Nepavyko gauti tiekėjų. Atnaujink puslapį.'
  }

  if (companies.status === 'ready') {
    status = 'Tiekėjų nėra.'

    const company = companies.items.find((item) => String(item.id) === chosenId)
        ?? companies.items[0]

    if (company) {
      companyId = String(company.id)
      companyName = company.name
    }
  }

  function openConfigurator() {
    setInitialParts(undefined)
    setView('configurator')
  }

  function openSavedBuild(parts: SelectedParts, savedBudget: string) {
    setInitialParts(parts)
    setBudget(savedBudget)
    setView('configurator')
  }

  function enterSupplierDashboard(login: SupplierLogin) {
    setSupplierSection('orders')
    setSupplierLogin(login)
  }

  return (
      <div className="workspace">
        <aside className={supplierLogin ? 'workspace-sidebar workspace-sidebar--supplier' : 'workspace-sidebar'}>
          {supplierLogin ? (
              <>
                <div className="supplier-identity">
                  <strong>{companyName}</strong>
                  <span>{supplierLogin.account.role === 'ADMIN' ? 'Administratorius' : 'Darbuotojas'}</span>
                </div>

                <nav aria-label="Tiekėjo meniu">
                  <button type="button" aria-pressed={supplierSection === 'orders'} onClick={() => setSupplierSection('orders')}>
                    Užsakymai
                  </button>
                  <button type="button" aria-pressed={supplierSection === 'products'} onClick={() => setSupplierSection('products')}>
                    Prekės
                  </button>
                  {supplierLogin.account.role === 'ADMIN' && (
                      <button type="button" aria-pressed={supplierSection === 'settings'} onClick={() => setSupplierSection('settings')}>
                        Nustatymai
                      </button>
                  )}
                </nav>
                <div className="supplier-sidebar-footer">
                  <button className="supplier-logout" type="button" onClick={() => setSupplierLogin(null)}>
                    Atsijungti
                  </button>
                </div>
              </>
          ) : (
              <>
                <div className="supplier-switch">
                  <label htmlFor="company">Komponentų tiekėjas</label>

                  {companyId && companies.status === 'ready' && (
                      <select
                          id="company"
                          value={companyId}
                          onChange={(event) => {
                            setChosenId(event.target.value)
                            setInitialParts(undefined)
                          }}
                      >
                        {companies.items.map((company) => (
                            <option key={company.id} value={company.id}>
                              {company.name}
                            </option>
                        ))}
                      </select>
                  )}

                  {!companyId && <p role="status">{status}</p>}
                </div>

                <nav aria-label="Pagrindinis meniu">
                  <span className="nav-heading">Meniu</span>

                  <button
                      type="button"
                      aria-pressed={view === 'configurator'}
                      onClick={openConfigurator}
                  >
                <span className="nav-grid" aria-hidden="true">
                  <i />
                  <i />
                  <i />
                  <i />
                </span>
                    Komplektavimas
                  </button>

                  <button
                      type="button"
                      aria-pressed={view === 'saved'}
                      onClick={() => setView('saved')}
                  >
                    Išsaugotos komplektacijos
                  </button>

                  <button
                      type="button"
                      aria-pressed={view === 'supplier'}
                      onClick={() => setView('supplier')}
                  >
                    Tiekėjo valdymas
                  </button>
                </nav>
              </>
          )}
        </aside>

        <div className="workspace-content">
          {companyId && view === 'configurator' && (
              <ComputerConfigurator
                  key={companyId}
                  companyId={companyId}
                  budget={budget}
                  onBudgetChange={setBudget}
                  initialParts={initialParts}
              />
          )}

          {companyId && view === 'saved' && (
              <SavedBuildPage
                  key={companyId}
                  companyId={companyId}
                  companyName={companyName}
                  onOpen={openSavedBuild}
                  onBack={openConfigurator}
              />
          )}

          {companyId && view === 'supplier' && (
              <SupplierDashboard
                  key={companyId}
                  companyId={companyId}
                  login={supplierLogin}
                  section={supplierSection}
                  onLogin={enterSupplierDashboard}
              />
          )}

          {!companyId && (
              <main>
                <h1>Kompiuterio komplektavimas</h1>
              </main>
          )}
        </div>
      </div>
  )
}

