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
 * Calendario de fecha siempre visible (sin desplegable).
 * value y max usan el formato 'AAAA-MM-DD'.
 */
export default function SelectorFecha({ id, value, onChange, max }) {
  const seleccionada = value ? aFecha(value) : null
  const limite = max ? aFecha(max) : null
  const hoy = new Date()

  const [mesVisible, setMesVisible] = useState(() => {
    const base = seleccionada || hoy
    return new Date(base.getFullYear(), base.getMonth(), 1)
  })
  const [enfocada, setEnfocada] = useState(seleccionada || hoy)
  // Solo se mueve el foco cuando el usuario navega con el teclado
  const [conTeclado, setConTeclado] = useState(false)
  const gridRef = useRef(null)

  // Si el valor cambia desde fuera (p. ej. al limpiar el formulario), mostrar ese mes
  const [valorPrevio, setValorPrevio] = useState(value)
  if (value !== valorPrevio) {
    setValorPrevio(value)
    if (value) {
      const f = aFecha(value)
      setMesVisible(new Date(f.getFullYear(), f.getMonth(), 1))
      setEnfocada(f)
    }
  }

  useEffect(() => {
    if (!conTeclado || !gridRef.current) return
    const boton = gridRef.current.querySelector(`[data-fecha="${aTexto(enfocada)}"]`)
    if (boton) boton.focus()
  }, [conTeclado, enfocada, mesVisible])

  const deshabilitada = (f) => limite && f > limite
  const hayMesSiguiente = !limite ||
    new Date(mesVisible.getFullYear(), mesVisible.getMonth() + 1, 1) <= limite

  const elegir = (f) => {
    if (deshabilitada(f)) return
    setEnfocada(f)
    onChange(aTexto(f))
  }

  const cambiarMes = (n) => {
    const nuevo = new Date(mesVisible.getFullYear(), mesVisible.getMonth() + n, 1)
    setMesVisible(nuevo)
    setEnfocada(nuevo)
    setConTeclado(false)
  }

  const moverFoco = (n) => {
    let destino = sumarDias(enfocada, n)
    if (deshabilitada(destino)) destino = limite
    setConTeclado(true)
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
    }
    if (acciones[e.key]) {
      e.preventDefault()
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
  // Si el día enfocado no está en el mes visible, el primer día habilitado recibe el Tab
  const enfocadaVisible = enfocada.getMonth() === mesVisible.getMonth() &&
    enfocada.getFullYear() === mesVisible.getFullYear()

  return (
    <div className="selector-fecha" id={id}>
      <div className="selector-fecha__cabecera">
        <button type="button" className="selector-fecha__nav" onClick={() => cambiarMes(-1)} aria-label="Mes anterior">‹</button>
        <span id={tituloId} className="selector-fecha__mes" aria-live="polite">
          {MESES[mesVisible.getMonth()]} {mesVisible.getFullYear()}
        </span>
        <button type="button" className="selector-fecha__nav" onClick={() => cambiarMes(1)} disabled={!hayMesSiguiente} aria-label="Mes siguiente">›</button>
      </div>

      <div className="selector-fecha__grid" role="grid" aria-labelledby={tituloId} ref={gridRef} onKeyDown={alTeclear}>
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
          const recibeTab = enfocadaVisible ? mismoDia(f, enfocada) : f.getDate() === 1
          return (
            <button
              key={aTexto(f)}
              type="button"
              role="gridcell"
              data-fecha={aTexto(f)}
              className={clases.join(' ')}
              disabled={deshabilitada(f)}
              tabIndex={recibeTab ? 0 : -1}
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
        <span className="selector-fecha__elegida">
          {seleccionada ? formatoLargo(seleccionada) : 'Seleccione una fecha'}
        </span>
        <button
          type="button"
          className="selector-fecha__hoy"
          onClick={() => elegir(new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate()))}
        >
          Hoy
        </button>
      </div>
    </div>
  )
}
