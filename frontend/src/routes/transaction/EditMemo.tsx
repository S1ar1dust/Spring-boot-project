
import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { api, ApiError } from '../../api/client'
import { useAccounts } from './useTransactions'

interface TransactionEntry {
    account: string
    accountId?: number
    amountCents: number
}

interface Transaction {
    id: string
    memo: string
    entries: TransactionEntry[]
}

export function EditMemo() {
    const { id } = useParams()
    const nav = useNavigate()

    const {
        data: accounts,
        error: accountsError,
        loading: accountsLoading
    } = useAccounts()

    const [memo, setMemo] = useState('')
    const [fromAccount, setFromAccount] = useState('')
    const [toAccount, setToAccount] = useState('')
    const [amount, setAmount] = useState('')

    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        if (!id) return

        api.get<Transaction[]>('/transactions')
            .then(transactions => {
                const transaction = transactions.find(t => t.id === id)

                if (!transaction) {
                    setError('Transaction not found.')
                    return
                }

                const outgoing = transaction.entries.find(
                    e => e.amountCents < 0
                )

                const incoming = transaction.entries.find(
                    e => e.amountCents > 0
                )

                if (!outgoing || !incoming) {
                    setError('Transaction entries could not be loaded.')
                    return
                }

                setMemo(transaction.memo)
                setFromAccount(String(outgoing.accountId ?? ''))
                setToAccount(String(incoming.accountId ?? ''))
                setAmount((Math.abs(outgoing.amountCents) / 100).toFixed(2))
            })
            .catch((e: ApiError) => setError(e.message))
            .finally(() => setLoading(false))
    }, [id])

    async function submit() {
        setError(null)

        if (!memo.trim()) {
            setError('Memo cannot be blank.')
            return
        }

        if (!fromAccount || !toAccount) {
            setError('Please select both accounts.')
            return
        }

        if (fromAccount === toAccount) {
            setError('Source and destination accounts must be different.')
            return
        }

        const parsedAmount = Number(amount)

        if (
            !amount.trim() ||
            !Number.isFinite(parsedAmount) ||
            parsedAmount <= 0
        ) {
            setError('Please enter a valid amount greater than zero.')
            return
        }

        if (
            Math.abs(parsedAmount * 100 - Math.round(parsedAmount * 100)) >
            0.000001
        ) {
            setError('Amount cannot have more than two decimal places.')
            return
        }

        setSaving(true)

        try {
            await api.patch(`/transactions/${id}`, {
                memo: memo.trim(),
                fromAccountId: Number(fromAccount),
                toAccountId: Number(toAccount),
                amountCents: Math.round(parsedAmount * 100)
            })

            nav('/')
        } catch (e) {
            setError((e as ApiError).message)
        } finally {
            setSaving(false)
        }
    }

    if (loading || accountsLoading) {
        return <p>Loading transaction...</p>
    }

    return (
        <div>
            <h2>Edit Transaction</h2>

            <div>
                <label>
                    Memo
                    <input
                        value={memo}
                        onChange={e => setMemo(e.target.value)}
                        disabled={saving}
                    />
                </label>
            </div>

            <div>
                <label>
                    From Account
                    <select
                        value={fromAccount}
                        onChange={e => setFromAccount(e.target.value)}
                        disabled={saving}
                    >
                        <option value="">Select source account</option>
                        {accounts?.map(account => (
                            <option
                                key={account.accountId}
                                value={account.accountId}
                            >
                                {account.name}
                            </option>
                        ))}
                    </select>
                </label>
            </div>

            <div>
                <label>
                    To Account
                    <select
                        value={toAccount}
                        onChange={e => setToAccount(e.target.value)}
                        disabled={saving}
                    >
                        <option value="">Select destination account</option>
                        {accounts?.map(account => (
                            <option
                                key={account.accountId}
                                value={account.accountId}
                            >
                                {account.name}
                            </option>
                        ))}
                    </select>
                </label>
            </div>

            <div>
                <label>
                    Amount ($)
                    <input
                        type="number"
                        min="0.01"
                        step="0.01"
                        value={amount}
                        onChange={e => setAmount(e.target.value)}
                        disabled={saving}
                    />
                </label>
            </div>

            {accountsError && (
                <p role="alert">
                    Couldn't load accounts: {accountsError}
                </p>
            )}

            {error && <p role="alert">{error}</p>}

            <button
                onClick={submit}
                disabled={saving || !!accountsError}
            >
                {saving ? 'Saving...' : 'Save Changes'}
            </button>

            <button
                onClick={() => nav('/')}
                disabled={saving}
            >
                Cancel
            </button>
        </div>
    )
}
