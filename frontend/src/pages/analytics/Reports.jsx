import { useEffect, useState } from "react";
import { useMsal } from "@azure/msal-react";
import { Link } from "react-router-dom";
import { getAnalyticsFromBff } from "../../services/apiService";
import "../../styles/dashboard/dashboard.css";
import "./analytics.css";

const money = value => new Intl.NumberFormat("es-CL", { style: "currency", currency: "CLP" }).format(value);
export default function Reports() {
  const { instance, accounts } = useMsal();
  const account = accounts[0];
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    let active = true;
    if (!account) return;
    setLoading(true); setError("");
    Promise.all(["resumen", "estados", "lead-time", "top-productos", "ventas-por-hora"]
      .map(metric => getAnalyticsFromBff(instance, account, `report/${metric}`)))
      .then(([resumen, estados, lead, productos, horas]) => {
        if (active) setData({ resumen, estados, lead, productos, horas });
      }).catch(e => { if (active) setError(e.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [instance, account, revision]);
  return <div className="dashboard-container">
    <header className="dashboard-header"><h1>Reportes</h1><Link className="logout-btn" to="/dashboard">Volver</Link></header>
    <main className="dashboard-content analytics">
      <p>Ventas de pedidos entregados. Los datos se actualizan después de procesar cada evento.</p>
      <button disabled={loading} onClick={() => setRevision(n => n + 1)}>Actualizar</button>
      {loading ? <p role="status">Cargando reportes…</p> : error ? <p role="alert">{error}</p> : data && <>
        <section className="modules-grid">
          <article className="module-card"><h2>Ventas totales</h2><p>{money(data.resumen.ventasTotales)}</p></article>
          <article className="module-card"><h2>Pedidos</h2><p>{data.resumen.cantidadPedidos} registrados · {data.resumen.pedidosEntregados} entregados</p></article>
          <article className="module-card"><h2>Tiempo promedio de entrega</h2><p>{data.lead.pedidosConMedicion ? `${(data.lead.promedioSegundos / 60).toFixed(1)} minutos` : "Sin entregas con medición"}</p></article>
        </section>
        <h2>Pedidos por estado</h2>
        {data.estados.length ? <div className="analytics-table"><table><thead><tr><th>Estado</th><th>Cantidad</th></tr></thead>
          <tbody>{data.estados.map(row => <tr key={row.estado}><td>{row.estado}</td><td>{row.cantidad}</td></tr>)}</tbody></table></div> : <p>Sin pedidos.</p>}
        <h2>Productos más vendidos</h2>
        {data.productos.length ? <div className="analytics-table"><table><thead><tr><th>Producto</th><th>Unidades</th><th>Ventas</th></tr></thead>
          <tbody>{data.productos.map(row => <tr key={row.productoId}><td>{row.nombre}</td><td>{row.cantidad}</td><td>{money(row.ventas)}</td></tr>)}</tbody></table></div> : <p>Sin ventas.</p>}
        <h2>Ventas por hora</h2>
        {data.horas.length ? <div className="analytics-table"><table><thead><tr><th>Hora de entrega (local)</th><th>Pedidos</th><th>Ventas</th></tr></thead>
          <tbody>{data.horas.map(row => <tr key={row.hora}><td>{new Date(row.hora).toLocaleString("es-CL")}</td><td>{row.pedidos}</td><td>{money(row.ventas)}</td></tr>)}</tbody></table></div> : <p>Sin ventas.</p>}
      </>}
    </main>
  </div>;
}
