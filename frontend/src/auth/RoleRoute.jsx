import { Navigate } from "react-router-dom";

import { useAuthorization } from "./useAuthorization";

function RoleRoute({
  allowedRoles,
  children,
}) {
  const {
    tieneRol,
    cargandoRol,
  } = useAuthorization();

  if (cargandoRol) {
    return (
      <div
        style={{
          padding: "3rem",
          textAlign: "center",
          fontFamily: "Arial, sans-serif",
        }}
      >
        Verificando permisos...
      </div>
    );
  }

  const autorizado =
    allowedRoles.some((rol) =>
      tieneRol(rol)
    );

  if (!autorizado) {
    return (
      <Navigate
        to="/dashboard"
        replace
      />
    );
  }

  return children;
}

export default RoleRoute;