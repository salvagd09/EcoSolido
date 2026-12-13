import { useEffect, useMemo, useState } from 'react'
import './Dashboard.css'
import { obtenerTodosLosReportes } from '../services/reportesApi'
import {
  PERIODOS, ESTADOS, filtrarPorPeriodo, resumen, kgPorResiduo, topEmpresas, topReceptores,
  kgPorMes, formatoKg, maximoRedondo,
} from '../utils/estadisticasReportes'

/* ---------- Tooltip: uno solo para toda la página, se mueve con el puntero o el foco ---------- */

function useTooltip() {
  const [tip, setTip] = useState(null)
  const mostrar = (e, valor, nombre) => {
    const caja = e.currentTarget.getBoundingClientRect()
    const x = e.clientX ?? caja.left + caja.width / 2
    const y = e.clientY ?? caja.top
    setTip({ x: x || caja.left + caja.width / 2, y: y || caja.top, valor, nombre })
  }
  const ocultar = () => setTip(null)
  // Props para que cualquier marca responda a mouse y a teclado
  const props = (valor, nombre) => ({
    tabIndex: 0,
    'aria-label': `${nombre}: ${valor}`,
    onPointerMove: e => mostrar(e, valor, nombre),
    onPointerLeave: ocultar,
    onFocus: e => mostrar(e, valor, nombre),
    onBlur: ocultar,
  })
  return { tip, props }
}

function Tooltip({ tip }) {
  if (!tip) return null
  return (
    <div className="dash-tooltip" style={{ left: tip.x, top: tip.y }} role="status">
      <strong>{tip.valor}</strong>
      <span>{tip.nombre}</span>
    </div>
  )
}

/* ---------- Piezas ---------- */

function Tarjeta({ etiqueta, valor, detalle }) {
  return (
    <div className="dash-tarjeta">
      <p className="dash-tarjeta__etiqueta">{etiqueta}</p>
      <p className="dash-tarjeta__valor">{valor}</p>
      {detalle && <p className="dash-tarjeta__detalle">{detalle}</p>}
    </div>
  )
}

/** Tabla con los mismos datos del gráfico (accesible sin pasar el mouse). */
function TablaDatos({ columnas, filas }) {
  return (
    <details className="dash-tabla">
      <summary>Ver datos en tabla</summary>
      <table>
        <thead><tr>{columnas.map(c => <th key={c} scope="col">{c}</th>)}</tr></thead>
        <tbody>
          {filas.map((f, i) => <tr key={i}>{f.map((v, j) => <td key={j}>{v}</td>)}</tr>)}
        </tbody>
      </table>
    </details>
  )
}

function Panel({ titulo, subtitulo, children, ancho }) {
  return (
    <section className={`dash-panel ${ancho ? 'dash-panel--ancho' : ''}`}>
      <h2 className="dash-panel__titulo">{titulo}</h2>
      {subtitulo && <p className="dash-panel__subtitulo">{subtitulo}</p>}
      {children}
    </section>
  )
}

const SinDatos = ({ texto = 'Aún no hay reportes validados en este período.' }) =>
  <p className="dash-vacio">{texto}</p>

/** Reportes por estado: una barra dividida en partes (un todo = 100 % de los reportes). */
function BarraEstados({ porEstado, total, tooltip }) {
  if (total === 0) return <SinDatos texto="No hay reportes en este período." />
  return (
    <>
      <div className="dash-segmentada" role="img"
        aria-label={ESTADOS.map(e => `${e.texto}: ${porEstado[e.id]}`).join(', ')}>
        {ESTADOS.filter(e => porEstado[e.id] > 0).map((e) => {
          const cantidad = porEstado[e.id]
          const pct = (cantidad / total) * 100
          return (
            <div key={e.id} className={`dash-segmento dash-serie--${e.id}`} style={{ flexGrow: cantidad }}
              {...tooltip.props(`${cantidad} (${Math.round(pct)} %)`, e.texto)}>
              {pct >= 12 && <span>{Math.round(pct)} %</span>}
            </div>
          )
        })}
      </div>
      <ul className="dash-leyenda">
        {ESTADOS.map(e => (
          <li key={e.id}><span className={`dash-leyenda__clave dash-serie--${e.id}`} />{e.texto}: <strong>{porEstado[e.id]}</strong></li>
        ))}
      </ul>
    </>
  )
}

