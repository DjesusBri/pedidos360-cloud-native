import { useEffect, useMemo, useState } from "react";
import { useMsal } from "@azure/msal-react";
import { useNavigate } from "react-router-dom";

import { getProductosFromBff } from "../../services/apiService";

import "../../styles/catalogo/catalogo.css";

function Catalogo() {
  const { instance, accounts } = useMsal();
  const navigate = useNavigate();

  const [productos, setProductos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [busqueda, setBusqueda] = useState("");
  const [soloDisponibles, setSoloDisponibles] = useState(false);
  const [orden, setOrden] = useState("nombre");

  useEffect(() => {
    if (accounts.length === 0) {
      return;
    }

    let activo = true;

    const cargar = async () => {
      try {
        setCargando(true);
        setError("");

        const datos = await getProductosFromBff(instance, accounts[0]);

        if (activo) {
          setProductos(datos);
        }
      } catch (e) {
        console.error("Error al cargar el catálogo:", e);

        if (activo) {
          setError("No fue posible cargar el catálogo.");
        }
      } finally {
        if (activo) {
          setCargando(false);
        }
      }
    };

    cargar();

    return () => {
      activo = false;
    };
  }, [instance, accounts]);

  const productosVisibles = useMemo(() => {
    const texto = busqueda.trim().toLowerCase();

    const filtrados = productos.filter((p) => {
      const coincide =
        p.nombre?.toLowerCase().includes(texto) ||
        p.descripcion?.toLowerCase().includes(texto);

      const disponible = !soloDisponibles || p.stock > 0;

      return coincide && disponible;
    });

    return [...filtrados].sort((a, b) => {
      if (orden === "precio-asc") return a.precio - b.precio;
      if (orden === "precio-desc") return b.precio - a.precio;
      return a.nombre.localeCompare(b.nombre, "es");
    });
  }, [productos, busqueda, soloDisponibles, orden]);

  return (
    <div className="catalogo-container">
      <header className="catalogo-header">
        <div>
          <h1>Pedidos360</h1>
          <p>Catálogo de productos</p>
        </div>

        <button
          className="catalogo-volver-btn"
          onClick={() => navigate("/dashboard")}
        >
          ← Volver al dashboard
        </button>
      </header>

      <main className="catalogo-content">
        <section className="catalogo-titulo">
          <div>
            <span className="catalogo-label">Catálogo</span>
            <h2>Productos disponibles</h2>
            <p>Consulta los productos, sus precios y el stock disponible.</p>
          </div>

          <div className="catalogo-counter">
            <span>{productos.length}</span>
            <small>productos</small>
          </div>
        </section>

        <section className="catalogo-filtros">
          <input
            type="search"
            placeholder="Buscar por nombre o descripción..."
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
          />

          <select value={orden} onChange={(e) => setOrden(e.target.value)}>
            <option value="nombre">Ordenar: nombre (A-Z)</option>
            <option value="precio-asc">Ordenar: precio menor a mayor</option>
            <option value="precio-desc">Ordenar: precio mayor a menor</option>
          </select>

          <label className="catalogo-check">
            <input
              type="checkbox"
              checked={soloDisponibles}
              onChange={(e) => setSoloDisponibles(e.target.checked)}
            />
            Solo con stock
          </label>
        </section>

        {cargando && (
          <div className="catalogo-estado">Cargando catálogo...</div>
        )}

        {error && <div className="catalogo-estado catalogo-error">⚠ {error}</div>}

        {!cargando && !error && productosVisibles.length === 0 && (
          <div className="catalogo-estado">
            No se encontraron productos.
          </div>
        )}

        {!cargando && !error && productosVisibles.length > 0 && (
          <>
            <p className="catalogo-contador">
              {productosVisibles.length} de {productos.length} productos
            </p>

            <div className="catalogo-grid">
              {productosVisibles.map((producto) => (
                <article className="catalogo-card" key={producto.id}>
                  <div className="catalogo-card-imagen">📦</div>

                  <div className="catalogo-card-cuerpo">
                    <h3>{producto.nombre}</h3>

                    <p className="catalogo-card-descripcion">
                      {producto.descripcion || "Sin descripción"}
                    </p>

                    <div className="catalogo-card-pie">
                      <strong className="catalogo-card-precio">
                        ${Number(producto.precio).toLocaleString("es-CL")}
                      </strong>

                      <span
                        className={
                          producto.stock > 0
                            ? "catalogo-stock catalogo-stock-ok"
                            : "catalogo-stock catalogo-stock-agotado"
                        }
                      >
                        {producto.stock > 0
                          ? `${producto.stock} disponibles`
                          : "Agotado"}
                      </span>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          </>
        )}
      </main>
    </div>
  );
}

export default Catalogo;
