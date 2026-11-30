import { errorRespuesta } from "./httpError";
import { loginRequest } from "../auth/msalConfig";

const API_URL =
  import.meta.env.VITE_API_URL || "http://localhost:8080";

export async function getAnalyticsFromBff(instance, account, path) {
  const token = await instance.acquireTokenSilent({ ...loginRequest, account });
  const response = await fetch(`${API_URL}/api/bff/${path}`, {
    headers: { Authorization: `Bearer ${token.accessToken}` },
  });
  if (!response.ok) throw await errorRespuesta(response);
  return response.json();
}

export async function callPrivateEndpoint(instance, account) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/private/test`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
    },
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.text();
}

export async function callPedidosEndpoint(instance, account) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/pedidos/test`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
    },
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.text();
}

export async function callPedidosWriteEndpoint(instance, account) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/pedidos/test`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
      "Content-Type": "application/json",
    },
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.text();
}

export async function getProductosFromBff(instance, account) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/bff/productos`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
    },
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.json();
}

export async function crearProductoFromBff(instance, account, producto) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/bff/productos`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(producto),
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.json();
}
export async function actualizarProductoFromBff(
  instance,
  account,
  id,
  producto
) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/bff/productos/${id}`, {
    method: "PUT",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(producto),
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.json();
}

export async function eliminarProductoFromBff(
  instance,
  account,
  id
) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/bff/productos/${id}`, {
    method: "DELETE",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
    },
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return true;
}
export async function getPedidoByIdFromBff(
  instance,
  account,
  id
) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(
    `${API_URL}/api/bff/pedidos/${id}`,
    {
      method: "GET",
      headers: {
        Authorization: `Bearer ${tokenResponse.accessToken}`,
      },
    }
  );

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.json();
}

export async function crearPedidoFromBff(
  instance,
  account,
  pedido
) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(
    `${API_URL}/api/bff/pedidos`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${tokenResponse.accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(pedido),
    }
  );

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.json();
}

export async function actualizarPedidoFromBff(
  instance,
  account,
  id,
  pedido
) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(
    `${API_URL}/api/bff/pedidos/${id}`,
    {
      method: "PUT",
      headers: {
        Authorization: `Bearer ${tokenResponse.accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(pedido),
    }
  );

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.json();
}
export async function getPedidosFromBff(instance, account) {
  const tokenResponse = await instance.acquireTokenSilent({
    ...loginRequest,
    account,
  });

  const response = await fetch(`${API_URL}/api/bff/pedidos`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${tokenResponse.accessToken}`,
    },
  });

  if (!response.ok) {
    throw new Error(`Error HTTP ${response.status}`);
  }

  return response.json();
  
}

export async function getAuthInfoFromBff(
  instance,
  account
) {
  const tokenResponse =
    await instance.acquireTokenSilent({
      ...loginRequest,
      account,
    });

  const response = await fetch(
    `${API_URL}/api/bff/auth/me`,
    {
      method: "GET",
      headers: {
        Authorization:
          `Bearer ${tokenResponse.accessToken}`,
      },
    }
  );

  if (!response.ok) {
    throw new Error(
      `Error HTTP ${response.status}`
    );
  }

  return response.json();
}
export async function getMisPedidosFromBff(
  instance,
  account
) {
  const tokenResponse =
    await instance.acquireTokenSilent({
      ...loginRequest,
      account,
    });

  const response = await fetch(
    `${API_URL}/api/bff/pedidos/mios`,
    {
      method: "GET",
      headers: {
        Authorization:
          `Bearer ${tokenResponse.accessToken}`,
      },
    }
  );

  if (!response.ok) {
    throw new Error(
      `Error HTTP ${response.status}`
    );
  }

  return response.json();
}

export async function cambiarEstadoFromBff(instance, account, id, estado, eventId) {
  const token = await instance.acquireTokenSilent({ ...loginRequest, account });
  const response = await fetch(`${API_URL}/api/bff/pedidos/${id}/estado`, {
    method: "PUT",
    headers: { Authorization: `Bearer ${token.accessToken}`, "Content-Type": "application/json" },
    body: JSON.stringify({ estado, eventId }),
  });
  if (!response.ok) throw await errorRespuesta(response);
  return response.json();
}

export async function getNotificacionesFromBff(instance, account) {
  const token = await instance.acquireTokenSilent({ ...loginRequest, account });
  const response = await fetch(`${API_URL}/api/bff/notificaciones`, {
    headers: { Authorization: `Bearer ${token.accessToken}` },
  });
  if (!response.ok) throw await errorRespuesta(response);
  return response.json();
}
