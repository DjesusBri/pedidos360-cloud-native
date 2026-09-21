import { useEffect, useState } from "react";
import { useMsal } from "@azure/msal-react";
import { useNavigate } from "react-router-dom";

import {
  getPedidosFromBff,
  crearPedidoFromBff,
  actualizarPedidoFromBff,
} from "../../services/apiService";

import "../../styles/pedidos/pedidos.css";

function Pedidos() {
  const { instance, accounts } = useMsal();
  const navigate = useNavigate();

  const [pedidos, setPedidos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [mensaje, setMensaje] = useState("");
  const [pedidoSeleccionado, setPedidoSeleccionado] =
    useState(null);

  const [total, setTotal] = useState("");

  const cargarPedidos = async () => {
    try {
      setCargando(true);
      setError("");

      const datos = await getPedidosFromBff(
        instance,
        accounts[0]
      );

      setPedidos(datos);
    } catch (error) {
      console.error("Error al cargar pedidos:", error);
      setError("No fue posible cargar los pedidos.");
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    if (accounts.length > 0) {
      cargarPedidos();
    }
  }, [instance, accounts]);

  const obtenerFechaLocal = () => {
    const ahora = new Date();

    const local = new Date(
      ahora.getTime() - ahora.getTimezoneOffset() * 60000
    );

    return local.toISOString().slice(0, 19);
  };

  const crearPedido = async (event) => {
    event.preventDefault();

    try {
      setError("");
      setMensaje("");

      const nuevoPedido = {
        fecha: obtenerFechaLocal(),
        estado: "CREADO",
        total: Number(total),
        usuario:
          accounts[0]?.username ||
          accounts[0]?.name ||
          "usuario",
      };

      await crearPedidoFromBff(
        instance,
        accounts[0],
        nuevoPedido
      );

      setTotal("");
      setMensaje("Pedido creado correctamente.");

      await cargarPedidos();
    } catch (error) {
      console.error("Error al crear pedido:", error);
      setError("No fue posible crear el pedido.");
    }
  };

  const obtenerSiguienteEstado = (estado) => {
    const transiciones = {
      CREADO: "ACEPTADO",
      ACEPTADO: "EN_PREPARACIÓN",
      EN_PREPARACIÓN: "DESPACHADO",
      DESPACHADO: "ENTREGADO",
    };

    return transiciones[estado] || null;
  };

  const cambiarEstado = async (pedido, nuevoEstado) => {
    try {
      setError("");
      setMensaje("");

      const pedidoActualizado = {
        fecha: pedido.fecha,
        estado: nuevoEstado,
        total: pedido.total,
        usuario: pedido.usuario,
      };

      await actualizarPedidoFromBff(
        instance,
        accounts[0],
        pedido.id,
        pedidoActualizado
      );

      setMensaje(
        `Pedido #${pedido.id} actualizado a ${nuevoEstado}.`
      );

      if (pedidoSeleccionado?.id === pedido.id) {
        setPedidoSeleccionado({
          ...pedido,
          estado: nuevoEstado,
        });
      }

      await cargarPedidos();
    } catch (error) {
      console.error("Error al cambiar estado:", error);
      setError("No fue posible cambiar el estado del pedido.");
    }
  };

  const formatearFecha = (fecha) => {
    if (!fecha) return "-";

    return new Date(fecha).toLocaleString("es-CL");
  };

  return (
    <div className="pedidos-container">
      <header className="pedidos-header">
        <div>
          <h1>Pedidos360</h1>
          <p>Gestión de pedidos</p>
        </div>

        <button
          className="volver-btn"
          onClick={() => navigate("/dashboard")}
        >
          ← Volver al dashboard
        </button>
      </header>

      <main className="pedidos-content">
        <section className="pedidos-title">
          <div>
            <span className="pedidos-label">
              Operaciones
            </span>

            <h2>Pedidos</h2>

            <p>
              Crea, consulta y administra el estado de los
              pedidos.
            </p>
          </div>

          <div className="pedidos-counter">
            <span>{pedidos.length}</span>
            <small>pedidos</small>
          </div>
        </section>

        <section className="pedido-card">
          <div className="section-heading">
            <div>
              <h3>Crear pedido</h3>
              <p>
                Registra un nuevo pedido con estado inicial
                CREADO.
              </p>
            </div>

            <span className="section-icon">🧾</span>
          </div>

          <form
            className="pedido-form"
            onSubmit={crearPedido}
          >
            <div className="form-group">
              <label>Usuario</label>

              <input
                type="text"
                value={
                  accounts[0]?.username ||
                  accounts[0]?.name ||
                  ""
                }
                disabled
              />
            </div>

            <div className="form-group">
              <label>Total</label>

              <input
                type="number"
                min="0"
                step="0.01"
                placeholder="Ej: 49990"
                value={total}
                onChange={(event) =>
                  setTotal(event.target.value)
                }
                required
              />
            </div>

            <button
              className="crear-pedido-btn"
              type="submit"
            >
              + Crear pedido
            </button>
          </form>

          <p className="nota-total">
            Por ahora el total se ingresa manualmente. En el
            siguiente paso lo calcularemos automáticamente
            según productos y cantidades.
          </p>
        </section>

        {mensaje && (
          <div className="mensaje-exito">
            ✓ {mensaje}
          </div>
        )}

        {error && (
          <div className="mensaje-error">
            ⚠ {error}
          </div>
        )}

        <section className="pedido-card">
          <div className="section-heading">
            <div>
              <h3>Pedidos registrados</h3>
              <p>
                Seguimiento de los pedidos almacenados en el
                sistema.
              </p>
            </div>

            <span className="section-icon">📋</span>
          </div>

          {cargando && (
            <div className="estado-pedidos">
              Cargando pedidos...
            </div>
          )}

          {!cargando && pedidos.length === 0 && (
            <div className="empty-state">
              <div className="empty-icon">🧾</div>
              <h4>No hay pedidos registrados</h4>
              <p>
                Crea el primer pedido utilizando el formulario.
              </p>
            </div>
          )}

          {!cargando && pedidos.length > 0 && (
            <div className="tabla-container">
              <table className="pedidos-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Fecha</th>
                    <th>Usuario</th>
                    <th>Total</th>
                    <th>Estado</th>
                    <th>Acciones</th>
                  </tr>
                </thead>

                <tbody>
                  {pedidos.map((pedido) => {
                    const siguiente =
                      obtenerSiguienteEstado(
                        pedido.estado
                      );

                    return (
                      <tr key={pedido.id}>
                        <td>
                          <span className="id-badge">
                            #{pedido.id}
                          </span>
                        </td>

                        <td>
                          {formatearFecha(pedido.fecha)}
                        </td>

                        <td>{pedido.usuario}</td>

                        <td className="pedido-total">
                          $
                          {Number(
                            pedido.total
                          ).toLocaleString("es-CL")}
                        </td>

                        <td>
                          <span
                            className={`estado-badge estado-${pedido.estado
                              .toLowerCase()
                              .replace("_", "-")}`}
                          >
                            {pedido.estado}
                          </span>
                        </td>

                        <td>
                          <div className="acciones-pedido">
                            <button
                              className="detalle-btn"
                              onClick={() =>
                                setPedidoSeleccionado(
                                  pedido
                                )
                              }
                            >
                              Ver detalle
                            </button>

                            {siguiente && (
                              <button
                                className="avanzar-btn"
                                onClick={() =>
                                  cambiarEstado(
                                    pedido,
                                    siguiente
                                  )
                                }
                              >
                                → {siguiente}
                              </button>
                            )}

                            {pedido.estado !==
                              "ENTREGADO" &&
                              pedido.estado !==
                                "CANCELADO" && (
                                <button
                                  className="cancelar-btn"
                                  onClick={() =>
                                    cambiarEstado(
                                      pedido,
                                      "CANCELADO"
                                    )
                                  }
                                >
                                  Cancelar
                                </button>
                              )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>

        {pedidoSeleccionado && (
          <section className="pedido-card detalle-card">
            <div className="section-heading">
              <div>
                <span className="pedidos-label">
                  Detalle
                </span>

                <h3>
                  Pedido #{pedidoSeleccionado.id}
                </h3>
              </div>

              <button
                className="cerrar-detalle-btn"
                onClick={() =>
                  setPedidoSeleccionado(null)
                }
              >
                ✕
              </button>
            </div>

            <div className="detalle-grid">
              <div>
                <span>Usuario</span>
                <strong>
                  {pedidoSeleccionado.usuario}
                </strong>
              </div>

              <div>
                <span>Fecha</span>
                <strong>
                  {formatearFecha(
                    pedidoSeleccionado.fecha
                  )}
                </strong>
              </div>

              <div>
                <span>Estado</span>
                <strong>
                  {pedidoSeleccionado.estado}
                </strong>
              </div>

              <div>
                <span>Total</span>
                <strong>
                  $
                  {Number(
                    pedidoSeleccionado.total
                  ).toLocaleString("es-CL")}
                </strong>
              </div>
            </div>
          </section>
        )}
      </main>
    </div>
  );
}

export default Pedidos;