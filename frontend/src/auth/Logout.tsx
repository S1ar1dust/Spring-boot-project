import { auth} from '../api/client'

export function Logout() {
	
	auth.logout();

	setTimeout((): void => {
		window.location.reload();
	}, 300);

	return (
		<div>
			Logging out
		</div>
	)
}