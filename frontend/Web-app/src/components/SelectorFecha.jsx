import { useEffect, useRef, useState } from 'react'
import './SelectorFecha.css'

const MESES = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio',
  'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre']
// La semana empieza el lunes, como se usa en Perú
const DIAS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']

// 'AAAA-MM-DD' <-> Date en hora local (sin pasar por UTC)
const aFecha = (texto) => {
  const [a, m, d] = texto.split('-').map(Number)
  return new Date(a, m - 1, d)
}
const aTexto = (f) =>
  `${f.getFullYear()}-${String(f.getMonth() + 1).padStart(2, '0')}-${String(f.getDate()).padStart(2, '0')}`
const mismoDia = (a, b) => a && b && aTexto(a) === aTexto(b)
const sumarDias = (f, n) => new Date(f.getFullYear(), f.getMonth(), f.getDate() + n)

const formatoLargo = (f) =>
  f.toLocaleDateString('es-PE', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })

/**
 * Campo de fecha con calendario desplegable.
 * value y max usan el formato 'AAAA-MM-DD'.
 */
export default function SelectorFecha({ id, value, onChange, max }) {
  const seleccionada = value ? aFecha(value) : null
  const limite = max ? aFecha(max) : null
  const hoy = new Date()

  const [abierto, setAbierto] = useState(false)
  const [mesVisible, setMesVisible] = useState(() => {
    const base = seleccionada || hoy
    return new Date(base.getFullYear(), base.getMonth(), 1)
  })
  const [enfocada, setEnfocada] = useState(seleccionada || hoy)

  const contenedorRef = useRef(null)
  const gridRef = useRef(null)
  const botonRef = useRef(null)

  // Cerrar al hacer clic fuera
  useEffect(() => {
    if (!abierto) return
    const alClicFuera = (e) => {
      if (contenedorRef.current && !contenedorRef.current.contains(e.target)) setAbierto(false)
    }
    document.addEventListener('mousedown', alClicFuera)
    return () => document.removeEventListener('mousedown', alClicFuera)
  }, [abierto])

  // Mover el foco del teclado al día activo
  useEffect(() => {
    if (!abierto || !gridRef.current) return
    const boton = gridRef.current.querySelector(`[data-fecha="${aTexto(enfocada)}"]`)
    if (boton) boton.focus()
  }, [abierto, enfocada])

  const deshabilitada = (f) => limite && f > limite
  const hayMesSiguiente = !limite ||
    new Date(mesVisible.getFullYear(), mesVisible.getMonth() + 1, 1) <= limite

  const abrir = () => {
    const base = seleccionada || hoy
    setMesVisible(new Date(base.getFullYear(), base.getMonth(), 1))
    setEnfocada(base)
    setAbierto(true)
  }

  const cerrar = () => {
    setAbierto(false)
    botonRef.current?.focus()
  }

  const elegir = (f) => {
    if (deshabilitada(f)) return
    onChange(aTexto(f))
    cerrar()
  }

  const cambiarMes = (n) => {
    const nuevo = new Date(mesVisible.getFullYear(), mesVisible.getMonth() + n, 1)
    setMesVisible(nuevo)
    setEnfocada(nuevo)
  }

  const moverFoco = (n) => {
    let destino = sumarDias(enfocada, n)
    if (deshabilitada(destino)) destino = limite
    setEnfocada(destino)
    if (destino.getMonth() !== mesVisible.getMonth() || destino.getFullYear() !== mesVisible.getFullYear()) {
      setMesVisible(new Date(destino.getFullYear(), destino.getMonth(), 1))
    }
  }

  const alTeclear = (e) => {
    const acciones = {
      ArrowLeft: () => moverFoco(-1),
      ArrowRight: () => moverFoco(1),
      ArrowUp: () => moverFoco(-7),
      ArrowDown: () => moverFoco(7),
      Escape: cerrar,
    }
    if (acciones[e.key]) {
      e.preventDefault()
      e.stopPropagation()
      acciones[e.key]()
    }
  }

  // Celdas del mes: huecos iniciales + días
  const primerDia = (mesVisible.getDay() + 6) % 7 // 0 = lunes
  const diasEnMes = new Date(mesVisible.getFullYear(), mesVisible.getMonth() + 1, 0).getDate()
  const celdas = [
    ...Array.from({ length: primerDia }, () => null),
    ...Array.from({ length: diasEnMes }, (_, i) =>
      new Date(mesVisible.getFullYear(), mesVisible.getMonth(), i + 1)),
  ]
  const tituloId = `${id}-titulo`

  return (
    <div className="selector-fecha" ref={contenedorRef}>
      <button
        type="button"
        id={id}
        ref={botonRef}
        className="selector-fecha__campo"
        aria-haspopup="dialog"
        aria-expanded={abierto}
        onClick={() => (abierto ? setAbierto(false) : abrir())}
      >
        <svg className="selector-fecha__icono" viewBox="0 0 24 24" aria-hidden="true">
          <path fill="currentColor" d="M7 2a1 1 0 0 1 1 1v1h8V3a1 1 0 1 1 2 0v1h1a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H5a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3h1V3a1 1 0 0 1 1-1Zm13 8H4v9a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-9Z" />
        </svg>
        <span className="selector-fecha__texto">
          {seleccionada ? formatoLargo(seleccionada) : 'Seleccione una fecha'}
        </span>
      </button>

      {abierto && (
        <div className="selector-fecha__panel" role="dialog" aria-modal="false" aria-labelledby={tituloId}>
          <div className="selector-fecha__cabecera">
            <button type="button" className="selector-fecha__nav" onClick={() => cambiarMes(-1)} aria-label="Mes anterior">‹</button>
            <span id={tituloId} className="selector-fecha__mes" aria-live="polite">
              {MESES[mesVisible.getMonth()]} {mesVisible.getFullYear()}
            </span>
            <button type="button" className="selector-fecha__nav" onClick={() => cambiarMes(1)} disabled={!hayMesSiguiente} aria-label="Mes siguiente">›</button>
          </div>

          <div className="selector-fecha__grid" role="grid" ref={gridRef} onKeyDown={alTeclear}>
            {DIAS.map((d, i) => (
              <span key={d} className={`selector-fecha__dia-semana${i >= 5 ? ' selector-fecha__dia-semana--finde' : ''}`} role="columnheader">{d}</span>
            ))}
            {celdas.map((f, i) => {
              if (!f) return <span key={`vacio-${i}`} />
              const esFinde = f.getDay() === 0 || f.getDay() === 6
              const clases = ['selector-fecha__dia']
              if (esFinde) clases.push('selector-fecha__dia--finde')
              if (mismoDia(f, hoy)) clases.push('selector-fecha__dia--hoy')
              if (mismoDia(f, seleccionada)) clases.push('selector-fecha__dia--elegido')
              return (
                <button
                  key={aTexto(f)}
                  type="button"
                  role="gridcell"
                  data-fecha={aTexto(f)}
                  className={clases.join(' ')}
                  disabled={deshabilitada(f)}
                  tabIndex={mismoDia(f, enfocada) ? 0 : -1}
                  aria-selected={mismoDia(f, seleccionada)}
                  aria-label={formatoLargo(f)}
                  onClick={() => elegir(f)}
                >
                  {f.getDate()}
                </button>
              )
            })}
          </div>

          <div className="selector-fecha__pie">
            <button
              type="button"
              className="selector-fecha__hoy"
              onClick={() => elegir(new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate()))}
            >
              Hoy
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
