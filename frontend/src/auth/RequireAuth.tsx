import { useEffect, useState } from 'react'
import { Navigate, Outlet } from 'react-router'
import { auth } from '../api/client'

export function RequireAuth() {
  const [state, setState] = useState<'checking' | 'in' | 'out'>('checking')

  useEffect(() => {
    auth.me().then(() => setState('in')).catch(() => setState('out'))
  }, [])

  if (state === 'checking') return <p>Loading…</p>
  if (state === 'out') return <Navigate to="/login" replace />
  return <Outlet />
}