import { useState, type FormEvent, } from 'react'
//import {useState, type SubmitEvent} from 'react'
import { useNavigate } from 'react-router'
import { auth, ApiError } from '../api/client'

export function LoginForm() {
	const nav = useNavigate()
	const [username, setUsername] = useState('')
  	const [password, setPassword] = useState('')
  	const [error, setError] = useState<string | null>(null)

	// Runs when the page form is submitted and will attempt to sign user in and if fails throws error on page
    async function submit(e: FormEvent) {
        e.preventDefault()
        setError(null)

        try {
            await auth.login(username, password)

            // Get the logged-in user's information
            const user = await auth.me()

            // Save user information for React
            localStorage.setItem('user', JSON.stringify(user))

            nav('/', { replace: true })
        } catch (err) {
            setError(
                err instanceof ApiError && err.status === 401
                    ? 'Invalid username or password.'
                    : 'Could not reach the server.'
            )
        }
    }
	
	// Returns page html for user login
	return (
		<form onSubmit={submit}>
      		<h2>User Log In</h2>
      		<div><label>Username <input value={username} onChange={e => setUsername(e.target.value)} required/></label></div>
      		<div><label>Password <input type="password" value={password} onChange={e => setPassword(e.target.value)} required/></label></div>
      		{error && <p role="alert">{error}</p>}
			<button type="submit">Sign in</button>
    	</form>	
	)
	//<Link to="/login/create">Create New User</Link>
}