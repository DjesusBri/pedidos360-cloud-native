export async function errorRespuesta(response) {
  const body = await response.json().catch(() => ({}));
  return new Error(body.message || body.detail || body.mensaje || `Error HTTP ${response.status}`);
}
