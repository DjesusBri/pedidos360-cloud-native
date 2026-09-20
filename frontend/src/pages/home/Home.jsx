import { useState } from "react";
import { useMsal } from "@azure/msal-react";

import { loginRequest } from "../../auth/msalConfig";
import { decodeJwt } from "../../services/tokenService";

import "../../styles/home/home.css";

import {
  callPrivateEndpoint,
  callPedidosEndpoint,
  callPedidosWriteEndpoint,
  getProductosFromBff,
  getPedidosFromBff,
} from "../../services/apiService";

function Home() {
  const { instance, accounts } = useMsal();

  const [tokenClaims, setTokenClaims] = useState(null);
  const [apiMessage, setApiMessage] = useState("");

  const user = accounts[0];

  const handleLogout = async () => {
    try {
      await instance.logoutRedirect();
    } catch (error) {
      console.error("Error al cerrar sesión:", error);
    }
  };

  const handleGetToken = async () => {
    try {
      const response = await instance.acquireTokenSilent({
        ...loginRequest,
        account: user,
      });

      const claims = decodeJwt(response.accessToken);

      setTokenClaims(claims);

      console.log("Access Token:", response.accessToken);
      console.log("Claims:", claims);
    } catch (error) {
      console.error("Error obteniendo token:", error);
    }
  };

  const testPrivateEndpoint = async () => {
    try {
      const result = await callPrivateEndpoint(instance, user);
      setApiMessage(result);
    } catch (error) {
      console.error("Error endpoint privado:", error);
      setApiMessage("Error al consumir endpoint privado");
    }
  };

  const testPedidosEndpoint = async () => {
    try {
      const result = await callPedidosEndpoint(instance, user);
      setApiMessage(result);
    } catch (error) {
      console.error("Error pedidos.read:", error);
      setApiMessage("Error al consumir endpoint de pedidos");
    }
  };

  const testPedidosWriteEndpoint = async () => {
    try {
      const result = await callPedidosWriteEndpoint(instance, user);
      setApiMessage(result);
    } catch (error) {
      console.error("Error pedidos.write:", error);
      setApiMessage("Error al validar pedidos.write");
    }
  };

  const testProductosBff = async () => {
    try {
      const result = await getProductosFromBff(instance, user);
      setApiMessage(JSON.stringify(result, null, 2));
    } catch (error) {
      console.error(error);
      setApiMessage("Error al obtener productos desde el BFF");
    }
  };

  const testPedidosBff = async () => {
    try {
      const result = await getPedidosFromBff(instance, user);
      setApiMessage(JSON.stringify(result, null, 2));
    } catch (error) {
      console.error(error);
      setApiMessage("Error al obtener pedidos desde el BFF");
    }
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

        <button
          className="token-button"
          onClick={handleGetToken}
        >
          Obtener Access Token
        </button>

        {tokenClaims && (
          <div className="claims-container">
            <h2>Claims del token</h2>

            <p>
              <strong>Issuer:</strong> {tokenClaims.iss}
            </p>

            <p>
              <strong>Audience:</strong> {tokenClaims.aud}
            </p>

            <p>
              <strong>Expiración:</strong> {tokenClaims.exp}
            </p>

            <p>
              <strong>Scopes:</strong>{" "}
              {tokenClaims.scp || "Sin scopes"}
            </p>
          </div>
        )}

        <button
          className="token-button"
          onClick={testPrivateEndpoint}
        >
          Probar endpoint privado
        </button>

        <button
          className="token-button"
          onClick={testPedidosEndpoint}
        >
          Probar scope pedidos.read
        </button>

        <button
          className="token-button"
          onClick={testPedidosWriteEndpoint}
        >
          Probar scope pedidos.write
        </button>

        {apiMessage && (
          <div className="claims-container">
            <strong>Respuesta del BFF:</strong>
            <p>{apiMessage}</p>
          </div>
        )}

        <button className="token-button" onClick={testProductosBff}>
          Obtener productos desde BFF
        </button>

        <button className="token-button" onClick={testPedidosBff}>
          Obtener pedidos desde BFF
        </button>

        <button
          className="logout-button"
          onClick={handleLogout}
        >
          Cerrar sesión
        </button>
      </div>
    </div>
  );
}

export default Home;