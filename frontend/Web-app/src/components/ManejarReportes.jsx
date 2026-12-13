import { useState, useEffect, useMemo } from 'react'
import './SeguimientoReportes.css'
import ChangeStateConfirmModal from './ChangeStateConfirmModal'
import { obtenerTodosLosReportes, cambiarEstadoReporte, verificarComprobanteConIA } from '../services/reportesApi'

// Flujo de revisión: PENDIENTE -> EN_PROCESO -> VALIDADO u OBSERVADO
const ESTADOS = {
  PENDIENTE: { etiqueta: 'Pendiente', clase: 'estado--pending' },
  EN_PROCESO: { etiqueta: 'En proceso', clase: 'estado--progress' },
  VALIDADO: { etiqueta: 'Validado', clase: 'estado--resolved' },
  OBSERVADO: { etiqueta: 'Observado', clase: 'estado--observado' }
}

const FILTROS = [
  { valor: 'TODOS', texto: 'Todos' },
  { valor: 'PENDIENTE', texto: 'Pendientes' },
  { valor: 'EN_PROCESO', texto: 'En proceso' },
  { valor: 'VALIDADO', texto: 'Validados' },
  { valor: 'OBSERVADO', texto: 'Observados' }
]

const TIPOS_COMPROBANTE = {
  BOLETA: 'Boleta',
  FACTURA: 'Factura',
  LIQUIDACION: 'Liquidación de compra'
}

const formatoKg = new Intl.NumberFormat('es-PE', { minimumFractionDigits: 0, maximumFractionDigits: 2 })
const kg = (valor) => `${formatoKg.format(Number(valor ?? 0))} kg`

// "2026-12-05" -> "05-12-2026" sin pasar por Date (evita el desfase de un día por zona horaria)
const formatearFecha = (fecha) => {
  if (!fecha) return ''
  const [anio, mes, dia] = fecha.slice(0, 10).split('-')
  return `${dia}-${mes}-${anio}`
}

// Resultado general de la verificación con IA
const RESULTADOS_IA = {
  COINCIDE: { icono: '✅', texto: 'Coincide con lo declarado', clase: 'verificacion-ia--ok' },
  REVISAR: { icono: '⚠️', texto: 'Hay datos que no coinciden', clase: 'verificacion-ia--revisar' },
  NO_ES_COMPROBANTE: { icono: '❌', texto: 'No parece un comprobante', clase: 'verificacion-ia--error' },
  ILEGIBLE: { icono: '❓', texto: 'No se pudo leer', clase: 'verificacion-ia--revisar' }
}

const ICONOS_CAMPO = { COINCIDE: '✅', NO_COINCIDE: '⚠️', NO_ENCONTRADO: '➖' }

function VerificacionIA({ verificacion }) {
  if (verificacion.cargando) {
    return <div className="verificacion-ia" role="status">🤖 Leyendo el comprobante con IA...</div>
  }
  if (verificacion.error) {
    return <div className="verificacion-ia verificacion-ia--error" role="alert">{verificacion.error}</div>
  }
  const { resultado, resumen, campos } = verificacion.datos
  const info = RESULTADOS_IA[resultado]
  return (
    <div className={`verificacion-ia ${info.clase}`}>
      <p className="verificacion-ia__titulo">{info.icono} IA: {info.texto}</p>
      <p className="verificacion-ia__resumen">{resumen}</p>
      {campos.length > 0 && (
        <ul className="verificacion-ia__lista">
          {campos.map(c => (
            <li key={c.campo} className={c.estado === 'NO_COINCIDE' ? 'verificacion-ia__dato--mal' : ''}>
              <span aria-hidden="true">{ICONOS_CAMPO[c.estado]}</span>{' '}
              <strong>{c.campo}:</strong>{' '}
              {c.estado === 'COINCIDE' && c.leido}
              {c.estado === 'NO_ENCONTRADO' && <span className="verificacion-ia__tenue">no se ve en la foto</span>}
              {c.estado === 'NO_COINCIDE' && <>foto dice {c.leido}, declaró {c.declarado}</>}
            </li>
          ))}
        </ul>
      )}
      <p className="verificacion-ia__aviso">La IA puede equivocarse: revise la foto antes de decidir.</p>
    </div>
  )
}

