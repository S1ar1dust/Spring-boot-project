import { useEffect, useState } from 'react'
import { Link, Outlet } from 'react-router'

interface User {
    userId: number
    username: string
    role: string
}

export default function App() {
    const [user, setUser] = useState<User | null>(() => {
        return JSON.parse(localStorage.getItem('user') || 'null')
    })

    useEffect(() => {
        const updateUser = () => {
            setUser(JSON.parse(localStorage.getItem('user') || 'null'))
        }

        window.addEventListener('storage', updateUser)

        return () => {
            window.removeEventListener('storage', updateUser)
        }
    }, [])

    const isAdmin = user?.role === 'Admin'

    return (
        <div style={{
            maxWidth: 820,
            margin: '0 auto',
            fontFamily: 'system-ui, sans-serif',
            padding: '1rem',
            color: '#1c2733'
        }}>
            <header style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                borderBottom: '2px solid #e3e8ee',
                paddingBottom: '0.6rem',
                marginBottom: '1rem'
            }}>
                <strong style={{ color: '#204d66' }}>
                    Capstone Starter — Regulated / Ledger
                </strong>

                <nav style={{ fontSize: 14 }}>
                    <Link to="/">Ledger</Link>
                    {' · '}
                    <Link to="transaction/new">New</Link>
                    {' · '}

                    {isAdmin && (
                        <>
                            <Link to="/admin/users">Manage Users</Link>
                            {' · '}
                            <Link to="/admin/role-changes">Role History</Link>
                        </>
                    )}

                    {' · '}

                    <Link to="/logout">Logout</Link>
                </nav>
            </header>

            <main>
                <Outlet />
            </main>
        </div>
    )
}
