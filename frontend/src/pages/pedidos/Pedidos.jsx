import { useNavigate } from "react-router-dom";
import "../../styles/pedidos/pedidos.css";

function Pedidos() {
  const navigate = useNavigate();

  return (
    <div className="module-page">
      <button onClick={() => navigate("/dashboard")}>
        ← Volver
      </button>

      <h1>Pedidos</h1>

      <p>Módulo de gestión de pedidos.</p>
    </div>
  );
}

export default Pedidos;