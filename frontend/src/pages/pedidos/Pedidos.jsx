import { useEffect, useMemo, useState } from "react";
import { useMsal } from "@azure/msal-react";
import { useNavigate } from "react-router-dom";

import {
  getPedidosFromBff,
  getProductosFromBff,
  crearPedidoFromBff,
  actualizarPedidoFromBff,
} from "../../services/apiService";

import "../../styles/pedidos/pedidos.css";

function Pedidos() {
  const { instance, accounts } = useMsal();
  const navigate = useNavigate();

  const [pedidos, setPedidos] = useState([]);
  const [productos, setProductos] = useState([]);

  const [itemsPedido, setItemsPedido] = useState([]);

  const [productoId, setProductoId] = useState("");
  const [cantidad, setCantidad] = useState(1);

  const [cargando, setCargando] = useState(true);

  const [error, setError] = useState("");
  const [mensaje, setMensaje] = useState("");

  const [pedidoSeleccionado, setPedidoSeleccionado] =
    useState(null);

  const usuario =
    accounts[0]?.username ||
    accounts[0]?.name ||
    "usuario";

  const cargarDatos = async () => {
    try {
      setCargando(true);
      setError("");

      const [pedidosObtenidos, productosObtenidos] =
        await Promise.all([
          getPedidosFromBff(instance, accounts[0]),
          getProductosFromBff(instance, accounts[0]),
        ]);

      setPedidos(pedidosObtenidos);
      setProductos(productosObtenidos);
    } catch (error) {
      console.error(error);

      setError(
        "No fue posible cargar los datos."
      );
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    if (accounts.length > 0) {
      cargarDatos();
    }
  }, [instance, accounts]);

  const productoSeleccionado =
    productos.find(
      (producto) =>
        producto.id === Number(productoId)
    );

  const totalPedido = useMemo(() => {
    return itemsPedido.reduce(
      (total, item) =>
        total +
        Number(item.precio) * item.cantidad,
      0
    );
  }, [itemsPedido]);

  const agregarProducto = () => {
    setError("");
    setMensaje("");

    if (!productoSeleccionado) {
      setError("Selecciona un producto.");
      return;
    }

    const cantidadNumero = Number(cantidad);

    if (
      !cantidadNumero ||
      cantidadNumero <= 0
    ) {
      setError(
        "La cantidad debe ser mayor a 0."
      );
      return;
    }

    const itemExistente =
      itemsPedido.find(
        (item) =>
          item.productoId ===
          productoSeleccionado.id
      );

    const cantidadActual =
      itemExistente?.cantidad || 0;

    const nuevaCantidad =
      cantidadActual + cantidadNumero;

    if (
      nuevaCantidad >
      productoSeleccionado.stock
    ) {
      setError(
        `Stock insuficiente. Disponible: ${productoSeleccionado.stock}`
      );

      return;
    }

    if (itemExistente) {
      setItemsPedido(
        itemsPedido.map((item) =>
          item.productoId ===
          productoSeleccionado.id
            ? {
                ...item,
                cantidad: nuevaCantidad,
              }
            : item
        )
      );
    } else {
      setItemsPedido([
        ...itemsPedido,
        {
          productoId:
            productoSeleccionado.id,

          nombre:
            productoSeleccionado.nombre,

          precio:
            productoSeleccionado.precio,

          stock:
            productoSeleccionado.stock,

          cantidad: cantidadNumero,
        },
      ]);
    }

    setProductoId("");
    setCantidad(1);
  };

  const eliminarItem = (productoId) => {
    setItemsPedido(
      itemsPedido.filter(
        (item) =>
          item.productoId !== productoId
      )
    );
  };

  const crearPedido = async () => {
    try {
      setError("");
      setMensaje("");

      if (itemsPedido.length === 0) {
        setError(
          "Debes agregar al menos un producto."
        );

        return;
      }

      const request = {
        usuario,

        items: itemsPedido.map((item) => ({
          productoId: item.productoId,
          cantidad: item.cantidad,
        })),
      };

      await crearPedidoFromBff(
        instance,
        accounts[0],
        request
      );

      setItemsPedido([]);

      setMensaje(
        "Pedido creado correctamente."
      );

      await cargarDatos();
    } catch (error) {
      console.error(
        "Error al crear pedido:",
        error
      );

      setError(
        "No fue posible crear el pedido."
      );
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

  const cambiarEstado = async (
    pedido,
    nuevoEstado
  ) => {
    try {
      setError("");
      setMensaje("");

      const pedidoActualizado = {
        fecha: pedido.fecha,
        estado: nuevoEstado,
        total: pedido.total,
        usuario: pedido.usuario,
      };

      const actualizado =
        await actualizarPedidoFromBff(
          instance,
          accounts[0],
          pedido.id,
          pedidoActualizado
        );

      setMensaje(
        `Pedido #${pedido.id} actualizado a ${nuevoEstado}.`
      );

      if (
        pedidoSeleccionado?.id ===
        pedido.id
      ) {
        setPedidoSeleccionado(actualizado);
      }

      await cargarDatos();
    } catch (error) {
      console.error(error);

      setError(
        "No fue posible cambiar el estado."
      );
    }
  };

  const formatearFecha = (fecha) => {
    if (!fecha) {
      return "-";
    }

    return new Date(
      fecha
    ).toLocaleString("es-CL");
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
          onClick={() =>
            navigate("/dashboard")
          }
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
              Selecciona productos y crea
              pedidos con total automático.
            </p>
          </div>

          <div className="pedidos-counter">
            <span>
              {pedidos.length}
            </span>

            <small>pedidos</small>
          </div>
        </section>

        <section className="pedido-card">
          <div className="section-heading">
            <div>
              <h3>Crear pedido</h3>

              <p>
                Agrega productos y cantidades
                al pedido.
              </p>
            </div>

            <span className="section-icon">
              🧾
            </span>
          </div>

          <div className="pedido-form">
            <div className="form-group">
              <label>Usuario</label>

              <input
                value={usuario}
                disabled
              />
            </div>

            <div className="form-group">
              <label>Producto</label>

              <select
                value={productoId}
                onChange={(event) =>
                  setProductoId(
                    event.target.value
                  )
                }
              >
                <option value="">
                  Selecciona un producto
                </option>

                {productos.map(
                  (producto) => (
                    <option
                      key={producto.id}
                      value={producto.id}
                      disabled={
                        producto.stock <= 0
                      }
                    >
                      {producto.nombre}
                      {" — $"}
                      {Number(
                        producto.precio
                      ).toLocaleString(
                        "es-CL"
                      )}
                      {" — Stock: "}
                      {producto.stock}
                    </option>
                  )
                )}
              </select>
            </div>

            <div className="form-group">
              <label>Cantidad</label>

              <input
                type="number"
                min="1"
                value={cantidad}
                onChange={(event) =>
                  setCantidad(
                    event.target.value
                  )
                }
              />
            </div>

            <button
              type="button"
              className="agregar-item-btn"
              onClick={agregarProducto}
            >
              + Agregar al pedido
            </button>
          </div>

          {productoSeleccionado && (
            <div className="producto-info-pedido">
              <span>
                Precio:
                <strong>
                  {" $"}
                  {Number(
                    productoSeleccionado.precio
                  ).toLocaleString(
                    "es-CL"
                  )}
                </strong>
              </span>

              <span>
                Stock disponible:
                <strong>
                  {" "}
                  {
                    productoSeleccionado.stock
                  }
                </strong>
              </span>
            </div>
          )}

          {itemsPedido.length > 0 && (
            <div className="resumen-pedido">
              <h4>
                Productos del pedido
              </h4>

              {itemsPedido.map(
                (item) => (
                  <div
                    className="item-pedido-row"
                    key={item.productoId}
                  >
                    <div>
                      <strong>
                        {item.nombre}
                      </strong>

                      <span>
                        {item.cantidad}
                        {" × $"}
                        {Number(
                          item.precio
                        ).toLocaleString(
                          "es-CL"
                        )}
                      </span>
                    </div>

                    <div className="item-pedido-right">
                      <strong>
                        $
                        {(
                          Number(
                            item.precio
                          ) *
                          item.cantidad
                        ).toLocaleString(
                          "es-CL"
                        )}
                      </strong>

                      <button
                        onClick={() =>
                          eliminarItem(
                            item.productoId
                          )
                        }
                      >
                        Quitar
                      </button>
                    </div>
                  </div>
                )
              )}

              <div className="pedido-total-final">
                <span>Total</span>

                <strong>
                  $
                  {totalPedido.toLocaleString(
                    "es-CL"
                  )}
                </strong>
              </div>

              <button
                className="crear-pedido-btn"
                onClick={crearPedido}
              >
                Crear pedido
              </button>
            </div>
          )}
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
              <h3>
                Pedidos registrados
              </h3>

              <p>
                Seguimiento de pedidos.
              </p>
            </div>

            <span className="section-icon">
              📋
            </span>
          </div>

          {cargando && (
            <p>
              Cargando pedidos...
            </p>
          )}

          {!cargando &&
            pedidos.length === 0 && (
              <div className="empty-state">
                No hay pedidos registrados.
              </div>
            )}

          {!cargando &&
            pedidos.length > 0 && (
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
                    {pedidos.map(
                      (pedido) => {
                        const siguiente =
                          obtenerSiguienteEstado(
                            pedido.estado
                          );

                        return (
                          <tr
                            key={
                              pedido.id
                            }
                          >
                            <td>
                              #{pedido.id}
                            </td>

                            <td>
                              {formatearFecha(
                                pedido.fecha
                              )}
                            </td>

                            <td>
                              {
                                pedido.usuario
                              }
                            </td>

                            <td>
                              $
                              {Number(
                                pedido.total
                              ).toLocaleString(
                                "es-CL"
                              )}
                            </td>

                            <td>
                              {
                                pedido.estado
                              }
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
                                    →{" "}
                                    {
                                      siguiente
                                    }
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
                      }
                    )}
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
                  Pedido #
                  {
                    pedidoSeleccionado.id
                  }
                </h3>
              </div>

              <button
                className="cerrar-detalle-btn"
                onClick={() =>
                  setPedidoSeleccionado(
                    null
                  )
                }
              >
                ✕
              </button>
            </div>

            <div className="detalle-grid">
              <div>
                <span>Usuario</span>
                <strong>
                  {
                    pedidoSeleccionado.usuario
                  }
                </strong>
              </div>

              <div>
                <span>Estado</span>
                <strong>
                  {
                    pedidoSeleccionado.estado
                  }
                </strong>
              </div>

              <div>
                <span>Total</span>
                <strong>
                  $
                  {Number(
                    pedidoSeleccionado.total
                  ).toLocaleString(
                    "es-CL"
                  )}
                </strong>
              </div>
            </div>

            <div className="detalle-productos">
              <h4>
                Productos
              </h4>

              {pedidoSeleccionado.items?.length >
              0 ? (
                pedidoSeleccionado.items.map(
                  (item) => (
                    <div
                      key={item.id}
                      className="detalle-item"
                    >
                      <span>
                        {
                          item.nombreProducto
                        }
                      </span>

                      <span>
                        {item.cantidad}
                        {" × $"}
                        {Number(
                          item.precioUnitario
                        ).toLocaleString(
                          "es-CL"
                        )}
                      </span>

                      <strong>
                        $
                        {Number(
                          item.subtotal
                        ).toLocaleString(
                          "es-CL"
                        )}
                      </strong>
                    </div>
                  )
                )
              ) : (
                <p>
                  Este pedido no tiene
                  productos asociados.
                </p>
              )}
            </div>
          </section>
        )}
      </main>
    </div>
  );
}

export default Pedidos;