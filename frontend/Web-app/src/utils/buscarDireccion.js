import { LIMITES_CARABAYLLO, estaEnCarabayllo } from './limitesCarabayllo';

// Busca direcciones con Nominatim (OpenStreetMap), solo dentro de la zona de Carabayllo.
// Política de uso de Nominatim: máximo 1 búsqueda por segundo y nada de autocompletar,
// por eso solo se llama cuando el usuario pulsa "Buscar".
export async function buscarDireccion(texto) {
  const { sur, norte, oeste, este } = LIMITES_CARABAYLLO;
  const params = new URLSearchParams({
    format: 'jsonv2',
    q: texto,
    countrycodes: 'pe',
    viewbox: `${oeste},${norte},${este},${sur}`,
    bounded: '1',
    limit: '5',
    'accept-language': 'es',
  });
  const respuesta = await fetch(`https://nominatim.openstreetmap.org/search?${params}`);
  if (!respuesta.ok) throw new Error('El servicio de búsqueda no respondió');
  const datos = await respuesta.json();
  return datos
    .map((d) => ({ lat: parseFloat(d.lat), lng: parseFloat(d.lon), direccion: d.display_name }))
    .filter((d) => estaEnCarabayllo(d.lat, d.lng));
}
