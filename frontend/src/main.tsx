
import React from 'react'

import { createRoot } from 'react-dom/client'
import { createBrowserRouter, RouterProvider } from 'react-router'
import App from './layout/App'
import { RequireAuth } from './auth/RequireAuth'
import { TransactionList } from './routes/transaction/TransactionList'
import { TransactionForm } from './routes/transaction/TransactionForm'
import { LoginForm } from './auth/LoginForm'
import { CreateUserForm } from './routes/login/CreateUserForm'
import AdminUsers from './admin/AdminUsers'
import RoleChangeHistory from './admin/RoleChangeHistory'
import { EditMemo } from './routes/transaction/EditMemo'
import { TransactionHistory } from './routes/transaction/TransactionHistory'
import { Logout } from './auth/Logout'

const router = createBrowserRouter([
    {
        element: <RequireAuth />,
        children: [
            {
                element: <App />,
                children: [
                    { index: true, element: <TransactionList /> },
                    { path: 'transaction/new', element: <TransactionForm /> },
                    { path: 'login/create', element: <CreateUserForm /> },
                    { path: 'logout', element: <Logout /> },
                    { path: 'transaction/:id/edit', element: <EditMemo /> },
                    { path: 'transaction/:id/history', element: <TransactionHistory /> },
                    { path: 'admin/users', element: <AdminUsers /> },
                    { path: 'admin/role-changes', element: <RoleChangeHistory /> }
                ]
            }
        ]
    },
    { path: '/login', element: <LoginForm /> }
])

createRoot(document.getElementById('root')!).render(
    <React.StrictMode>
        <RouterProvider router={router} />
    </React.StrictMode>
)
