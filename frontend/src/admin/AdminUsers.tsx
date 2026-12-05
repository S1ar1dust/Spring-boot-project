import { useEffect, useState } from "react";

type Status = "loading" | "forbidden" | "ready";

interface User {
    userId: number;
    firstName: string;
    lastName: string;
    username: string;
    email: string;
    role: string;
}

type Role = string;

interface ApiError {
    error?: string;
}

interface PendingChange {
    user: User;
    newRole: Role;
}

async function getCsrfToken(): Promise<string> {
    await fetch("/api/auth/csrf", {
        credentials: "include",
    });

    const match = document.cookie.match(
        /(?:^|;\s*)XSRF-TOKEN=([^;]+)/
    );

    if (!match) {
        throw new Error("CSRF token cookie not found");
    }

    return decodeURIComponent(match[1]);
}

export default function AdminUsers() {
    const [status, setStatus] = useState<Status>("loading");
    const [users, setUsers] = useState<User[]>([]);
    const [roles, setRoles] = useState<Role[]>([]);
    const [error, setError] = useState("");

    const [pending, setPending] =
        useState<PendingChange | null>(null);

    const [saving, setSaving] = useState(false);

    async function load(): Promise<void> {
        try {
            const [u, r] = await Promise.all([
                fetch("/api/admin/users", {
                    credentials: "include",
                }),
                fetch("/api/admin/users/roles", {
                    credentials: "include",
                }),
            ]);

            if (u.status === 403 || u.status === 401 ||
                r.status === 403 || r.status === 401) {
                setStatus("forbidden");
                return;
            }

            if (!u.ok || !r.ok) {
                throw new Error("Failed to load users or roles");
            }

            const userData: User[] = await u.json();
            const roleData: Role[] = await r.json();

            setUsers(userData);
            setRoles(roleData);
            setStatus("ready");
        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : "Something went wrong"
            );
            setStatus("ready");
        }
    }

    useEffect(() => {
        load();
    }, []);

    async function changeRole(
        userId: number,
        role: string
    ): Promise<void> {
        setError("");

        try {
            const csrfToken = await getCsrfToken();

            const res = await fetch(
                `/api/admin/users/${userId}/role`,
                {
                    method: "PUT",
                    credentials: "include",
                    headers: {
                        "Content-Type": "application/json",
                        "X-XSRF-TOKEN": csrfToken,
                    },
                    body: JSON.stringify({ role }),
                }
            );

            if (!res.ok) {
                const body: ApiError =
                    await res.json().catch(() => ({}));

                throw new Error(
                    body.error ||
                    `Could not change role (${res.status})`
                );
            }

            await load();

        } catch (err) {
            setError(
                err instanceof Error
                    ? err.message
                    : "Could not change role"
            );
        }
    }

    async function confirmChange(): Promise<void> {
        if (!pending) return;

        setSaving(true);

        try {
            await changeRole(
                pending.user.userId,
                pending.newRole
            );
        } finally {
            setSaving(false);
            setPending(null);
        }
    }

    if (status === "loading") {
        return <p>Loading...</p>;
    }

    if (status === "forbidden") {
        return <p>You don't have permission to view this page.</p>;
    }

    return (
        <div>
            <h1>Manage User Roles</h1>

            {error && (
                <p style={{ color: "red" }}>{error}</p>
            )}

            <table>
                <thead>
                    <tr>
                        <th>Name</th>
                        <th>Username</th>
                        <th>Email</th>
                        <th>Role</th>
                    </tr>
                </thead>

                <tbody>
                    {users.map((u) => (
                        <tr key={u.userId}>
                            <td>
                                {u.firstName} {u.lastName}
                            </td>

                            <td>{u.username}</td>
                            <td>{u.email}</td>

                            <td>
                                <select
                                    value={u.role}
                                    onChange={(e) =>
                                        setPending({
                                            user: u,
                                            newRole: e.target.value
                                        })
                                    }
                                >
                                    {roles.map((r) => (
                                        <option key={r} value={r}>
                                            {r}
                                        </option>
                                    ))}
                                </select>
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>

            {pending && (
                <div
                    style={backdropStyle}
                    onClick={() =>
                        !saving && setPending(null)
                    }
                >
                    <div
                        style={modalStyle}
                        role="dialog"
                        aria-modal="true"
                        onClick={(e) => e.stopPropagation()}
                    >
                        <h3>Confirm role change</h3>

                        <p>
                            Change{" "}
                            <strong>
                                {pending.user.firstName}{" "}
                                {pending.user.lastName}
                            </strong>{" "}
                            from <strong>{pending.user.role}</strong>{" "}
                            to <strong>{pending.newRole}</strong>?
                        </p>

                        <div style={{
                            display: "flex",
                            gap: "0.5rem",
                            justifyContent: "flex-end"
                        }}>
                            <button
                                onClick={() => setPending(null)}
                                disabled={saving}
                            >
                                Cancel
                            </button>

                            <button
                                onClick={confirmChange}
                                disabled={saving}
                            >
                                {saving ? "Saving..." : "Confirm"}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}

const backdropStyle: React.CSSProperties = {
    position: "fixed",
    inset: 0,
    background: "rgba(0, 0, 0, 0.4)",
    display: "flex",
    alignItems: "center",
    justifyContent: "center",
};

const modalStyle: React.CSSProperties = {
    background: "#fff",
    color: "#000",
    padding: "1.5rem",
    borderRadius: "8px",
    minWidth: "320px",
};
