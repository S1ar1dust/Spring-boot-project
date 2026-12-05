
import { Link } from 'react-router';
import { useTransactions } from './useTransactions';
import { useNavigate } from 'react-router';

export function TransactionList() {
    const { data, error, loading } = useTransactions()
    const nav = useNavigate()

    if (loading) return <p>Loading transactions…</p>

    if (error) {
        return <p role="alert">Couldn't load transactions: {error}</p>
    }

    if (!data || data.length === 0) {
        return (
            <p>
                No transactions yet. <Link to="transaction/new">Post one →</Link>
            </p>
        )
    }

    return (
        <table style={{ borderCollapse: 'collapse', width: '100%' }}>
            <thead>
                <tr>
                    <th style={th}>Date</th>
                    <th style={th}>Memo</th>
                    <th style={th}>Transfer</th>
                    <th style={th}>Amount</th>
                    <th style={th}>ID</th>
                    <th style={th}>Actions</th>
                </tr>
            </thead>
            <tbody>
                {data.map(t => {
                    const outgoing = t.entries.find(e => e.amountCents < 0)
                    const incoming = t.entries.find(e => e.amountCents > 0)

                    const isTransfer =
                        outgoing?.account &&
                        incoming?.account &&
                        outgoing.account !== 'cash' &&
                        incoming.account !== 'revenue'

                    const amount = outgoing
                        ? Math.abs(outgoing.amountCents)
                        : incoming
                            ? Math.abs(incoming.amountCents)
                            : 0

                    return (
                        <tr key={t.id}>
                            <td style={td}>
                                {new Date(t.createdAt).toLocaleString()}
                            </td>
                            <td style={td}>{t.memo}</td>
                            <td style={td}>
                                {isTransfer
                                    ? `${outgoing.account} → ${incoming.account}`
                                    : t.entries.map(e => e.account).join(' / ')}
                            </td>
                            <td style={td}>
                                {(amount / 100).toLocaleString('en-US', {
                                    style: 'currency',
                                    currency: 'USD'
                                })}
                            </td>
                            <td style={td}>
                                <code>{t.id.slice(0, 8)}</code>
                            </td>
                            <td style={td}>
                                <Link to={`/transaction/${t.id}/edit`}>
                                    Edit
                                </Link>

                                {' | '}

                                <Link to={`/transaction/${t.id}/history`}>
                                    View History
                                </Link>
                            </td>
                        </tr>
                    )
                })}
            </tbody>
        </table>
    )
}

const th = {
    textAlign: 'left',
    padding: '6px 8px',
    borderBottom: '2px solid #e3e8ee'
} as const

const td = {
    padding: '6px 8px',
    borderBottom: '1px solid #e3e8ee'
} as const
