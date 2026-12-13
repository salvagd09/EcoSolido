import { useState, useMemo, useEffect } from 'react'
import './SeguimientoReportes.css'
import { obtenerMisReportes, obtenerMetricasReportes } from '../services/reportesApi'
import HelpModal from './HelpModal'
import SpeechRecognition, { useSpeechRecognition } from 'react-speech-recognition'
// Iconos SVG inline
const IconTotal = () => (
  <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M19 3H5C3.9 3 3 3.9 3 5V19C3 20.1 3.9 21 5 21H19C20.1 21 21 20.1 21 19V5C21 3.9 20.1 3 19 3ZM19 19H5V5H19V19Z" fill="currentColor" />
    <path d="M7 12H9V17H7V12ZM11 7H13V17H11V7ZM15 10H17V17H15V10Z" fill="currentColor" />
  </svg>
)

const IconProceso = () => (
  <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M12 2C6.48 2 2 6.48 2 12C2 17.52 6.48 22 12 22C17.52 22 22 17.52 22 12C22 6.48 17.52 2 12 2ZM12 20C7.59 20 4 16.41 4 12C4 7.59 7.59 4 12 4C16.41 4 20 7.59 20 12C20 16.41 16.41 20 12 20Z" fill="currentColor" />
    <path d="M12 6C8.69 6 6 8.69 6 12C6 15.31 8.69 18 12 18C15.31 18 18 15.31 18 12C18 8.69 15.31 6 12 6ZM12 16C9.79 16 8 14.21 8 12C8 9.79 9.79 8 12 8C14.21 8 16 9.79 16 12C16 14.21 14.21 16 12 16Z" fill="currentColor" />
    <path d="M12 10C10.9 10 10 10.9 10 12C10 13.1 10.9 14 12 14C13.1 14 14 13.1 14 12C14 10.9 13.1 10 12 10Z" fill="currentColor" />
  </svg>
)

const IconPendientes = () => (
  <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M1 21H23L12 2L1 21ZM13 18H11V16H13V18ZM13 14H11V10H13V14Z" fill="currentColor" />
  </svg>
)

const IconResueltos = () => (
  <svg width="24" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M12 2C6.48 2 2 6.48 2 12C2 17.52 6.48 22 12 22C17.52 22 22 17.52 22 12C22 6.48 17.52 2 12 2ZM12 20C7.59 20 4 16.41 4 12C4 7.59 7.59 4 12 4C16.41 4 20 7.59 20 12C20 16.41 16.41 20 12 20Z" fill="currentColor" />
    <path d="M9.29 16.29L5.7 12.7C5.31 12.31 5.31 11.68 5.7 11.29C6.09 10.9 6.72 10.9 7.11 11.29L10 14.17L16.88 7.29C17.27 6.9 17.9 6.9 18.29 7.29C18.68 7.68 18.68 8.31 18.29 8.7L10.7 16.29C10.31 16.68 9.68 16.68 9.29 16.29Z" fill="currentColor" />
  </svg>
)


// Estados del reporte (backend) -> texto, clase CSS y filtro
const ESTADOS = {
  PENDIENTE: { etiqueta: 'Pendiente', clase: 'estado--pending' },
  EN_PROCESO: { etiqueta: 'En proceso', clase: 'estado--progress' },
  VALIDADO: { etiqueta: 'Validado', clase: 'estado--resolved' },
  OBSERVADO: { etiqueta: 'Observado', clase: 'estado--observado' }
}

const TIPOS_COMPROBANTE = {
  BOLETA: 'Boleta',
  FACTURA: 'Factura',
  LIQUIDACION: 'Liquidación de compra'
}

const METRICAS_VACIAS = { total: 0, pendientes: 0, enProceso: 0, validados: 0, observados: 0, kgValidados: 0, kgPorRevisar: 0 }

const formatoKg = new Intl.NumberFormat('es-PE', { minimumFractionDigits: 0, maximumFractionDigits: 2 })
const kg = (valor) => `${formatoKg.format(Number(valor ?? 0))} kg`

// "2026-12-05" -> "05-12-2026" sin pasar por Date (evita el desfase de un día por zona horaria)
const formatearFecha = (fecha) => {
  if (!fecha) return ''
  const [anio, mes, dia] = fecha.slice(0, 10).split('-')
  return `${dia}-${mes}-${anio}`
}

const porcentaje = (parte, total) => (total > 0 ? ((parte / total) * 100).toFixed(2) : '0.00')

function EstadoBadge({ estado }) {
  const info = ESTADOS[estado] ?? { etiqueta: estado, clase: '' }
  return <span className={`incidencia-tarjeta__estado ${info.clase}`}>{info.etiqueta}</span>
}