function EstadoBadge({ estado }) {
  const info = ESTADOS[estado] ?? { etiqueta: estado, clase: '' }
  return <span className={`incidencia-tarjeta__estado ${info.clase}`}>{info.etiqueta}</span>
}

export default function ManejarReportes() {
  const [reportes, setReportes] = useState([])
  const [cargando, setCargando] = useState(true)
  const [errorCarga, setErrorCarga] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('TODOS')
  const [busqueda, setBusqueda] = useState('')
  // { reporte, nuevoEstado } mientras el modal de confirmación está abierto
  const [cambio, setCambio] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [errorCambio, setErrorCambio] = useState('')
  const [mensaje, setMensaje] = useState('')
  // Verificaciones con IA por idReporte: { cargando } | { error } | { datos }
  const [verificaciones, setVerificaciones] = useState({})

  useEffect(() => {
    let cancelado = false
    obtenerTodosLosReportes()
      .then(lista => { if (!cancelado) setReportes(lista) })
      .catch(err => { if (!cancelado) setErrorCarga(err.message || 'No se pudieron cargar los reportes.') })
      .finally(() => { if (!cancelado) setCargando(false) })
    return () => { cancelado = true }
  }, [])

  const conteo = useMemo(() => {
    const c = { TODOS: reportes.length }
    reportes.forEach(r => { c[r.estado] = (c[r.estado] ?? 0) + 1 })
    return c
  }, [reportes])

  const reportesFiltrados = useMemo(() => {
    const texto = busqueda.trim().toLowerCase()
    return reportes.filter(r => {
      if (filtroEstado !== 'TODOS' && r.estado !== filtroEstado) return false
      if (!texto) return true
      return [
        r.empresaRazonSocial,
        r.empresaRuc,
        formatearFecha(r.fechaEntrega),
        r.tipoResiduoEtiqueta,
        r.receptorRazonSocial,
        r.comprobante
      ].some(c => (c ?? '').toLowerCase().includes(texto))
    })
  }, [reportes, filtroEstado, busqueda])

  async function verificarConIA(idReporte) {
    setVerificaciones(prev => ({ ...prev, [idReporte]: { cargando: true } }))
    try {
      const datos = await verificarComprobanteConIA(idReporte)
      setVerificaciones(prev => ({ ...prev, [idReporte]: { datos } }))
    } catch (err) {
      setVerificaciones(prev => ({
        ...prev,
        [idReporte]: { error: err.message || 'No se pudo verificar con IA. Revise la foto manualmente.' }
      }))
    }
  }

  function abrirCambio(reporte, nuevoEstado) {
    setErrorCambio('')
    setMensaje('')
    setCambio({ reporte, nuevoEstado })
  }

  async function confirmarCambio(motivo) {
    const { reporte, nuevoEstado } = cambio
    setEnviando(true)
    setErrorCambio('')
    try {
      const actualizado = await cambiarEstadoReporte(reporte.idReporte, nuevoEstado, motivo)
      setReportes(prev => prev.map(r => (r.idReporte === actualizado.idReporte ? actualizado : r)))
      setMensaje(`Reporte ${actualizado.comprobante} de ${actualizado.empresaRazonSocial}: ${ESTADOS[actualizado.estado].etiqueta}.`)
      setCambio(null)
    } catch (err) {
      setErrorCambio(err.message || 'No se pudo cambiar el estado.')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className="seguimiento">
      <h2 className="seguimiento__title">Gestión de Reportes</h2>

      {mensaje && <div className="gestion__mensaje" role="status">{mensaje}</div>}
      {errorCarga && <div className="gestion__mensaje gestion__mensaje--error" role="alert">{errorCarga}</div>}

      <div className="seguimiento__controls">
        <div className="seguimiento__search">
          <input
            type="text"
            placeholder="Buscar por empresa, RUC, fecha, residuo, receptor o comprobante..."
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
            className="seguimiento__search-input"
          />
        </div>

        <div className="seguimiento__filtros">
          {FILTROS.map(f => (
            <button
              key={f.valor}
              type="button"
              className={`seguimiento__filtro-btn ${filtroEstado === f.valor ? 'seguimiento__filtro-btn--active' : ''}`}
              onClick={() => setFiltroEstado(f.valor)}
            >
              {f.texto} ({conteo[f.valor] ?? 0})
            </button>
          ))}
        </div>
      </div>

      <div className="seguimiento__lista">
        {cargando ? (
          <div className="seguimiento__vacio"><p>Cargando reportes...</p></div>
        ) : reportesFiltrados.length === 0 ? (
          <div className="seguimiento__vacio">
            <p>No se encontraron reportes que coincidan con los filtros.</p>
          </div>
        ) : (
          <div className="seguimiento__tarjetas">
            {reportesFiltrados.map(reporte => (
              <div key={reporte.idReporte} className="incidencia-tarjeta">
                <div className="incidencia-tarjeta__header">
                  <h3 className="incidencia-tarjeta__titulo">
                    {reporte.tipoResiduoEtiqueta} · {kg(reporte.pesoKg)}
                  </h3>
                  <EstadoBadge estado={reporte.estado} />
                </div>
                <p className="gestion__empresa">
                  {reporte.empresaRazonSocial} · RUC {reporte.empresaRuc}
                </p>
                <p className="incidencia-tarjeta__fecha">Entregado el {formatearFecha(reporte.fechaEntrega)}</p>
                <p className="incidencia-tarjeta__descripcion">
                  <strong>Receptor:</strong> {reporte.receptorRazonSocial}
                </p>
                <p className="incidencia-tarjeta__ubicacion">
                  {TIPOS_COMPROBANTE[reporte.tipoComprobante] ?? reporte.tipoComprobante} {reporte.comprobante}
                </p>
                {reporte.declaraNoProceso && (
                  <p className="incidencia-tarjeta__ubicacion">Declara que el residuo no proviene del proceso productivo.</p>
                )}
                {reporte.observaciones && (
                  <p className="incidencia-tarjeta__ubicacion"><strong>Observaciones:</strong> {reporte.observaciones}</p>
                )}
                {reporte.estado === 'OBSERVADO' && reporte.motivoObservacion && (
                  <p className="reporte-tarjeta__motivo"><strong>Motivo:</strong> {reporte.motivoObservacion}</p>
                )}
                {reporte.urlsFotos?.map((url, i) => (
                  <a key={url} href={url} target="_blank" rel="noreferrer" title="Abrir la foto en tamaño completo">
                    <img src={url} alt={`Foto ${i + 1} del comprobante ${reporte.comprobante}`} className="incidencia-tarjeta__imagen" />
                  </a>
                ))}

                {verificaciones[reporte.idReporte] && (
                  <VerificacionIA verificacion={verificaciones[reporte.idReporte]} />
                )}
                {(reporte.estado === 'PENDIENTE' || reporte.estado === 'EN_PROCESO') &&
                  !verificaciones[reporte.idReporte]?.datos && (
                  <button
                    type="button"
                    className="gestion__btn gestion__btn--ia"
                    disabled={verificaciones[reporte.idReporte]?.cargando}
                    onClick={() => verificarConIA(reporte.idReporte)}
                  >
                    {verificaciones[reporte.idReporte]?.error ? '🤖 Reintentar verificación con IA' : '🤖 Verificar con IA'}
                  </button>
                )}

                {reporte.estado === 'PENDIENTE' && (
                  <div className="gestion__acciones">
                    <button type="button" className="gestion__btn gestion__btn--proceso"
                      onClick={() => abrirCambio(reporte, 'EN_PROCESO')}>
                      Marcar como En Proceso
                    </button>
                  </div>
                )}
                {reporte.estado === 'EN_PROCESO' && (
                  <div className="gestion__acciones">
                    <button type="button" className="gestion__btn gestion__btn--validar"
                      onClick={() => abrirCambio(reporte, 'VALIDADO')}>
                      Validar
                    </button>
                    <button type="button" className="gestion__btn gestion__btn--observar"
                      onClick={() => abrirCambio(reporte, 'OBSERVADO')}>
                      Observar
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      {cambio && (
        <ChangeStateConfirmModal
          nuevoEstado={cambio.nuevoEstado}
          comprobante={`${cambio.reporte.comprobante} · ${cambio.reporte.empresaRazonSocial}`}
          enviando={enviando}
          error={errorCambio}
          onConfirm={confirmarCambio}
          onCancel={() => setCambio(null)}
        />
      )}
    </main>
  )
}
