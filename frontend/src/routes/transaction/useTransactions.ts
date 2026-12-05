
import { useEffect, useState } from 'react'
import { api, ApiError } from '../../api/client'

export interface TransactionEntry {
    account: string;
    amountCents: number;
}

export interface Transaction {
    id: string;
    memo: string;
    createdAt: string;
    entries: TransactionEntry[];
}

export interface Account {
    accountId: number;
    name: string;
    entityId: number;
}

export function useTransactions() {
    const [data, setData] = useState<Transaction[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        let alive = true

        api.get<Transaction[]>('/transactions')
            .then(d => {
                if (alive) setData(d)
            })
            .catch((e: ApiError) => {
                if (alive) setError(e.message)
            })
            .finally(() => {
                if (alive) setLoading(false)
            })

        return () => { alive = false }
    }, [])

    return { data, error, loading }
}

// export function useAccounts() {
//     const [data, setData] = useState<Account[] | null>(null)
//     const [error, setError] = useState<string | null>(null)
//     const [loading, setLoading] = useState(true)

//     useEffect(() => {
//         let alive = true

//         api.get<Account[]>('/transactions/accounts')
//             .then(d => {
//                 if (alive) setData(d)
//             })
//             .catch((e: ApiError) => {
//                 if (alive) setError(e.message)
//             })
//             .finally(() => {
//                 if (alive) setLoading(false)
//             })

//         return () => { alive = false }
//     }, [])

//     return { data, error, loading }
// }

export function useAccounts() {
    const [data, setData] = useState<Account[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        let alive = true

        api.get<Account[]>('/transactions/accounts')
            .then(d => { if (alive) setData(d) })
            .catch((e: ApiError) => {
                if (alive) setError(e.message)
            })
            .finally(() => {
                if (alive) setLoading(false)
            })

        return () => { alive = false }
    }, [])

    return { data, error, loading }
}

