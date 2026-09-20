import { loginRequest } from "../auth/msalConfig";

const API_URL = "http://localhost:8080";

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