/** Barras horizontales de una sola serie, con el valor en la punta. */
function BarrasHorizontales({ datos, tooltip, unidad = 'kg' }) {
  if (datos.length === 0) return <SinDatos />
  const max = Math.max(...datos.map(d => d.kg))
  return (
    <ul className="dash-barras">
      {datos.map(d => (
        <li key={d.id} className="dash-barras__fila">
          <span className="dash-barras__nombre" title={d.nombre}>{d.nombre}</span>
          <div className="dash-barras__pista">
            <div className="dash-barras__barra" style={{ width: `${(d.kg / max) * 100}%` }}
              {...tooltip.props(`${formatoKg(d.kg)} ${unidad} · ${d.reportes} reporte(s)`, d.nombre)} />
            <span className="dash-barras__valor">{formatoKg(d.kg)} {unidad}</span>
          </div>
        </li>
      ))}
    </ul>
  )
}

/** Columnas por mes + una columna punteada con la proyección del próximo mes. */
function ColumnasMensuales({ meses, proyeccion, tooltip }) {
  const max = maximoRedondo(Math.max(...meses.map(m => m.kg), proyeccion.kg))
  const marcas = [0, 0.25, 0.5, 0.75, 1].map(f => f * max)
  const pocas = meses.length > 8
  return (
    <div className="dash-columnas">
      <div className="dash-columnas__eje" aria-hidden="true">
        {marcas.map(m => <span key={m} style={{ bottom: `${(m / max) * 100}%` }}>{formatoKg(m)}</span>)}
      </div>
      <div className="dash-columnas__area">
        <div className="dash-columnas__capa-grilla" aria-hidden="true">
          {marcas.map(m => (
            <div key={m} className="dash-columnas__grilla" style={{ bottom: `${(m / max) * 100}%` }} />
          ))}
        </div>
        {[...meses, { ...proyeccion, esProyeccion: true }].map((m, i) => (
          <div key={m.textoLargo} className="dash-columnas__slot">
            <div className="dash-columnas__barra-zona">
              {m.kg > 0 && !pocas && (
                <span className="dash-columnas__valor" style={{ bottom: `${(m.kg / max) * 100}%` }}>{formatoKg(m.kg)}</span>
              )}
              <div className={`dash-columnas__barra ${m.esProyeccion ? 'dash-columnas__barra--proyeccion' : ''}`}
                style={{ height: `${(m.kg / max) * 100}%` }}
                {...tooltip.props(`${formatoKg(m.kg)} kg`, m.esProyeccion
                  ? `Proyección para ${m.textoLargo} (promedio de los últimos 3 meses)`
                  : `${m.textoLargo} · ${m.reportes} reporte(s) validado(s)`)} />
            </div>
            <span className={[
              'dash-columnas__mes',
              // Con muchos meses se muestra una etiqueta sí y otra no (en celular, una de cada tres)
              !m.esProyeccion && pocas && i % 2 === 1 ? 'dash-columnas__mes--impar' : '',
              !m.esProyeccion && pocas && (meses.length - i) % 3 !== 0 ? 'dash-columnas__mes--no-tercio' : '',
            ].join(' ')}>
              {m.esProyeccion ? `${m.texto}*` : m.texto}
            </span>
          </div>
        ))}
      </div>
    </div>
  )
}

/* ---------- Página ---------- */