export default function SeguimientoReportes() {
  const [filtroEstado, setFiltroEstado] = useState('TODOS')
  const [busqueda, setBusqueda] = useState('')
  const [tamañoLetra, setTamañoLetra] = useState(1)
  const [metricas, setMetricas] = useState(METRICAS_VACIAS)
  const [reportes, setReportes] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [showHelpModal, setShowHelpModal] = useState(false)
  const [reporteDetalle, setReporteDetalle] = useState(null)
  const { transcript, listening, resetTranscript, browserSupportsSpeechRecognition } = useSpeechRecognition()

  useEffect(() => {
    let cancelado = false
    async function cargar() {
      try {
        const [lista, resumen] = await Promise.all([obtenerMisReportes(), obtenerMetricasReportes()])
        if (cancelado) return
        setReportes(lista)
        setMetricas(resumen)
      } catch (err) {
        if (!cancelado) setError(err.message || 'No se pudieron cargar sus reportes.')
      } finally {
        if (!cancelado) setCargando(false)
      }
    }
    cargar()
    return () => { cancelado = true }
  }, [])

  const reportesFiltrados = useMemo(() => {
    const texto = busqueda.trim().toLowerCase()
    return reportes.filter(r => {
      const coincideEstado = filtroEstado === 'TODOS' || r.estado === filtroEstado
      if (!texto) return coincideEstado
      const campos = [
        formatearFecha(r.fechaEntrega),
        r.tipoResiduoEtiqueta,
        r.receptorRazonSocial,
        r.comprobante
      ]
      return coincideEstado && campos.some(c => (c ?? '').toLowerCase().includes(texto))
    })
  }, [reportes, filtroEstado, busqueda])

  const porRevisar = metricas.pendientes + metricas.enProceso
  const sinReportes = !cargando && !error && metricas.total === 0
  const valor = (contenido) => (cargando ? '...' : contenido)

  const FILTROS = [
    { valor: 'TODOS', texto: 'Todos' },
    { valor: 'PENDIENTE', texto: 'Pendientes' },
    { valor: 'EN_PROCESO', texto: 'En proceso' },
    { valor: 'VALIDADO', texto: 'Validados' },
    { valor: 'OBSERVADO', texto: 'Observados' }
  ]

  return (
    <main className="seguimiento" style={{ '--font-scale': tamañoLetra }}>
      <div className="recomendaciones_header">
        <h2 className="seguimiento__title">Seguimiento de Reportes</h2>
        <button
          type="button"
          className="registrar__help2-btn"
          onClick={() => setShowHelpModal(true)}
        >
          ¿Cómo funciona?
        </button>
        <div className="registrar__font3-controls">
          <button type="button" onClick={() => setTamañoLetra(t => Math.max(0.8, t - 0.1))}>🗛-</button>
          <button type="button" onClick={() => setTamañoLetra(1)}>A</button>
          <button type="button" onClick={() => setTamañoLetra(t => Math.min(1.7, t + 0.1))}>🗚+</button>
        </div>
      </div>

      <div className="metricas-panel">
        <div className="metrica-card metrica-card--total">
          <div className="metrica-card__icon"><IconTotal /></div>
          <div className="metrica-card__content">
            <span className="metrica-card__numero">{valor(metricas.total)}</span>
            <span className="metrica-card__label">Total de reportes</span>
          </div>
        </div>

        <div className="metrica-card metrica-card--proceso">
          <div className="metrica-card__icon"><IconProceso /></div>
          <div className="metrica-card__content">
            <span className="metrica-card__numero">
              {valor(`${porRevisar} (${porcentaje(porRevisar, metricas.total)}%)`)}
            </span>
            <span className="metrica-card__label">
              Por revisar · {kg(metricas.kgPorRevisar)}
              <br />{metricas.pendientes} pendientes, {metricas.enProceso} en proceso
            </span>
          </div>
        </div>

        <div className="metrica-card metrica-card--resueltos">
          <div className="metrica-card__icon"><IconResueltos /></div>
          <div className="metrica-card__content">
            <span className="metrica-card__numero">
              {valor(`${metricas.validados} (${porcentaje(metricas.validados, metricas.total)}%)`)}
            </span>
            <span className="metrica-card__label">Validados · {kg(metricas.kgValidados)} valorizados</span>
          </div>
        </div>

        <div className="metrica-card metrica-card--pendientes">
          <div className="metrica-card__icon"><IconPendientes /></div>
          <div className="metrica-card__content">
            <span className="metrica-card__numero">
              {valor(`${metricas.observados} (${porcentaje(metricas.observados, metricas.total)}%)`)}
            </span>
            <span className="metrica-card__label">Observados</span>
          </div>
        </div>
      </div>

      {error && (
        <div className="sin-incidencias-mensaje">
          <p>{error}</p>
        </div>
      )}

      {sinReportes && (
        <div className="sin-incidencias-mensaje">
          <p>¡Empieza a reportar tus entregas de residuos y mide tu impacto!</p>
        </div>
      )}

      <div className="seguimiento__controls">
        <div className="seguimiento__search">
          <input
            type="text"
            placeholder="Buscar por fecha, residuo, receptor o comprobante..."
            value={listening ? transcript : busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
            className="seguimiento__search-input"
          />
          {browserSupportsSpeechRecognition && (
            <div className="registrar__voz3">
              <button
                type="button"
                className={`registrar__btn3--voz ${listening ? 'registrar__btn3--voz--activo' : ''}`}
                onClick={() => {
                  if (listening) {
                    SpeechRecognition.stopListening()
                    if (transcript) {
                      setBusqueda(transcript.trim().replace(/\.+$/, ''))
                    }
                  } else {
                    resetTranscript()
                    SpeechRecognition.startListening({ language: 'es-PE', continuous: true })
                  }
                }}
              >
                {listening ? '⏹' : '🎤'}
              </button>
            </div>
          )}
        </div>

        <div className="seguimiento__filtros">
          {FILTROS.map(f => (
            <button
              key={f.valor}
              type="button"
              className={`seguimiento__filtro-btn ${filtroEstado === f.valor ? 'seguimiento__filtro-btn--active' : ''}`}
              onClick={() => setFiltroEstado(f.valor)}
            >
              {f.texto}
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
                    {reporte.tipoResiduoEtiqueta}
                  </h3>
                  <EstadoBadge estado={reporte.estado} />
                </div>
                <p className="incidencia-tarjeta__cantidad">Cantidad: <span className="incidencia-parte_light">{kg(reporte.pesoKg)}</span></p>
                <p className="incidencia-tarjeta__fecha">Fecha de entrega: <span className="incidencia-parte_light">{formatearFecha(reporte.fechaEntrega)}</span></p>
                <p className="incidencia-tarjeta__descripcion">
                  <strong>Receptor:</strong> {reporte.receptorRazonSocial}
                </p>
                <p className="incidencia-tarjeta__ubicacion">
                  {TIPOS_COMPROBANTE[reporte.tipoComprobante] ?? reporte.tipoComprobante} {reporte.comprobante}
                </p>
                {reporte.estado === 'VALIDADO' && (
                  <p className="reporte-tarjeta__puntos">⭐ +{reporte.puntosOtorgados ?? 0} puntos ganados</p>
                )}
                {(reporte.estado === 'PENDIENTE' || reporte.estado === 'EN_PROCESO') && (
                  <p className="reporte-tarjeta__puntos reporte-tarjeta__puntos--pendiente">
                    ⭐ {reporte.puntosEstimados} puntos al validarse
                  </p>
                )}
                {reporte.estado === 'OBSERVADO' && reporte.motivoObservacion && (
                  <p className="reporte-tarjeta__motivo">
                    <strong>Motivo:</strong> {reporte.motivoObservacion}
                  </p>
                )}
                {reporte.urlsFotos?.length > 0 && (
                  <img
                    src={reporte.urlsFotos[0]}
                    alt={`Comprobante ${reporte.comprobante}`}
                    className="incidencia-tarjeta__imagen"
                  />
                )}
                <button
                  type="button"
                  className="incidencia-tarjeta__btn-detalle"
                  onClick={() => setReporteDetalle(reporte)}
                >
                  Ver más detalles
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      {showHelpModal && <HelpModal onClose={() => setShowHelpModal(false)} fontScale={tamañoLetra} />}

      {reporteDetalle && (
        <div className="detalle-modal-overlay" onClick={() => setReporteDetalle(null)}>
          <div className="detalle-modal" onClick={(e) => e.stopPropagation()}>
            <button className="detalle-modal__cerrar" onClick={() => setReporteDetalle(null)}>×</button>
            <h3 className="detalle-modal__titulo">
              {reporteDetalle.tipoResiduoEtiqueta} · {kg(reporteDetalle.pesoKg)}
            </h3>
            <EstadoBadge estado={reporteDetalle.estado} />
            {reporteDetalle.estado === 'OBSERVADO' && (
              <p><strong>Motivo de la observación:</strong> {reporteDetalle.motivoObservacion || 'Sin detalle'}</p>
            )}
            <p><strong>Fecha de entrega:</strong> {formatearFecha(reporteDetalle.fechaEntrega)}</p>
            <p><strong>Receptor:</strong> {reporteDetalle.receptorRazonSocial}</p>
            <p>
              <strong>Comprobante:</strong>{' '}
              {TIPOS_COMPROBANTE[reporteDetalle.tipoComprobante] ?? reporteDetalle.tipoComprobante} {reporteDetalle.comprobante}
            </p>
            {reporteDetalle.declaraNoProceso && (
              <p><strong>Declaración:</strong> El residuo no proviene del proceso productivo.</p>
            )}
            {reporteDetalle.observaciones && (
              <p><strong>Observaciones:</strong> {reporteDetalle.observaciones}</p>
            )}
            <p><strong>Registrado el:</strong> {formatearFecha(reporteDetalle.fechaRegistro)}</p>

            {reporteDetalle.urlsFotos?.length > 0 && (
              <div className="detalle-modal__imagenes">
                {reporteDetalle.urlsFotos.map((url, index) => (
                  <a key={url} href={url} target="_blank" rel="noreferrer">
                    <img src={url} alt={`Foto ${index + 1} del comprobante`} className="detalle-modal__imagen" />
                  </a>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </main>
  )
}
