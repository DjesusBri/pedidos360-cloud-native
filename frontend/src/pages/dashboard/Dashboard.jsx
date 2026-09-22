import { useState } from "react";
import { useMsal } from "@azure/msal-react";
import { useNavigate } from "react-router-dom";

import { loginRequest } from "../../auth/msalConfig";
import { decodeJwt } from "../../services/tokenService";
import { getAuthInfoFromBff } from "../../services/apiService";

import "../../styles/dashboard/dashboard.css";

function Dashboard() {
  const { instance, accounts } = useMsal();
  const navigate = useNavigate();

  const user = accounts[0];

  const [securityDetail, setSecurityDetail] = useState(null);
  const [tokenClaims, setTokenClaims] = useState(null);
  const [securityError, setSecurityError] = useState("");
  const [authInfo, setAuthInfo] = useState(null);

  const handleLogout = async () => {
    try {
      await instance.logoutRedirect();
    } catch (error) {
      console.error("Error al cerrar sesión:", error);
    }
  };

  const getTokenClaims = async () => {
    try {
      setSecurityError("");

      const response = await instance.acquireTokenSilent({
        ...loginRequest,
        account: user,
      });

      const claims = decodeJwt(response.accessToken);

      setTokenClaims(claims);

      return claims;
    } catch (error) {
      console.error("Error obteniendo token:", error);

      setSecurityError(
        "No fue posible obtener el Access Token."
      );

      return null;
    }
  };

  const getAuthInfo = async () => {
    try {
      setSecurityError("");

      const info = await getAuthInfoFromBff(
        instance,
        user
      );

      setAuthInfo(info);

      return info;
    } catch (error) {
      console.error(
        "Error obteniendo información de autorización:",
        error
      );

      setSecurityError(
        "No fue posible obtener los roles desde el BFF."
      );

      return null;
    }
  };

  const handleSecurityDetail = async (detail) => {
    setSecurityDetail(detail);
    setSecurityError("");

    if (detail === "jwt" || detail === "scopes") {
      await getTokenClaims();
    }

    if (detail === "roles") {
      await getAuthInfo();
    }
  };

  const formatExpiration = (exp) => {
    if (!exp) {
      return "No disponible";
    }

    return new Date(
      exp * 1000
    ).toLocaleString("es-CL");
  };

  return (
    <div className="dashboard-container">
      <header className="dashboard-header">
        <div>
          <h1>Pedidos360</h1>
          <p>Plataforma de gestión de pedidos</p>
        </div>

        <button
          className="logout-btn"
          onClick={handleLogout}
        >
          Cerrar sesión
        </button>
      </header>

      <main className="dashboard-content">
        <section className="welcome-section">
          <span className="welcome-label">
            Bienvenido
          </span>

          <h2>
            {user?.name || "Usuario"}
          </h2>

          <p>
            {user?.username}
          </p>
        </section>

        <section className="modules-grid">
          <article className="module-card">
            <div className="module-icon">
              📦
            </div>

            <h3>Productos</h3>

            <p>
              Consulta y administra los productos
              disponibles en Pedidos360.
            </p>

            <button
              onClick={() =>
                navigate("/productos")
              }
            >
              Ir a productos
            </button>
          </article>

          <article className="module-card">
            <div className="module-icon">
              🧾
            </div>

            <h3>Pedidos</h3>

            <p>
              Revisa y administra los pedidos
              registrados en la plataforma.
            </p>

            <button
              onClick={() =>
                navigate("/pedidos")
              }
            >
              Ir a pedidos
            </button>
          </article>
        </section>

        <section className="security-section">
          <h3>Estado de seguridad</h3>

          <div className="security-grid">
            <button
              className="security-item security-button"
              onClick={() =>
                handleSecurityDetail("entra")
              }
            >
              ✓ Microsoft Entra ID
            </button>

            <button
              className="security-item security-button"
              onClick={() =>
                handleSecurityDetail("session")
              }
            >
              ✓ Sesión autenticada
            </button>

            <button
              className="security-item security-button"
              onClick={() =>
                handleSecurityDetail("jwt")
              }
            >
              ✓ JWT
            </button>

            <button
              className="security-item security-button"
              onClick={() =>
                handleSecurityDetail("scopes")
              }
            >
              ✓ Scopes protegidos
            </button>

            <button
              className="security-item security-button"
              onClick={() =>
                handleSecurityDetail("roles")
              }
            >
              ✓ Roles de usuario
            </button>
          </div>

          {securityError && (
            <div className="security-detail security-error">
              {securityError}
            </div>
          )}

          {securityDetail === "entra" && (
            <div className="security-detail">
              <h4>Microsoft Entra ID</h4>

              <p>
                Pedidos360 utiliza Microsoft Entra ID
                como proveedor de identidad mediante
                MSAL.
              </p>

              <p>
                <strong>
                  Cuenta autenticada:
                </strong>{" "}
                {user?.username}
              </p>

              <p>
                <strong>
                  Tenant ID:
                </strong>{" "}
                {user?.tenantId ||
                  "No disponible"}
              </p>
            </div>
          )}

          {securityDetail === "session" && (
            <div className="security-detail">
              <h4>Sesión autenticada</h4>

              <p>
                <strong>Nombre:</strong>{" "}
                {user?.name ||
                  "No disponible"}
              </p>

              <p>
                <strong>Cuenta:</strong>{" "}
                {user?.username ||
                  "No disponible"}
              </p>

              <p>
                <strong>Estado:</strong>{" "}
                Autenticado
              </p>
            </div>
          )}

          {securityDetail === "jwt" &&
            tokenClaims && (
              <div className="security-detail">
                <h4>
                  JWT / Access Token
                </h4>

                <p>
                  <strong>Issuer:</strong>{" "}
                  {tokenClaims.iss ||
                    "No disponible"}
                </p>

                <p>
                  <strong>Audience:</strong>{" "}
                  {Array.isArray(
                    tokenClaims.aud
                  )
                    ? tokenClaims.aud.join(", ")
                    : tokenClaims.aud ||
                      "No disponible"}
                </p>

                <p>
                  <strong>
                    Expiración:
                  </strong>{" "}
                  {formatExpiration(
                    tokenClaims.exp
                  )}
                </p>

                <p>
                  <strong>Subject:</strong>{" "}
                  {tokenClaims.sub ||
                    "No disponible"}
                </p>

                <p className="security-note">
                  El token es enviado al BFF
                  mediante el header
                  Authorization: Bearer.
                </p>
              </div>
            )}

          {securityDetail === "scopes" &&
            tokenClaims && (
              <div className="security-detail">
                <h4>
                  Scopes del Access Token
                </h4>

                {tokenClaims.scp ? (
                  <div className="scope-list">
                    {tokenClaims.scp
                      .split(" ")
                      .filter(Boolean)
                      .map((scope) => (
                        <span
                          className="scope-badge"
                          key={scope}
                        >
                          {scope}
                        </span>
                      ))}
                  </div>
                ) : (
                  <p>
                    No se encontraron scopes
                    en el token.
                  </p>
                )}
              </div>
            )}

          {securityDetail === "roles" &&
            authInfo && (
              <div className="security-detail">
                <h4>
                  Roles y permisos del usuario
                </h4>

                <p>
                  <strong>Nombre:</strong>{" "}
                  {authInfo.nombre ||
                    "No disponible"}
                </p>

                <p>
                  <strong>Usuario:</strong>{" "}
                  {authInfo.usuario ||
                    "No disponible"}
                </p>

                <p>
                  <strong>
                    Roles recibidos desde
                    Microsoft Entra ID:
                  </strong>
                </p>

                {authInfo.roles &&
                authInfo.roles.length > 0 ? (
                  <div className="scope-list">
                    {authInfo.roles.map(
                      (rol) => (
                        <span
                          className="scope-badge"
                          key={rol}
                        >
                          {rol}
                        </span>
                      )
                    )}
                  </div>
                ) : (
                  <p>
                    No hay roles asignados
                    a este usuario.
                  </p>
                )}

                <p>
                  <strong>
                    Permisos reconocidos por
                    Spring Security:
                  </strong>
                </p>

                {authInfo.authorities &&
                authInfo.authorities.length >
                  0 ? (
                  <div className="scope-list">
                    {authInfo.authorities.map(
                      (authority) => (
                        <span
                          className="scope-badge"
                          key={authority}
                        >
                          {authority}
                        </span>
                      )
                    )}
                  </div>
                ) : (
                  <p>
                    No se encontraron permisos.
                  </p>
                )}

                <p>
                  <strong>
                    Tenant ID:
                  </strong>{" "}
                  {authInfo.tenantId ||
                    "No disponible"}
                </p>
              </div>
            )}
        </section>
      </main>
    </div>
  );
}

export default Dashboard;