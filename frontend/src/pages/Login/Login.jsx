import { useMsal } from "@azure/msal-react";
import { loginRequest } from "../../auth/msalConfig";
import "../../styles/login/login.css";

function Login() {
  const { instance } = useMsal();

  const handleLogin = async () => {
    try {
      await instance.loginRedirect(loginRequest);
    } catch (error) {
      console.error("Error al iniciar sesión:", error);
    }
  };

  return (
    <div className="login-container">
      <div className="login-card">
        <h1>Pedidos360</h1>
        <p>Inicia sesión para continuar</p>

        <button className="login-button" onClick={handleLogin}>
          Iniciar sesión con Microsoft
        </button>
      </div>
    </div>
  );
}

export default Login;