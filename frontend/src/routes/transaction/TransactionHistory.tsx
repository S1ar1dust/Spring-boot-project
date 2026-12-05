
import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router'
import { api, ApiError } from '../../api/client'

interface HistoryEntry {
    id: string
    transactionId: string
    userId: number
    username: string
    oldMemo: string
    newMemo: string

    oldFromAccountId: number | null
    newFromAccountId: number | null
    oldToAccountId: number | null
    newToAccountId: number | null

    oldFromAccountName: string | null
    newFromAccountName: string | null
    oldToAccountName: string | null
    newToAccountName: string | null

    oldAmountCents: number | null
    newAmountCents: number | null
    changedAt: string
}

export function TransactionHistory() {
    const { id } = useParams()
    const nav = useNavigate()

    const [history, setHistory] = useState<HistoryEntry[]>([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        if (!id) return

        api.get<HistoryEntry[]>(`/transactions/${id}/memo-history`)
            .then(setHistory)
            .catch((e: ApiError) => setError(e.message))
            .finally(() => setLoading(false))
    }, [id])

    function money(cents: number | null) {
        if (cents === null) return '—'

        return (cents / 100).toLocaleString('en-US', {
            style: 'currency',
            currency: 'USD'
        })
    }

    if (loading) return <p>Loading transaction history...</p>

    return (
        <div>
            <h2>Transaction History</h2>

            <button onClick={() => nav('/')}>
                Back to Transactions
            </button>

            {error && <p role="alert">{error}</p>}

            {history.length === 0 && !error && (
                <p>No changes have been made to this transaction.</p>
            )}

            {history.map(entry => (
                <div
                    key={entry.id}
                    style={{
                        border: '1px solid #ccc',
                        borderRadius: '8px',
                        padding: '16px',
                        marginTop: '16px'
                    }}
                >
                    <h3>
                        Change made on{' '}
                        {new Date(entry.changedAt).toLocaleString()}
                    </h3>

                    <p>
                        <strong>Changed by:</strong>{' '}
                        {entry.username ?? `User #${entry.userId}`}
                    </p>

                    <hr />

                    <h4>Memo</h4>
                    <p>Previous: {entry.oldMemo}</p>
                    <p>Updated: {entry.newMemo}</p>

                    <h4>Source Account</h4>
                    <p>
                        Previous: {entry.oldFromAccountName ?? '—'}
                    </p>
                    <p>
                        Updated: {entry.newFromAccountName ?? '—'}
                    </p>

                    <h4>Destination Account</h4>
                    <p>
                        Previous: {entry.oldToAccountName ?? '—'}
                    </p>
                    <p>
                        Updated: {entry.newToAccountName ?? '—'}
                    </p>

                    <h4>Amount</h4>
                    <p>Previous: {money(entry.oldAmountCents)}</p>
                    <p>Updated: {money(entry.newAmountCents)}</p>
                </div>
            ))}
        </div>
    )
}
