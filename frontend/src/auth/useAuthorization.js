import { useCallback, useEffect, useMemo, useState } from "react";
import { useMsal } from "@azure/msal-react";

import { getAuthInfoFromBff } from "../services/apiService";

export function useAuthorization() {
  const { instance, accounts } = useMsal();

  const account = accounts[0];

  const [authInfo, setAuthInfo] = useState(null);
  const [cargandoRol, setCargandoRol] = useState(true);
  const [errorRol, setErrorRol] = useState("");

  const cargarAutorizacion = useCallback(async () => {
    if (!account) {
      setAuthInfo(null);
      setCargandoRol(false);
      return;
    }

    try {
      setCargandoRol(true);
      setErrorRol("");

      const info = await getAuthInfoFromBff(
        instance,
        account
      );

      setAuthInfo(info);
    } catch (error) {
      console.error(
        "Error obteniendo roles del usuario:",
        error
      );

      setAuthInfo(null);
      setErrorRol(
        "No fue posible obtener los roles del usuario."
      );
    } finally {
      setCargandoRol(false);
    }
  }, [instance, account]);

  useEffect(() => {
    cargarAutorizacion();
  }, [cargarAutorizacion]);

  const roles = useMemo(() => {
    return (authInfo?.roles || []).map((rol) =>
      rol.toUpperCase()
    );
  }, [authInfo]);

  const tieneRol = (...rolesPermitidos) => {
    return rolesPermitidos.some((rol) =>
      roles.includes(rol.toUpperCase())
    );
  };

  return {
    account,
    authInfo,
    roles,
    tieneRol,
    cargandoRol,
    errorRol,
    recargarRoles: cargarAutorizacion,
  };
}