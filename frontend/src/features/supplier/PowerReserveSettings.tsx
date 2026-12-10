import { useEffect, useState, type FormEvent } from 'react'

type PowerReserveSettingsProps = {
  companyId: string
  authorization: string
}

type PowerReserveResponse = {
  powerReservePercent: number
}

export default function PowerReserveSettings({
  companyId,
  authorization,
}: PowerReserveSettingsProps) {
  const [value, setValue] = useState('')
  const [loaded, setLoaded] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const url = `/api/companies/${companyId}/management/settings`

  useEffect(() => {
    const controller = new AbortController()

    async function loadSettings() {
      try {
        const response = await fetch(url, {
          headers: { Authorization: authorization },
          signal: controller.signal,
        })
        if (!response.ok) {
          throw new Error('Nepavyko gauti įmonės nustatymų.')
        }

        const settings: PowerReserveResponse = await response.json()
        setValue(String(settings.powerReservePercent))
        setLoaded(true)
      } catch {
        if (!controller.signal.aborted) {
          setError('Nepavyko gauti įmonės nustatymų.')
        }
      }
    }

    void loadSettings()
    return () => controller.abort()
  }, [authorization, url])

  async function saveSettings(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!loaded || saving) {
      return
    }

    setSaving(true)
    setMessage('')
    setError('')

    try {
      const response = await fetch(url, {
        method: 'PUT',
        headers: {
          Authorization: authorization,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ powerReservePercent: Number(value) }),
      })
      if (!response.ok) {
        throw new Error('Nepavyko išsaugoti maitinimo galios rezervo.')
      }

      const settings: PowerReserveResponse = await response.json()
      setValue(String(settings.powerReservePercent))
      setMessage('Maitinimo galios rezervas išsaugotas.')
    } catch {
      setError('Nepavyko išsaugoti maitinimo galios rezervo.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <form className="supplier-form" onSubmit={saveSettings}>
      <h2>Komplektavimo nustatymai</h2>

      <label htmlFor="power-reserve">Maitinimo galios rezervas (%)</label>
      <input
        id="power-reserve"
        type="number"
        min={0}
        max={100}
        step={1}
        value={value}
        disabled={!loaded || saving}
        onChange={(event) => {
          setValue(event.target.value)
          setMessage('')
        }}
        required
      />

      <button type="submit" disabled={!loaded || saving || value === ''}>
        Išsaugoti rezervą
      </button>

      {message && <p role="status">{message}</p>}
      {error && <p role="alert">{error}</p>}
    </form>
  )
}
