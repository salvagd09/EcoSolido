// Zona aproximada (rectángulo) que cubre el distrito de Carabayllo.
// Es un margen amplio: incluye la zona urbana y la parte rural del valle del Chillón.
// Debe coincidir con LimitesCarabayllo.java en el backend.
export const LIMITES_CARABAYLLO = {
  sur: -11.95,
  norte: -11.62,
  oeste: -77.13,
  este: -76.83,
};

// Formato que usa Leaflet: [[sur, oeste], [norte, este]]
export const LIMITES_LEAFLET = [
  [LIMITES_CARABAYLLO.sur, LIMITES_CARABAYLLO.oeste],
  [LIMITES_CARABAYLLO.norte, LIMITES_CARABAYLLO.este],
];

export const CENTRO_CARABAYLLO = { lat: -11.87, lng: -77.03 };

export const MENSAJE_FUERA_DE_CARABAYLLO =
  'La ubicación de su local debe estar dentro del distrito de Carabayllo.';

export function estaEnCarabayllo(lat, lng) {
  const la = Number(lat);
  const ln = Number(lng);
  if (!Number.isFinite(la) || !Number.isFinite(ln)) return false;
  const { sur, norte, oeste, este } = LIMITES_CARABAYLLO;
  return la >= sur && la <= norte && ln >= oeste && ln <= este;
}
