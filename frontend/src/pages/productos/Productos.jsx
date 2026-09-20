import { useNavigate } from "react-router-dom";
import "../../styles/productos/productos.css";

function Productos() {
  const navigate = useNavigate();

  return (
    <div className="module-page">
      <button onClick={() => navigate("/dashboard")}>
        ← Volver
      </button>

      <h1>Productos</h1>

      <p>Módulo de gestión de productos.</p>
    </div>
  );
}

export default Productos;