
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api, ApiError } from '../../api/client'
import { useAccounts } from './useTransactions'

export function TransactionForm() {
    const nav = useNavigate()
    const { data: accounts, error: accountsError, loading: accountsLoading } = useAccounts()

    const [memo, setMemo] = useState('')
    const [amount, setAmount] = useState('')
    const [fromAccount, setFromAccount] = useState('')
    const [toAccount, setToAccount] = useState('')
    const [error, setError] = useState<string | null>(null)
    const [saving, setSaving] = useState(false)

    function validate(): string | null {
        if (!memo.trim()) {
            return 'Please enter a transaction memo.'
        }

        if (!fromAccount || !toAccount) {
            return 'Please select both a source and destination account.'
        }

        if (fromAccount === toAccount) {
            return 'Source and destination accounts must be different.'
        }

        const parsedAmount = Number(amount)

        if (!amount.trim() || !Number.isFinite(parsedAmount) || parsedAmount <= 0) {
            return 'Please enter an amount greater than $0.00.'
        }

        if (Math.round(parsedAmount * 100) <= 0) {
            return 'Amount must be at least $0.01.'
        }

        if (Math.abs(parsedAmount * 100 - Math.round(parsedAmount * 100)) > 0.000001) {
            return 'Please enter an amount with no more than two decimal places.'
        }

        return null
    }

    async function submit() {
        setError(null)

        const validationError = validate()

        if (validationError) {
            setError(validationError)
            return
        }

        setSaving(true)

        try {
            await api.post('/transactions', {
                memo: memo.trim(),
                fromAccountId: Number(fromAccount),
                toAccountId: Number(toAccount),
                amountCents: Math.round(Number(amount) * 100)
            })

            nav('/')
        } catch (e) {
            setError((e as ApiError).message)
        } finally {
            setSaving(false)
        }
    }

    return (
        <div>
            <h2>Post transaction</h2>

            <div>
                <label>
                    Memo
                    <input
                        value={memo}
                        onChange={e => setMemo(e.target.value)}
                    />
                </label>
            </div>

            <div>
                <label>
                    From Account
                    <select
                        value={fromAccount}
                        onChange={e => setFromAccount(e.target.value)}
                        disabled={accountsLoading}
                    >
                        <option value="">Select source account</option>
                        {accounts?.map(account => (
                            <option key={account.accountId} value={account.accountId}>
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
                        disabled={accountsLoading}
                    >
                        <option value="">Select destination account</option>
                        {accounts?.map(account => (
                            <option key={account.accountId} value={account.accountId}>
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
                        required
                    />
                </label>
            </div>

            {accountsLoading && <p>Loading accounts...</p>}
            {accountsError && <p role="alert">Couldn't load accounts: {accountsError}</p>}
            {error && <p role="alert">{error}</p>}

            <button
                disabled={saving || accountsLoading || !!accountsError}
                onClick={submit}
            >
                {saving ? 'Posting...' : 'Post'}
            </button>
        </div>
    )
}
