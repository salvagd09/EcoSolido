import { useState } from 'react'
import './AIConfirmModal.css'

// Textos del modal según el estado al que pasa el reporte
const TEXTOS = {
  EN_PROCESO: {
    titulo: 'Marcar reporte como En Proceso',
    mensaje: '¿Desea empezar la revisión de este reporte? La empresa verá que está En Proceso.'
  },
  VALIDADO: {
    titulo: 'Validar reporte',
    mensaje: '¿Confirma que el comprobante es correcto? Los kg de este reporte sumarán a la meta del Programa RECICLA.'
  },
  OBSERVADO: {
    titulo: 'Observar reporte',
    mensaje: 'Indique el motivo. La empresa lo verá en su Seguimiento de Reportes.'
  }
}

const MIN_MOTIVO = 5

/**
 * Confirmación del cambio de estado de un reporte (ADMIN).
 * Al observar pide el motivo y lo devuelve en onConfirm(motivo).
 */
export default function ChangeStateConfirmModal({ nuevoEstado, comprobante, enviando = false, error = '', onConfirm, onCancel }) {
  const [motivo, setMotivo] = useState('')
  const pideMotivo = nuevoEstado === 'OBSERVADO'
  const motivoValido = motivo.trim().length >= MIN_MOTIVO
  const textos = TEXTOS[nuevoEstado]

  return (
    <div className="ai-modal-overlay" role="presentation" onClick={enviando ? undefined : onCancel}>
      <div
        className="ai-modal"
        role="dialog"
        aria-labelledby="estado-modal-title"
        aria-modal="true"
        onClick={(e) => e.stopPropagation()}
      >
        <h2 id="estado-modal-title" className="ai-modal__title">{textos.titulo}</h2>
        {comprobante && <p className="ai-modal__message"><strong>Comprobante:</strong> {comprobante}</p>}
        <p className="ai-modal__message">{textos.mensaje}</p>

        {pideMotivo && (
          <>
            <textarea
              className="ai-modal__textarea"
              value={motivo}
              onChange={(e) => setMotivo(e.target.value)}
              maxLength={300}
              rows={4}
              placeholder="Ej.: La foto del comprobante no es legible"
              autoFocus
            />
            <p className="ai-modal__contador">{motivo.length}/300</p>
          </>
        )}

        {error && <p className="ai-modal__error" role="alert">{error}</p>}

        <div className="ai-modal__actions">
          <button
            type="button"
            className="ai-modal__btn ai-modal__btn--yes"
            disabled={enviando || (pideMotivo && !motivoValido)}
            onClick={() => onConfirm(pideMotivo ? motivo.trim() : null)}
          >
            {enviando ? 'Guardando...' : 'Sí'}
          </button>
          <button type="button" className="ai-modal__btn ai-modal__btn--no" onClick={onCancel} disabled={enviando}>
            No
          </button>
        </div>
      </div>
    </div>
  )
}
