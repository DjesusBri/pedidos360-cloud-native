import { useMsal } from "@azure/msal-react";
import "../../styles/home/home.css";

function Home() {
  const { instance, accounts } = useMsal();

  const user = accounts[0];

  const handleLogout = () => {
    instance.logoutPopup();
  };

  return (
    <div className="home-container">
      <div className="home-card">
        <h1>Pedidos360</h1>

        <p>Sesión iniciada correctamente.</p>

        {user && (
          <div className="user-info">
            <p>
              <strong>Usuario:</strong> {user.name}
            </p>

            <p>
              <strong>Cuenta:</strong> {user.username}
            </p>
          </div>
        )}

        <button className="logout-button" onClick={handleLogout}>
          Cerrar sesión
        </button>
      </div>
    </div>
  );
}

export default Home;