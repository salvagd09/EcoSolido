import './BarraProgreso.css'

/**
 * Progreso hacia la siguiente insignia.
 * insignias: [{ nombre, requisitoPuntos }] ordenadas de menor a mayor (vienen del backend)
 */
export default function BarraProgreso({ puntos, insignias = [] }) {
    const puntosNum = Number(puntos) || 0
    const niveles = [...insignias].sort((a, b) => a.requisitoPuntos - b.requisitoPuntos)
    const nivelActual = [...niveles].reverse().find(n => puntosNum >= n.requisitoPuntos)
    const nivelSiguiente = niveles.find(n => puntosNum < n.requisitoPuntos)
    const puntosBase = nivelActual?.requisitoPuntos ?? 0
    const puntajeMeta = nivelSiguiente?.requisitoPuntos ?? puntosBase
    const progreso = nivelSiguiente
        ? Math.min(((puntosNum - puntosBase) / (puntajeMeta - puntosBase)) * 100, 100)
        : 100

    return (
        <div className="barraProgreso">
            <div className="barraProgreso__info">
                <span className="barraProgreso__nivel">
                    Insignia actual: {nivelActual ? `${nivelActual.icono ?? ''} ${nivelActual.nombre}` : 'Sin insignia'}
                </span>
                <span>{puntosNum} pts</span>
            </div>
            <div
                className="barraProgreso__contenedor"
                role="progressbar"
                aria-valuemin={puntosBase}
                aria-valuemax={puntajeMeta}
                aria-valuenow={puntosNum}
            >
                <div className="barraProgreso__relleno" style={{ width: `${progreso}%` }} />
            </div>
            <div className="barraProgreso__meta">
                {puntosNum === 0 ? (
                    <p className="barraProgreso__sinContribuciones">
                        Aún no tienes puntos. Registra tus entregas: sumarán puntos cuando la municipalidad las valide.
                    </p>
                ) : nivelSiguiente ? (
                    <>
                        <span className="barraProgreso__puntos">
                            Tienes {puntosNum} puntos. Te faltan {puntajeMeta - puntosNum} para llegar a:{' '}
                        </span>
                        <span className="barraProgreso__sigInsignia">
                            <strong>{nivelSiguiente.icono} {nivelSiguiente.nombre}</strong> ({puntajeMeta} pts)
                        </span>
                    </>
                ) : (
                    <span>🎉 ¡Has alcanzado la insignia máxima!</span>
                )}
            </div>
        </div>
    )
}
