export function normalizarEstado(estado) {
  return estado === "EN_PREPARACIÓN" ? "EN_PREPARACION" : estado;
}

const siguientes = {
  CREADO: ["ACEPTADO", "CANCELADO"],
  ACEPTADO: ["EN_PREPARACION", "CANCELADO"],
  EN_PREPARACION: ["DESPACHADO", "CANCELADO"],
  DESPACHADO: ["ENTREGADO", "CANCELADO"],
  ENTREGADO: [],
  CANCELADO: [],
};

export function opcionesEstado(estado) {
  const actual = normalizarEstado(estado);
  return [actual, ...(siguientes[actual] || [])];
}
