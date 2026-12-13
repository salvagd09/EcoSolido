import { useEffect, useState } from 'react'
import { obtenerInsigniasUsuario, obtenerPuntosUsuario } from '../services/reportesApi'
import './RecompensasEmpresa.css'
import BarraProgreso from './BarraProgreso'
import HelpModal from './HelpModal'

// Puntos por kg VALIDADO (debe coincidir con TipoResiduo.java en el backend)
const TABLA_PUNTOS = [
  { residuos: 'Papel, cartón, botellas PET, plástico duro y Tetra Pak', puntosPorKg: 20 },
  { residuos: 'Vidrio, latas y envases metálicos', puntosPorKg: 50 }
]

const formatearFecha = (fecha) => {
  if (!fecha) return ''
  const [anio, mes, dia] = fecha.slice(0, 10).split('-')
  return `${dia}-${mes}-${anio}`
}

// Medalla con el ícono de la insignia; el color cambia con el nivel (1 a 6)
function Medalla({ insignia, nivel, bloqueada }) {
  return (
    <div
      className={`medalla medalla--nivel${nivel} ${bloqueada ? 'medalla--bloqueada' : ''}`}
      aria-hidden="true"
    >
      <span className="medalla__icono">{bloqueada ? '🔒' : insignia.icono}</span>
      <span className="medalla__puntos">{insignia.requisitoPuntos} pts</span>
    </div>
  )
}

export default function RecompensasEmpresa() {
  const [insignias, setInsignias] = useState([])
  const [puntos, setPuntos] = useState(0)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [tamañoLetra, setTamañoLetra] = useState(1)
  const [showHelpModal, setShowHelpModal] = useState(false)

  useEffect(() => {
    let cancelado = false
    Promise.all([obtenerInsigniasUsuario(), obtenerPuntosUsuario()])
      .then(([lista, misPuntos]) => {
        if (cancelado) return
        setInsignias(lista)
        setPuntos(misPuntos)
        localStorage.setItem('puntos', misPuntos)
      })
      .catch(err => { if (!cancelado) setError(err.message || 'No se pudieron cargar tus insignias.') })
      .finally(() => { if (!cancelado) setCargando(false) })
    return () => { cancelado = true }
  }, [])

  const ordenadas = [...insignias].sort((a, b) => a.requisitoPuntos - b.requisitoPuntos)
  const nivelDe = (insignia) => ordenadas.indexOf(insignia) + 1
  const desbloqueadas = ordenadas.filter(i => i.desbloqueada)
  const pendientes = ordenadas.filter(i => !i.desbloqueada)

  return (
    <main className="recompensas" style={{ '--font-scale': tamañoLetra }}>
      <div className="recompensas__header">
        <h2 className="recompensas__title">Área de Recompensas</h2>
        <button type="button" className="registrar__help2-btn" onClick={() => setShowHelpModal(true)}>
          ¿Cómo funciona?
        </button>
        <div className="registrar__font-controls">
          <button type="button" onClick={() => setTamañoLetra(t => Math.max(0.8, t - 0.1))}>🗛-</button>
          <button type="button" onClick={() => setTamañoLetra(1)}>A</button>
          <button type="button" onClick={() => setTamañoLetra(t => Math.min(1.7, t + 0.1))}>🗚+</button>
        </div>
      </div>
      <p className="recompensas__subtitle">
        Gana puntos con cada entrega validada de residuos reciclables y desbloquea insignias con beneficios para tu empresa.
      </p>

      {cargando && <p className="recompensas__estado">Cargando insignias...</p>}
      {error && <p className="recompensas__estado recompensas__estado--error">{error}</p>}

      {!cargando && !error && (
        <>
          <section className="recompensas__seccion">
            <h3 className="recompensas__seccion-title">Mis puntos</h3>
            <BarraProgreso puntos={puntos} insignias={ordenadas} />
          </section>

          <section className="recompensas__seccion">
            <h3 className="recompensas__seccion-title">¿Cómo gano puntos?</h3>
            <table className="tabla-puntos">
              <thead>
                <tr><th scope="col">Residuo entregado</th><th scope="col">Puntos por kg</th></tr>
              </thead>
              <tbody>
                {TABLA_PUNTOS.map(f => (
                  <tr key={f.puntosPorKg}><td>{f.residuos}</td><td>{f.puntosPorKg} pts</td></tr>
                ))}
              </tbody>
            </table>
            <p className="recompensas_seccion_texto">
              Los puntos se suman cuando la municipalidad <strong>valida</strong> el reporte. Por ejemplo,
              25 kg de cartón validados = 500 puntos.
            </p>
          </section>

          <section className="recompensas__seccion">
            <h3 className="recompensas__seccion-title">🏅 Insignias desbloqueadas ({desbloqueadas.length})</h3>
            {desbloqueadas.length === 0 ? (
              <p className="recompensas__vacio">
                Aún no has desbloqueado insignias. La primera se obtiene con {ordenadas[0]?.requisitoPuntos ?? 500} puntos.
              </p>
            ) : (
              <div className="recompensas__grid">
                {desbloqueadas.map(insignia => (
                  <article key={insignia.idInsignia} className="recompensa-card recompensa-card--desbloqueada">
                    <Medalla insignia={insignia} nivel={nivelDe(insignia)} />
                    <h4 className="recompensa-card__nombre">{insignia.nombre}</h4>
                    <p className="recompensa-card__descripcion">{insignia.descripcion}</p>
                    <div className="recompensa-card__recompensa">
                      <span className="recompensa-card__recompensa-label">Recompensa</span>
                      <span className="recompensa-card__recompensa-texto">{insignia.recompensa}</span>
                    </div>
                    {insignia.fechaDesbloqueo && (
                      <p className="recompensa-card__fecha">Desbloqueada el {formatearFecha(insignia.fechaDesbloqueo)}</p>
                    )}
                  </article>
                ))}
              </div>
            )}
          </section>

          <section className="recompensas__seccion">
            <h3 className="recompensas__seccion-title">🔒 Insignias pendientes ({pendientes.length})</h3>
            {pendientes.length === 0 ? (
              <p className="recompensas__vacio">¡Felicidades! Has desbloqueado todas las insignias disponibles.</p>
            ) : (
              <div className="recompensas__grid">
                {pendientes.map(insignia => (
                  <article key={insignia.idInsignia} className="recompensa-card recompensa-card--bloqueada">
                    <Medalla insignia={insignia} nivel={nivelDe(insignia)} bloqueada />
                    <h4 className="recompensa-card__nombre">{insignia.nombre}</h4>
                    <p className="recompensa-card__requisito">
                      Alcanza <strong>{insignia.requisitoPuntos} puntos</strong> para desbloquearla
                      (te faltan {Math.max(insignia.requisitoPuntos - puntos, 0)}).
                    </p>
                    <div className="recompensa-card__recompensa">
                      <span className="recompensa-card__recompensa-label">Recompensa</span>
                      <span className="recompensa-card__recompensa-texto">{insignia.recompensa}</span>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        </>
      )}
      {showHelpModal && <HelpModal onClose={() => setShowHelpModal(false)} fontScale={tamañoLetra} />}
    </main>
  )
}
