import { useEffect, useState } from "react";
import { useMsal } from "@azure/msal-react";
import { Link } from "react-router-dom";
import { getAnalyticsFromBff } from "../../services/apiService";
import "../../styles/dashboard/dashboard.css";
import "./analytics.css";

export default function Audit() {
  const { instance, accounts } = useMsal();
  const account = accounts[0];
  const [pedido, setPedido] = useState("");
  const [filter, setFilter] = useState("");
  const [revision, setRevision] = useState(0);
  const [rows, setRows] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    let active = true;
    if (!account) return;
    setLoading(true); setError("");
    getAnalyticsFromBff(instance, account, filter ? `audit/pedido/${filter}` : "audit")
      .then(data => { if (active) setRows(data); })
      .catch(e => { if (active) setError(e.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [instance, account, filter, revision]);
  return <div className="dashboard-container">
    <header className="dashboard-header"><h1>Auditoría</h1><Link className="logout-btn" to="/dashboard">Volver</Link></header>
    <main className="dashboard-content analytics">
      <form onSubmit={e => { e.preventDefault(); setFilter(pedido); setRevision(n => n + 1); }}>
        <label htmlFor="pedido-filter">Número de pedido</label>
        <input id="pedido-filter" type="number" min="1" step="1" value={pedido} onChange={e => setPedido(e.target.value)} placeholder="Todos" />
        <button type="submit" disabled={loading}>Consultar</button>
      </form>
      {loading ? <p role="status">Cargando auditoría…</p> : error ? <p role="alert">{error}</p> :
        rows.length === 0 ? <p>No hay eventos para esta consulta.</p> :
        <div className="analytics-table"><table><thead><tr>
          <th>Pedido</th><th>Evento</th><th>Estado anterior</th><th>Estado nuevo</th><th>Usuario</th><th>Fecha y hora</th>
        </tr></thead><tbody>{rows.map(row => <tr key={row.eventId}>
          <td>{row.pedidoId}</td><td>{row.type}</td><td>{row.estadoAnterior}</td>
          <td>{row.estadoNuevo}</td><td>{row.usuario}</td><td>{new Date(row.timestamp).toLocaleString("es-CL")}</td>
        </tr>)}</tbody></table></div>}
    </main>
  </div>;
}
