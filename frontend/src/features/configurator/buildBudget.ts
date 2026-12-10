import type { SelectedParts } from './savedBuild'

export const euro = new Intl.NumberFormat('lt-LT', {
    style: 'currency',
    currency: 'EUR',
})

export function calculateBuildBudget(
    selectedParts: SelectedParts,
    budget: string,
) {
    const totalCents = Object.values(selectedParts).reduce(
        (sum, item) => sum + (item ? Math.round(item.price * 100) : 0),
        0,
    )

    const normalizedBudget = budget.trim().replace(',', '.')
    const budgetCents = Math.round(Number(normalizedBudget) * 100)
    const validBudget =
        /^\d{1,8}(\.\d{1,2})?$/.test(normalizedBudget) && budgetCents > 0
    const overBudget = validBudget && totalCents > budgetCents

    let balance = ''

    if (validBudget) {
        balance = 'Liko ' + euro.format((budgetCents - totalCents) / 100)

        if (overBudget) {
            balance =
                'Biudžetas viršytas ' + euro.format((totalCents - budgetCents) / 100)
        }
    }

    return { totalCents, budgetCents, validBudget, overBudget, balance }
}
