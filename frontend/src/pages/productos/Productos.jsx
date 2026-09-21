import { useEffect, useState } from "react";
import { useMsal } from "@azure/msal-react";
import { useNavigate } from "react-router-dom";

import {
  getProductosFromBff,
  crearProductoFromBff,
  actualizarProductoFromBff,
  eliminarProductoFromBff,
} from "../../services/apiService";

import "../../styles/productos/productos.css";

function Productos() {
  const { instance, accounts } = useMsal();
  const navigate = useNavigate();

const [productos, setProductos] = useState([]);
const [cargando, setCargando] = useState(true);
const [error, setError] = useState("");
const [mensaje, setMensaje] = useState("");
const [productoEditando, setProductoEditando] = useState(null);

  const [formulario, setFormulario] = useState({
    nombre: "",
    descripcion: "",
    precio: "",
    stock: "",
  });

  const cargarProductos = async () => {
    try {
      setCargando(true);
      setError("");

      const productosObtenidos = await getProductosFromBff(
        instance,
        accounts[0]
      );

      setProductos(productosObtenidos);
    } catch (error) {
      console.error("Error al cargar productos:", error);
      setError("No fue posible cargar los productos.");
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    if (accounts.length > 0) {
      cargarProductos();
    }
  }, [instance, accounts]);

  const manejarCambio = (event) => {
    const { name, value } = event.target;

    setFormulario({
      ...formulario,
      [name]: value,
    });
  };

const manejarSubmit = async (event) => {
  event.preventDefault();

  try {
    setError("");
    setMensaje("");

    const producto = {
      nombre: formulario.nombre,
      descripcion: formulario.descripcion,
      precio: Number(formulario.precio),
      stock: Number(formulario.stock),
    };

    if (productoEditando) {
      await actualizarProductoFromBff(
        instance,
        accounts[0],
        productoEditando.id,
        producto
      );

      setMensaje("Producto actualizado correctamente.");
      setProductoEditando(null);
    } else {
      await crearProductoFromBff(
        instance,
        accounts[0],
        producto
      );

      setMensaje("Producto creado correctamente.");
    }

    setFormulario({
      nombre: "",
      descripcion: "",
      precio: "",
      stock: "",
    });

    await cargarProductos();
  } catch (error) {
    console.error("Error al guardar producto:", error);
    setError("No fue posible guardar el producto.");
  }
};
const editarProducto = (producto) => {
  setProductoEditando(producto);

  setFormulario({
    nombre: producto.nombre,
    descripcion: producto.descripcion || "",
    precio: producto.precio,
    stock: producto.stock,
  });

  setMensaje("");
  setError("");

  window.scrollTo({
    top: 0,
    behavior: "smooth",
  });
};
const cancelarEdicion = () => {
  setProductoEditando(null);

  setFormulario({
    nombre: "",
    descripcion: "",
    precio: "",
    stock: "",
  });

  setMensaje("");
  setError("");
};
const eliminarProducto = async (producto) => {
  const confirmar = window.confirm(
    `¿Deseas eliminar el producto "${producto.nombre}"?`
  );

  if (!confirmar) {
    return;
  }

  try {
    setError("");
    setMensaje("");

    await eliminarProductoFromBff(
      instance,
      accounts[0],
      producto.id
    );

    setMensaje("Producto eliminado correctamente.");

    if (productoEditando?.id === producto.id) {
      cancelarEdicion();
    }

    await cargarProductos();
  } catch (error) {
    console.error("Error al eliminar producto:", error);
    setError("No fue posible eliminar el producto.");
  }
};

  return (
    <div className="productos-container">
      <header className="productos-header">
        <div>
          <h1>Pedidos360</h1>
          <p>Gestión de productos</p>
        </div>

        <button
          className="volver-btn"
          onClick={() => navigate("/dashboard")}
        >
          ← Volver al dashboard
        </button>
      </header>

      <main className="productos-content">
        <section className="productos-title-section">
          <div>
            <span className="productos-label">Catálogo</span>
            <h2>Productos</h2>
            <p>
              Administra los productos disponibles, sus precios y stock.
            </p>
          </div>

          <div className="productos-counter">
            <span>{productos.length}</span>
            <small>productos</small>
          </div>
        </section>

        <section className="producto-card formulario-card">
          <div className="section-heading">
            <div>
              <h3>
              {productoEditando ? "Editar producto" : "Agregar producto"}
            </h3>

            <p>
              {productoEditando
                ? "Modifica los datos del producto seleccionado."
                : "Registra un nuevo producto en el catálogo."}
            </p>
            </div>

            <span className="section-icon">📦</span>
          </div>

          <form
            className="producto-form"
            onSubmit={manejarSubmit}
          >
            <div className="form-group">
              <label>Nombre</label>

              <input
                type="text"
                name="nombre"
                placeholder="Ej: Teclado mecánico"
                value={formulario.nombre}
                onChange={manejarCambio}
                required
              />
            </div>

            <div className="form-group">
              <label>Descripción</label>

              <input
                type="text"
                name="descripcion"
                placeholder="Descripción del producto"
                value={formulario.descripcion}
                onChange={manejarCambio}
              />
            </div>

            <div className="form-group">
              <label>Precio</label>

              <input
                type="number"
                name="precio"
                min="0"
                step="0.01"
                placeholder="29990"
                value={formulario.precio}
                onChange={manejarCambio}
                required
              />
            </div>

            <div className="form-group">
              <label>Stock</label>

              <input
                type="number"
                name="stock"
                min="0"
                placeholder="10"
                value={formulario.stock}
                onChange={manejarCambio}
                required
              />
            </div>

            <div className="form-actions">
              <button
                className="crear-producto-btn"
                type="submit"
              >
                {productoEditando
                  ? "Guardar cambios"
                  : "+ Crear producto"}
              </button>

              {productoEditando && (
                <button
                  type="button"
                  className="cancelar-edicion-btn"
                  onClick={cancelarEdicion}
                >
                  Cancelar
                </button>
              )}
            </div>
          </form>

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
        </section>

        <section className="producto-card">
          <div className="section-heading">
            <div>
              <h3>Productos registrados</h3>
              <p>
                Productos actualmente disponibles en el sistema.
              </p>
            </div>

            <span className="section-icon">📋</span>
          </div>

          {cargando && (
            <div className="estado-productos">
              Cargando productos...
            </div>
          )}

          {!cargando && productos.length === 0 && (
            <div className="empty-state">
              <div className="empty-icon">📦</div>
              <h4>No hay productos registrados</h4>
              <p>
                Agrega tu primer producto utilizando el formulario superior.
              </p>
            </div>
          )}

          {!cargando && productos.length > 0 && (
            <div className="tabla-container">
              <table className="productos-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Producto</th>
                    <th>Descripción</th>
                    <th>Precio</th>
                    <th>Stock</th>
                    <th>Acciones</th>
                  </tr>
                </thead>

                <tbody>
                  {productos.map((producto) => (
                    <tr key={producto.id}>
  <td>
    <span className="id-badge">
      #{producto.id}
    </span>
  </td>

  <td className="producto-nombre">
    {producto.nombre}
  </td>

  <td>
    {producto.descripcion || "Sin descripción"}
  </td>

  <td className="producto-precio">
    ${Number(producto.precio).toLocaleString("es-CL")}
  </td>

  <td>
    <span
      className={
        producto.stock > 0
          ? "stock-badge stock-disponible"
          : "stock-badge stock-agotado"
      }
    >
      {producto.stock}
    </span>
  </td>

  <td>
    <div className="acciones-producto">
      <button
        className="editar-btn"
        onClick={() => editarProducto(producto)}
      >
        Editar
      </button>

      <button
        className="eliminar-btn"
        onClick={() => eliminarProducto(producto)}
      >
        Eliminar
      </button>
    </div>
  </td>
</tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </main>
    </div>
  );
}

export default Productos;