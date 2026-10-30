import test from "node:test";
import assert from "node:assert/strict";
import { opcionesEstado, normalizarEstado } from "./estados.js";
import { errorRespuesta } from "../../services/httpError.js";

test("CREADO no permite despachar", () => {
  assert.deepEqual(opcionesEstado("CREADO"), ["CREADO", "ACEPTADO", "CANCELADO"]);
});
test("flujo completo y estados finales", () => {
  for (const [actual, siguiente] of [
    ["ACEPTADO", "EN_PREPARACION"], ["EN_PREPARACION", "DESPACHADO"], ["DESPACHADO", "ENTREGADO"],
  ]) assert.ok(opcionesEstado(actual).includes(siguiente));
  assert.deepEqual(opcionesEstado("ENTREGADO"), ["ENTREGADO"]);
  assert.deepEqual(opcionesEstado("CANCELADO"), ["CANCELADO"]);
});
test("compatibilidad con estado historico acentuado", () => {
  assert.equal(normalizarEstado("EN_PREPARACIÓN"), "EN_PREPARACION");
  assert.ok(opcionesEstado("EN_PREPARACIÓN").includes("DESPACHADO"));
});
test("preserva el mensaje de error del backend", async () => {
  const error = await errorRespuesta(new Response(JSON.stringify({message: "Stock insuficiente"}), {status: 409}));
  assert.equal(error.message, "Stock insuficiente");
});
