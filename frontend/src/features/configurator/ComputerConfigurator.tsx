import { useMemo, useState } from 'react'
import { calculateBuildBudget, euro } from './buildBudget'
import BuildEvaluation from './components/BuildEvaluation'
import CatalogSelect from './components/CatalogSelect'
import {
  getPartIds,
  writeSavedBuild,
  type CatalogItem,
  type PartId,
  type SelectedParts,
} from './savedBuild'

import './budget.css'

type ConfiguratorProps = {
  companyId: string
  budget: string
  onBudgetChange: (value: string) => void
  initialParts?: SelectedParts
}

type Motherboard = CatalogItem & {
  socket: string
  memoryType: string
}

type Processor = CatalogItem & {
  socket: string
}

type Memory = CatalogItem & {
  memoryType: string
  capacityGb: number
}

type GraphicsCard = CatalogItem & {
  lengthMm: number
}

type Storage = CatalogItem & {
  capacityGb: number
}

type ComputerCase = CatalogItem & {
  maxGpuLengthMm: number
}

type Cooler = CatalogItem & {
  heightMm: number
}

type PowerSupply = CatalogItem & {
  wattage: number
}

export default function ComputerConfigurator({
                                               companyId,
                                               budget,
                                               onBudgetChange,
                                               initialParts,
                                             }: ConfiguratorProps) {
  const [selectedParts, setSelectedParts] = useState<SelectedParts>(() => initialParts ?? {})
  const [savedBuildNotice, setSavedBuildNotice] = useState<{
    text: string
    error: boolean
  } | null>(null)

  const parts = useMemo(() => getPartIds(selectedParts), [selectedParts])

  const { totalCents, budgetCents, validBudget, overBudget, balance } =
      calculateBuildBudget(selectedParts, budget)

  const selectedCount = Object.values(parts).filter((id) => id > 0).length

  function selectPart(field: PartId, item: CatalogItem | null) {
    setSelectedParts((current) => ({ ...current, [field]: item }))
    setSavedBuildNotice(null)
  }

  function saveBuild() {
    const snapshot = { parts, budget }

    try {
      writeSavedBuild(companyId, snapshot)
      setSavedBuildNotice({
        text: 'Komplektacija išsaugota šiame įrenginyje.',
        error: false,
      })
    } catch {
      setSavedBuildNotice({
        text: 'Naršyklėje nepavyko išsaugoti komplektacijos.',
        error: true,
      })
    }
  }

  function catalogUrl(category: string, filters: PartId[] = []) {
    const url = `/api/companies/${companyId}/${category}`
    const params = new URLSearchParams()

    for (const field of filters) {
      if (parts[field] > 0) {
        params.set(field, String(parts[field]))
      }
    }

    if (params.size === 0) {
      return url
    }

    return `${url}/compatible?${params}`
  }

  let powerSupplyUrl = catalogUrl('power-supplies')

  if (parts.processorId && parts.graphicsCardId) {
    powerSupplyUrl = catalogUrl('power-supplies', [
      'processorId',
      'graphicsCardId',
    ])
  }

  return (
      <main className="configurator">
        <h1>Kompiuterio komplektavimas</h1>

        <section className="parts-list">
          <header className="parts-heading">
            <h2>Komponentai</h2>
            <span aria-live="polite">Pasirinkta {selectedCount} iš 8</span>
          </header>

          <CatalogSelect<Motherboard>
              id="motherboard"
              label="Pagrindinė plokštė"
              placeholder="Pasirink pagrindinę plokštę"
              emptyMessage="Tinkamų pagrindinių plokščių nėra."
              url={catalogUrl('motherboards', [
                'processorId',
                'memoryId',
                'storageId',
              ])}
              selectedItem={selectedParts.motherboardId}
              onChange={(item) => selectPart('motherboardId', item)}
              describe={(board) => `${board.socket} · ${board.memoryType}`}
          />

          <CatalogSelect<Processor>
              id="processor"
              label="Procesorius"
              placeholder="Pasirink procesorių"
              emptyMessage="Tinkamų procesorių nėra."
              url={catalogUrl('processors', [
                'motherboardId',
                'coolerId',
                'graphicsCardId',
                'powerSupplyId',
              ])}
              selectedItem={selectedParts.processorId}
              onChange={(item) => selectPart('processorId', item)}
              describe={(processor) => processor.socket}
          />

          <CatalogSelect<Memory>
              id="memory"
              label="Operatyvioji atmintis (RAM)"
              placeholder="Pasirink RAM"
              emptyMessage="Tinkamos RAM nėra."
              url={catalogUrl('memories', ['motherboardId'])}
              selectedItem={selectedParts.memoryId}
              onChange={(item) => selectPart('memoryId', item)}
              describe={(memory) =>
                  `${memory.capacityGb} GB · ${memory.memoryType}`
              }
          />

          <CatalogSelect<GraphicsCard>
              id="graphics-card"
              label="Vaizdo plokštė"
              placeholder="Pasirink vaizdo plokštę"
              emptyMessage="Tinkamų vaizdo plokščių nėra."
              url={catalogUrl('graphics-cards', [
                'caseId',
                'processorId',
                'powerSupplyId',
              ])}
              selectedItem={selectedParts.graphicsCardId}
              onChange={(item) => selectPart('graphicsCardId', item)}
              describe={(card) => `${card.lengthMm} mm`}
          />

          <CatalogSelect<Storage>
              id="storage"
              label="SSD diskas"
              placeholder="Pasirink SSD"
              emptyMessage="Tinkamų SSD nėra."
              url={catalogUrl('storages', ['motherboardId'])}
              selectedItem={selectedParts.storageId}
              onChange={(item) => selectPart('storageId', item)}
              describe={(storage) => `${storage.capacityGb} GB`}
          />

          <CatalogSelect<ComputerCase>
              id="computer-case"
              label="Korpusas"
              placeholder="Pasirink korpusą"
              emptyMessage="Tinkamų korpusų nėra."
              url={catalogUrl('cases', ['graphicsCardId', 'coolerId'])}
              selectedItem={selectedParts.caseId}
              onChange={(item) => selectPart('caseId', item)}
              describe={(item) => `vaizdo plokštei iki ${item.maxGpuLengthMm} mm`}
          />

          <CatalogSelect<Cooler>
              id="cooler"
              label="Procesoriaus aušintuvas"
              placeholder="Pasirink aušintuvą"
              emptyMessage="Tinkamų aušintuvų nėra."
              url={catalogUrl('coolers', ['processorId', 'caseId'])}
              selectedItem={selectedParts.coolerId}
              onChange={(item) => selectPart('coolerId', item)}
              describe={(cooler) => `${cooler.heightMm} mm`}
          />

          <CatalogSelect<PowerSupply>
              id="power-supply"
              label="Maitinimo blokas"
              placeholder="Pasirink maitinimo bloką"
              emptyMessage="Tinkamų maitinimo blokų nėra."
              url={powerSupplyUrl}
              selectedItem={selectedParts.powerSupplyId}
              onChange={(item) => selectPart('powerSupplyId', item)}
              describe={(supply) => `${supply.wattage} W`}
          />
        </section>

        <aside className="budget-summary" aria-labelledby="budget-heading">
          <h2 id="budget-heading">Komplektacijos suvestinė</h2>

          <div className="budget-row">
            <label htmlFor="budget">Planuojamas biudžetas (€)</label>
            <input
                id="budget"
                type="text"
                inputMode="decimal"
                placeholder="Pvz., 1000,00"
                value={budget}
                onChange={(event) => onBudgetChange(event.target.value)}
            />
          </div>

          <p className="live-total">
            Pasirinktų dalių kaina{' '}
            <strong>{euro.format(totalCents / 100)}</strong>
          </p>

          {validBudget && (
              <div className="budget-meter" data-over={overBudget}>
                <progress
                    aria-label="Panaudotas biudžetas"
                    max={budgetCents}
                    value={Math.min(totalCents, budgetCents)}
                />
                <p role="status">{balance}</p>
              </div>
          )}

          <BuildEvaluation
              key={JSON.stringify([companyId, parts, budget])}
              companyId={companyId}
              parts={parts}
              budget={budget}
          />

          <div className="saved-build-actions">
            <button
                type="button"
                onClick={saveBuild}
                disabled={selectedCount === 0}
            >
              Išsaugoti komplektaciją
            </button>
          </div>

          {savedBuildNotice && (
              <p role={savedBuildNotice.error ? 'alert' : 'status'}>
                {savedBuildNotice.text}
              </p>
          )}
        </aside>
      </main>
  )
}
