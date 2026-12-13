// Cálculos del Dashboard de reportes (ADMIN), a partir de la lista de GET /reportes/admin.
// Funciones puras: reciben los reportes y devuelven números listos para mostrar.

export const PERIODOS = [
  { id: '30d', texto: 'Últimos 30 días', dias: 30 },
  { id: '90d', texto: 'Últimos 90 días', dias: 90 },
  { id: '12m', texto: 'Últimos 12 meses', dias: 365 },
  { id: 'todo', texto: 'Todo', dias: null },
]

export const ESTADOS = [
  { id: 'PENDIENTE', texto: 'Pendiente' },
  { id: 'EN_PROCESO', texto: 'En proceso' },
  { id: 'VALIDADO', texto: 'Validado' },
  { id: 'OBSERVADO', texto: 'Observado' },
]

const MESES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic']

/** "2026-12-10" -> Date local (sin desfase por zona horaria). */
function aFecha(iso) {
  const [a, m, d] = String(iso).slice(0, 10).split('-').map(Number)
  return new Date(a, m - 1, d)
}

const kg = (r) => Number(r.pesoKg) || 0
const esValidado = (r) => r.estado === 'VALIDADO'

/** Reportes cuya fecha de entrega cae dentro del período elegido. */
export function filtrarPorPeriodo(reportes, idPeriodo, hoy = new Date()) {
  const periodo = PERIODOS.find(p => p.id === idPeriodo)
  if (!periodo || periodo.dias === null) return reportes
  const desde = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate() - periodo.dias + 1)
  return reportes.filter(r => aFecha(r.fechaEntrega) >= desde)
}

/** Cifras principales (tarjetas). */
export function resumen(reportes) {
  const porEstado = Object.fromEntries(ESTADOS.map(e => [e.id, 0]))
  let kgValidados = 0
  let puntos = 0
  for (const r of reportes) {
    porEstado[r.estado] = (porEstado[r.estado] ?? 0) + 1
    if (esValidado(r)) {
      kgValidados += kg(r)
      puntos += Number(r.puntosOtorgados) || 0
    }
  }
  const revisados = porEstado.VALIDADO + porEstado.OBSERVADO
  return {
    total: reportes.length,
    porEstado,
    porRevisar: porEstado.PENDIENTE + porEstado.EN_PROCESO,
    kgValidados,
    puntos,
    // % de los reportes ya revisados que se validaron (null si aún no se revisó ninguno)
    tasaValidacion: revisados === 0 ? null : (porEstado.VALIDADO / revisados) * 100,
    empresas: new Set(reportes.map(r => r.empresaRuc ?? r.empresaRazonSocial)).size,
  }
}

/** Suma de kg validados agrupada por un campo, de mayor a menor. */
function kgValidadosPor(reportes, clave, etiqueta, limite) {
  const grupos = new Map()
  for (const r of reportes) {
    if (!esValidado(r)) continue
    const id = r[clave] ?? '—'
    const g = grupos.get(id) ?? { id, nombre: r[etiqueta] ?? String(id), kg: 0, reportes: 0 }
    g.kg += kg(r)
    g.reportes += 1
    grupos.set(id, g)
  }
  const lista = [...grupos.values()].sort((a, b) => b.kg - a.kg || a.nombre.localeCompare(b.nombre))
  return limite ? lista.slice(0, limite) : lista
}

export const kgPorResiduo = (reportes) => kgValidadosPor(reportes, 'tipoResiduo', 'tipoResiduoEtiqueta')
export const topEmpresas = (reportes, limite = 5) => kgValidadosPor(reportes, 'empresaRuc', 'empresaRazonSocial', limite)
export const topReceptores = (reportes, limite = 5) => kgValidadosPor(reportes, 'receptorId', 'receptorRazonSocial', limite)

/** Cuántos meses mostrar en el gráfico mensual según el período. */
function mesesDelPeriodo(reportes, idPeriodo, hoy) {
  if (idPeriodo === '30d') return 2
  if (idPeriodo === '90d') return 3
  if (idPeriodo === '12m') return 12
  if (reportes.length === 0) return 6
  const primero = reportes.map(r => aFecha(r.fechaEntrega)).reduce((a, b) => (a < b ? a : b))
  const meses = (hoy.getFullYear() - primero.getFullYear()) * 12 + hoy.getMonth() - primero.getMonth() + 1
  return Math.min(Math.max(meses, 6), 24)
}

/**
 * Kg validados por mes de entrega (los últimos N meses hasta el actual, incluidos los meses en 0)
 * y una proyección simple del próximo mes: el promedio de los últimos 3 meses cerrados.
 */
export function kgPorMes(reportes, idPeriodo, hoy = new Date()) {
  const n = mesesDelPeriodo(reportes, idPeriodo, hoy)
  const meses = []
  for (let i = n - 1; i >= 0; i--) {
    const f = new Date(hoy.getFullYear(), hoy.getMonth() - i, 1)
    meses.push({
      clave: `${f.getFullYear()}-${f.getMonth()}`,
      texto: `${MESES[f.getMonth()]} ${String(f.getFullYear()).slice(2)}`,
      textoLargo: `${MESES[f.getMonth()]} ${f.getFullYear()}`,
      kg: 0,
      reportes: 0,
    })
  }
  const indice = new Map(meses.map(m => [m.clave, m]))
  for (const r of reportes) {
    if (!esValidado(r)) continue
    const f = aFecha(r.fechaEntrega)
    const m = indice.get(`${f.getFullYear()}-${f.getMonth()}`)
    if (m) { m.kg += kg(r); m.reportes += 1 }
  }

  // Proyección: promedio de los 3 meses cerrados anteriores al actual (el mes en curso aún no termina)
  const todosLosMeses = new Map()
  for (const r of reportes) {
    if (!esValidado(r)) continue
    const f = aFecha(r.fechaEntrega)
    const clave = `${f.getFullYear()}-${f.getMonth()}`
    todosLosMeses.set(clave, (todosLosMeses.get(clave) ?? 0) + kg(r))
  }
  let suma = 0
  for (let i = 1; i <= 3; i++) {
    const f = new Date(hoy.getFullYear(), hoy.getMonth() - i, 1)
    suma += todosLosMeses.get(`${f.getFullYear()}-${f.getMonth()}`) ?? 0
  }
  const sig = new Date(hoy.getFullYear(), hoy.getMonth() + 1, 1)
  const proyeccion = {
    texto: `${MESES[sig.getMonth()]} ${String(sig.getFullYear()).slice(2)}`,
    textoLargo: `${MESES[sig.getMonth()]} ${sig.getFullYear()}`,
    kg: suma / 3,
  }
  return { meses, proyeccion }
}

/** 1234.5 -> "1,234.5" (formato peruano), sin decimales innecesarios. */
export function formatoKg(valor) {
  return new Intl.NumberFormat('es-PE', { maximumFractionDigits: valor >= 100 ? 0 : 1 }).format(valor)
}

/** Escala del eje: un máximo "redondo" (10, 20, 50, 100, 200, 500…) para que las marcas sean limpias. */
export function maximoRedondo(valor) {
  if (valor <= 0) return 10
  const potencia = 10 ** Math.floor(Math.log10(valor))
  for (const m of [1, 2, 2.5, 5, 10]) {
    if (m * potencia >= valor) return m * potencia
  }
  return 10 * potencia
}
