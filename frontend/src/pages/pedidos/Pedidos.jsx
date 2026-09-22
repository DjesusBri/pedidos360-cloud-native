import {
  useEffect,
  useMemo,
  useState,
} from "react";

import { useMsal } from "@azure/msal-react";
import { useNavigate } from "react-router-dom";

import {
  getPedidosFromBff,
  getMisPedidosFromBff,
  getProductosFromBff,
  crearPedidoFromBff,
  actualizarPedidoFromBff,
} from "../../services/apiService";

import {
  useAuthorization,
} from "../../auth/useAuthorization";

import "../../styles/pedidos/pedidos.css";

function Pedidos() {
  const { instance, accounts } = useMsal();

  const navigate = useNavigate();

  const {
    tieneRol,
    cargandoRol,
  } = useAuthorization();

  const account = accounts[0];

  const esAdmin =
    tieneRol("ADMIN");

  const esOperador =
    tieneRol("OPERADOR");

  const esCliente =
    tieneRol("CLIENTE");

  const puedeGestionar =
    esAdmin || esOperador;

  const puedeCrear =
    esAdmin ||
    esOperador ||
    esCliente;

  const [pedidos, setPedidos] =
    useState([]);

  const [productos, setProductos] =
    useState([]);

  const [itemsPedido, setItemsPedido] =
    useState([]);

  const [productoId, setProductoId] =
    useState("");

  const [cantidad, setCantidad] =
    useState(1);

  const [cargando, setCargando] =
    useState(true);

  const [error, setError] =
    useState("");

  const [mensaje, setMensaje] =
    useState("");

  const [
    pedidoSeleccionado,
    setPedidoSeleccionado,
  ] = useState(null);

  const usuario =
    account?.username ||
    account?.name ||
    "Usuario";

  // =====================================================
  // CARGA DE DATOS
  // =====================================================

  const cargarDatos = async () => {
    try {
      setCargando(true);
      setError("");

      let pedidosObtenidos;

      /*
       * Cliente:
       * solamente sus pedidos.
       *
       * Admin / Operador:
       * todos los pedidos.
       */
      if (esCliente) {
        pedidosObtenidos =
          await getMisPedidosFromBff(
            instance,
            account
          );
      } else {
        pedidosObtenidos =
          await getPedidosFromBff(
            instance,
            account
          );
      }

      const productosObtenidos =
        await getProductosFromBff(
          instance,
          account
        );

      setPedidos(
        pedidosObtenidos
      );

      setProductos(
        productosObtenidos
      );
    } catch (error) {
      console.error(
        "Error cargando datos:",
        error
      );

      setError(
        "No fue posible cargar los datos."
      );
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    if (
      account &&
      !cargandoRol
    ) {
      cargarDatos();
    }
  }, [
    instance,
    account,
    cargandoRol,
    esAdmin,
    esOperador,
    esCliente,
  ]);

  // =====================================================
  // PRODUCTO SELECCIONADO
  // =====================================================

  const productoSeleccionado =
    productos.find(
      (producto) =>
        producto.id ===
        Number(productoId)
    );

  // =====================================================
  // TOTAL VISUAL
  // =====================================================

  const totalPedido =
    useMemo(() => {

      return itemsPedido.reduce(
        (total, item) => {

          return (
            total +
            Number(item.precio) *
              item.cantidad
          );
        },
        0
      );

    }, [itemsPedido]);

  // =====================================================
  // AGREGAR PRODUCTO AL PEDIDO
  // =====================================================

  const agregarProducto = () => {
    setError("");
    setMensaje("");

    if (!productoSeleccionado) {
      setError(
        "Selecciona un producto."
      );

      return;
    }

    const cantidadNumero =
      Number(cantidad);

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
      cantidadActual +
      cantidadNumero;

    if (
      nuevaCantidad >
      productoSeleccionado.stock
    ) {
      setError(
        `Stock insuficiente. Disponible: ${productoSeleccionado.stock}`
      );

      return;
    }

    /*
     * Si ya estaba agregado,
     * aumentamos su cantidad.
     */
    if (itemExistente) {

      setItemsPedido(
        itemsPedido.map(
          (item) =>

            item.productoId ===
            productoSeleccionado.id

              ? {
                  ...item,
                  cantidad:
                    nuevaCantidad,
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

          cantidad:
            cantidadNumero,
        },
      ]);
    }

    setProductoId("");
    setCantidad(1);
  };

  // =====================================================
  // QUITAR PRODUCTO
  // =====================================================

  const eliminarItem = (
    productoId
  ) => {

    setItemsPedido(
      itemsPedido.filter(
        (item) =>
          item.productoId !==
          productoId
      )
    );
  };

  // =====================================================
  // CREAR PEDIDO
  // =====================================================

  const crearPedido = async () => {
    try {
      setError("");
      setMensaje("");

      if (
        itemsPedido.length === 0
      ) {
        setError(
          "Debes agregar al menos un producto."
        );

        return;
      }

      /*
       * Ya NO mandamos usuario.
       *
       * El BFF lo obtiene directamente
       * desde el JWT.
       */
      const request = {

        items:
          itemsPedido.map(
            (item) => ({
              productoId:
                item.productoId,

              cantidad:
                item.cantidad,
            })
          ),
      };

      await crearPedidoFromBff(
        instance,
        account,
        request
      );

      setItemsPedido([]);

      setMensaje(
        "Pedido creado correctamente."
      );

      await cargarDatos();

    } catch (error) {

      console.error(
        "Error creando pedido:",
        error
      );

      setError(
        "No fue posible crear el pedido."
      );
    }
  };

  // =====================================================
  // ESTADOS
  // =====================================================

  const obtenerSiguienteEstado = (
    estado
  ) => {

    const transiciones = {

      CREADO:
        "ACEPTADO",

      ACEPTADO:
        "EN_PREPARACIÓN",

      EN_PREPARACIÓN:
        "DESPACHADO",

      DESPACHADO:
        "ENTREGADO",
    };

    return (
      transiciones[estado] ||
      null
    );
  };

  const cambiarEstado = async (
    pedido,
    nuevoEstado
  ) => {

    /*
     * Protección visual adicional.
     *
     * Backend igualmente lo valida.
     */
    if (!puedeGestionar) {
      return;
    }

    try {
      setError("");
      setMensaje("");

      const pedidoActualizado = {

        fecha:
          pedido.fecha,

        estado:
          nuevoEstado,

        total:
          pedido.total,

        usuario:
          pedido.usuario,
      };

      const actualizado =
        await actualizarPedidoFromBff(
          instance,
          account,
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
        setPedidoSeleccionado(
          actualizado
        );
      }

      await cargarDatos();

    } catch (error) {

      console.error(
        "Error cambiando estado:",
        error
      );

      setError(
        "No fue posible cambiar el estado del pedido."
      );
    }
  };

  // =====================================================
  // FECHA
  // =====================================================

  const formatearFecha = (
    fecha
  ) => {

    if (!fecha) {
      return "-";
    }

    return new Date(
      fecha
    ).toLocaleString(
      "es-CL"
    );
  };

  // =====================================================
  // CARGANDO ROL
  // =====================================================

  if (cargandoRol) {
    return (
      <div
        style={{
          padding: "3rem",
          textAlign: "center",
        }}
      >
        Verificando permisos...
      </div>
    );
  }

  // =====================================================
  // RENDER
  // =====================================================

  return (
    <div className="pedidos-container">

      <header className="pedidos-header">

        <div>
          <h1>
            Pedidos360
          </h1>

          <p>
            Gestión de pedidos
          </p>
        </div>

        <button
          className="volver-btn"
          onClick={() =>
            navigate(
              "/dashboard"
            )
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

            <h2>
              {esCliente
                ? "Mis pedidos"
                : "Pedidos"}
            </h2>

            <p>
              {esCliente
                ? "Crea pedidos y consulta el estado de tus compras."
                : "Consulta y administra los pedidos registrados."}
            </p>

          </div>

          <div className="pedidos-counter">

            <span>
              {pedidos.length}
            </span>

            <small>
              pedidos
            </small>

          </div>

        </section>

        {/* ============================================= */}
        {/* CREAR PEDIDO                                  */}
        {/* ============================================= */}

        {puedeCrear && (
          <section className="pedido-card">

            <div className="section-heading">

              <div>

                <h3>
                  Crear pedido
                </h3>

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

                <label>
                  Usuario
                </label>

                <input
                  value={usuario}
                  disabled
                />

              </div>

              <div className="form-group">

                <label>
                  Producto
                </label>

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
                        key={
                          producto.id
                        }
                        value={
                          producto.id
                        }
                        disabled={
                          producto.stock <=
                          0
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

                        {
                          producto.stock
                        }

                      </option>
                    )
                  )}

                </select>

              </div>

              <div className="form-group">

                <label>
                  Cantidad
                </label>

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
                onClick={
                  agregarProducto
                }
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

            {itemsPedido.length >
              0 && (

              <div className="resumen-pedido">

                <h4>
                  Productos del pedido
                </h4>

                {itemsPedido.map(
                  (item) => (

                    <div
                      className="item-pedido-row"
                      key={
                        item.productoId
                      }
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

                  <span>
                    Total
                  </span>

                  <strong>
                    $

                    {totalPedido.toLocaleString(
                      "es-CL"
                    )}
                  </strong>

                </div>

                <button
                  className="crear-pedido-btn"
                  onClick={
                    crearPedido
                  }
                >
                  Crear pedido
                </button>

              </div>
            )}

          </section>
        )}

        {/* ============================================= */}
        {/* MENSAJES                                      */}
        {/* ============================================= */}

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

        {/* ============================================= */}
        {/* LISTADO                                       */}
        {/* ============================================= */}

        <section className="pedido-card">

          <div className="section-heading">

            <div>

              <h3>
                {esCliente
                  ? "Mis pedidos"
                  : "Pedidos registrados"}
              </h3>

              <p>
                {esCliente
                  ? "Solo se muestran los pedidos asociados a tu cuenta."
                  : "Seguimiento de los pedidos registrados en el sistema."}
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
            pedidos.length ===
              0 && (

              <div className="empty-state">

                <div className="empty-icon">
                  🧾
                </div>

                <h4>
                  No hay pedidos registrados
                </h4>

                <p>
                  {esCliente
                    ? "Todavía no tienes pedidos."
                    : "No existen pedidos en el sistema."}
                </p>

              </div>
            )}

          {!cargando &&
            pedidos.length >
              0 && (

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
                              <span className="id-badge">
                                #
                                {
                                  pedido.id
                                }
                              </span>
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

                            <td className="pedido-total">

                              $

                              {Number(
                                pedido.total
                              ).toLocaleString(
                                "es-CL"
                              )}

                            </td>

                            <td>

                              <span
                                className={`estado-badge estado-${pedido.estado
                                  .toLowerCase()
                                  .replace(
                                    "_",
                                    "-"
                                  )}`}
                              >
                                {
                                  pedido.estado
                                }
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

                                {puedeGestionar &&
                                  siguiente && (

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

                                {puedeGestionar &&
                                  pedido.estado !==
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

        {/* ============================================= */}
        {/* DETALLE                                       */}
        {/* ============================================= */}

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

                <span>
                  Usuario
                </span>

                <strong>
                  {
                    pedidoSeleccionado.usuario
                  }
                </strong>

              </div>

              <div>

                <span>
                  Fecha
                </span>

                <strong>
                  {formatearFecha(
                    pedidoSeleccionado.fecha
                  )}
                </strong>

              </div>

              <div>

                <span>
                  Estado
                </span>

                <strong>
                  {
                    pedidoSeleccionado.estado
                  }
                </strong>

              </div>

              <div>

                <span>
                  Total
                </span>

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

              {pedidoSeleccionado.items
                ?.length > 0 ? (

                pedidoSeleccionado.items.map(
                  (item) => (

                    <div
                      key={
                        item.id
                      }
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