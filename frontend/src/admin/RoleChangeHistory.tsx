
import React, { useEffect, useState } from "react";

interface AuditEntry {
    action: string;
    actor: string;
    affectedUser: string;
    oldRole: string;
    newRole: string;
    at: string;
}

const RoleChangeHistory: React.FC = () => {
    const [changes, setChanges] = useState<AuditEntry[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        fetch("/api/admin/users/audit")
            .then((response) => {
                if (!response.ok) {
                    throw new Error(
                        `Failed to load history (${response.status})`
                    );
                }
                return response.json();
            })
            .then((data: AuditEntry[]) => {
                setChanges(data);
            })
            .catch((err) => setError(err.message))
            .finally(() => setLoading(false));
    }, []);

    const formatDate = (date: string) =>
        new Date(date).toLocaleString();

    if (loading) return <p>Loading role history...</p>;

    if (error) return <p>{error}</p>;

    return (
        <div style={{ padding: "24px" }}>
            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    marginBottom: "24px"
                }}
            >
                <div>
                    <h1>Role Change History</h1>
                    <p>
                        Track administrator activity and changes
                        made to user roles.
                    </p>
                </div>

                <div
                    style={{
                        padding: "12px 20px",
                        backgroundColor: "#f3f4f6",
                        borderRadius: "8px",
                        textAlign: "center"
                    }}
                >
                    <h2 style={{ margin: 0 }}>{changes.length}</h2>
                    <small>Total Changes</small>
                </div>
            </div>

            <div
                style={{
                    border: "1px solid #ddd",
                    borderRadius: "8px",
                    overflowX: "auto"
                }}
            >
                <div
                    style={{
                        padding: "16px 20px",
                        borderBottom: "1px solid #ddd",
                        display: "flex",
                        justifyContent: "space-between"
                    }}
                >
                    <h2 style={{ margin: 0 }}>Recent Activity</h2>
                    <span>{changes.length} records</span>
                </div>

                {changes.length === 0 ? (
                    <p style={{ padding: "24px", textAlign: "center" }}>
                        No role changes have been recorded.
                    </p>
                ) : (
                    <table
                        style={{
                            width: "100%",
                            borderCollapse: "collapse",
                            textAlign: "left"
                        }}
                    >
                        <thead>
                            <tr style={{ backgroundColor: "#f3f4f6" }}>
                                <th style={{ padding: "14px" }}>Date & Time</th>
                                <th style={{ padding: "14px" }}>Administrator</th>
                                <th style={{ padding: "14px" }}>Affected User</th>
                                <th style={{ padding: "14px" }}>Role Change</th>
                                <th style={{ padding: "14px" }}>Action</th>
                            </tr>
                        </thead>

                        <tbody>
                            {changes.map((change, index) => (
                                <tr
                                    key={`${change.at}-${index}`}
                                    style={{
                                        borderTop: "1px solid #ddd"
                                    }}
                                >
                                    <td style={{ padding: "16px" }}>
                                        {formatDate(change.at)}
                                    </td>

                                    <td style={{ padding: "16px", fontWeight: "600" }}>
                                        {change.actor}
                                    </td>

                                    <td style={{ padding: "16px", fontWeight: "600" }}>
                                        {change.affectedUser}
                                    </td>

                                    <td style={{ padding: "16px" }}>
                                        <span
                                            style={{
                                                backgroundColor: "#fff1e8",
                                                color: "#b45309",
                                                padding: "6px 10px",
                                                borderRadius: "5px",
                                                fontSize: "12px",
                                                fontWeight: "600"
                                            }}
                                        >
                                            {change.oldRole}
                                        </span>

                                        <span style={{ margin: "0 10px" }}>
                                            →
                                        </span>

                                        <span
                                            style={{
                                                backgroundColor: "#e8f5ec",
                                                color: "#237a3b",
                                                padding: "6px 10px",
                                                borderRadius: "5px",
                                                fontSize: "12px",
                                                fontWeight: "600"
                                            }}
                                        >
                                            {change.newRole}
                                        </span>
                                    </td>

                                    <td style={{ padding: "16px" }}>
                                        <span
                                            style={{
                                                backgroundColor: "#f0f1f3",
                                                padding: "6px 10px",
                                                borderRadius: "5px",
                                                fontSize: "12px"
                                            }}
                                        >
                                            {change.action.replace("_", " ")}
                                        </span>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                )}
            </div>
        </div>
    );
};

export default RoleChangeHistory;