export default function Dashboard() {
  const [reportes, setReportes] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [periodo, setPeriodo] = useState('todo')
  const tooltip = useTooltip()

  useEffect(() => {
    obtenerTodosLosReportes()
      .then(datos => setReportes(Array.isArray(datos) ? datos : []))
      .catch(err => setError(err.message || 'No se pudieron cargar los reportes.'))
      .finally(() => setCargando(false))
  }, [])

  const datos = useMemo(() => {
    const filtrados = filtrarPorPeriodo(reportes, periodo)
    return {
      resumen: resumen(filtrados),
      residuos: kgPorResiduo(filtrados),
      empresas: topEmpresas(filtrados),
      receptores: topReceptores(filtrados),
      mensual: kgPorMes(filtrados, periodo),
    }
  }, [reportes, periodo])

  const { resumen: r, residuos, empresas, receptores, mensual } = datos
  const textoPeriodo = PERIODOS.find(p => p.id === periodo).texto.toLowerCase()

  return (
    <div className="dash">
      <h1 className="titulo__dashboard">Dashboard de reportes</h1>
      <p className="texto__complementario">
        Residuos inorgánicos entregados por las empresas a receptores autorizados (Programa RECICLA).
        Los kilos solo cuentan cuando el reporte está validado.
      </p>

      <div className="dash-filtros" role="group" aria-label="Período">
        {PERIODOS.map(p => (
          <button key={p.id} type="button" aria-pressed={periodo === p.id}
            className={`dash-filtro ${periodo === p.id ? 'dash-filtro--activo' : ''}`}
            onClick={() => setPeriodo(p.id)}>
            {periodo === p.id && <span aria-hidden="true">✓ </span>}{p.texto}
          </button>
        ))}
      </div>

      {error && <div className="dash-error" role="alert">{error}</div>}
      {cargando && <p className="dash-vacio">Cargando reportes…</p>}

      {!cargando && !error && (
        <>
          <div className="dash-cifras">
            <div className="dash-hero">
              <p className="dash-tarjeta__etiqueta">Kg validados ({textoPeriodo})</p>
              <p className="dash-hero__valor">{formatoKg(r.kgValidados)} <span>kg</span></p>
              <p className="dash-tarjeta__detalle">
                {r.kgValidados >= 1000 ? `${formatoKg(r.kgValidados / 1000)} toneladas · ` : ''}
                {formatoKg(r.puntos)} puntos otorgados
              </p>
            </div>
            <Tarjeta etiqueta="Reportes recibidos" valor={r.total} detalle={`${r.empresas} empresa(s) participante(s)`} />
            <Tarjeta etiqueta="Por revisar" valor={r.porRevisar}
              detalle={`${r.porEstado.PENDIENTE} pendiente(s) · ${r.porEstado.EN_PROCESO} en proceso`} />
            <Tarjeta etiqueta="Tasa de validación"
              valor={r.tasaValidacion === null ? '—' : `${Math.round(r.tasaValidacion)} %`}
              detalle={r.tasaValidacion === null ? 'Aún no se revisó ningún reporte' : `${r.porEstado.VALIDADO} validado(s) · ${r.porEstado.OBSERVADO} observado(s)`} />
          </div>

          <div className="dash-grid">
            <Panel titulo="Kg validados por mes" ancho
              subtitulo="* La última columna es una proyección: el promedio de los últimos 3 meses cerrados.">
              <ColumnasMensuales meses={mensual.meses} proyeccion={mensual.proyeccion} tooltip={tooltip} />
              <TablaDatos columnas={['Mes', 'Kg validados', 'Reportes']}
                filas={[...mensual.meses.map(m => [m.textoLargo, formatoKg(m.kg), m.reportes]),
                  [`${mensual.proyeccion.textoLargo} (proyección)`, formatoKg(mensual.proyeccion.kg), '—']]} />
            </Panel>

            <Panel titulo="Reportes por estado" subtitulo={`${r.total} reporte(s) en total`}>
              <BarraEstados porEstado={r.porEstado} total={r.total} tooltip={tooltip} />
              <TablaDatos columnas={['Estado', 'Reportes']}
                filas={ESTADOS.map(e => [e.texto, r.porEstado[e.id]])} />
            </Panel>

            <Panel titulo="Kg validados por tipo de residuo">
              <BarrasHorizontales datos={residuos} tooltip={tooltip} />
              {residuos.length > 0 && <TablaDatos columnas={['Residuo', 'Kg validados', 'Reportes']}
                filas={residuos.map(d => [d.nombre, formatoKg(d.kg), d.reportes])} />}
            </Panel>

            <Panel titulo="Empresas con más kg validados" subtitulo="Las 5 primeras">
              <BarrasHorizontales datos={empresas} tooltip={tooltip} />
              {empresas.length > 0 && <TablaDatos columnas={['Empresa', 'Kg validados', 'Reportes']}
                filas={empresas.map(d => [d.nombre, formatoKg(d.kg), d.reportes])} />}
            </Panel>

            <Panel titulo="Receptores con más kg validados" subtitulo="Los 5 primeros">
              <BarrasHorizontales datos={receptores} tooltip={tooltip} />
              {receptores.length > 0 && <TablaDatos columnas={['Receptor', 'Kg validados', 'Reportes']}
                filas={receptores.map(d => [d.nombre, formatoKg(d.kg), d.reportes])} />}
            </Panel>
          </div>
        </>
      )}
      <Tooltip tip={tooltip.tip} />
    </div>
  )
}
