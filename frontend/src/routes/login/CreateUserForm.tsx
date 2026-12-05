//import { useState } from 'react'
//import { useNavigate } from 'react-router'
//import { api, ApiError } from '../../api/client'

// form for creating user and api call to create said user
export function CreateUserForm() {
	/*
	const nav = useNavigate()
	const [memo, setMemo] = useState('')
  	const [amount, setAmount] = useState('')
  	const [error, setError] = useState<string | null>(null)
  	const [saving, setSaving] = useState(false)

	async function submit() {
		setSaving(true); setError(null)
		try {
		  // Posts a balanced two-line transaction on the server (debit/credit).
		  await api.post('/transactions', { memo, amountCents: Math.round(parseFloat(amount) * 100) })
		  nav('/')
		} catch (e) {
		  setError((e as ApiError).message)
		} finally {
		  setSaving(false)
		}
	  }
	*/
	return (
		
		<html lang="en">
			<head>
				<title>User Creation</title>
			</head>

			<body>
				<h1>Enter Your User Information</h1>

				<form action="@{/create}" method="post">
					<div>
						<input type="text" name="firstName" placeholder="First Name"/>
					</div>

					<div>
						<input type="text" name="lastName" placeholder="Last Name"/>
					</div>

                    <div>
						<input type="text" name="userName" placeholder="User Name"/>
					</div>

                    <div>
						<input type="text" name="Email" placeholder="Email"/>
					</div>
				
					<input type="submit" value="Create" />
				</form>
			</body>
		</html>
		
	)
}