import './HelpModal.css'

const PASOS = [
    {
        titulo: "1. Sube la foto del comprobante",
        descripcion: "Selecciona hasta 2 fotos: el comprobante (boleta, factura o liquidación) y, si tiene, el ticket de pesaje. Asegúrate de que se lean bien el RUC, la serie, el número y el peso."
    },
    {
        titulo: "2. Completa los datos de la entrega",
        descripcion: "Indica la fecha de entrega, el tipo de residuo, el peso en kg y el receptor autorizado al que entregaste los residuos."
    },
    {
        titulo: "3. Ingresa el comprobante",
        descripcion: "Elige el tipo de comprobante y escribe su serie y número tal como aparecen en la foto."
    },
    {
        titulo: "4. Registra el reporte",
        descripcion: "Acepta la declaración y haz click en 'Registrar reporte'. Tu reporte quedará como Pendiente hasta que sea revisado."
    }
]

const FAQS = [
    {
        pregunta: "¿Cuánto tarda en revisarse mi reporte?",
        respuesta: "El equipo municipal revisa los reportes en un plazo de 24 a 48 horas hábiles."
    },
    {
        pregunta: "¿Qué pasa después de enviar?",
        respuesta: "Tu reporte queda como Pendiente y puedes ver si fue Validado u Observado en la sección 'Seguimiento de Reportes'."
    },
    {
        pregunta: "¿Puedo registrar sin fotos?",
        respuesta: "No, la foto del comprobante es obligatoria para validar el reporte."
    },
    {
        pregunta: "¿Qué hace la IA?",
        respuesta: "Ayuda al administrador a revisar tu reporte: lee la foto del comprobante y compara sus datos (RUC del receptor, serie, número, fecha, peso y tipo de residuo) con lo que declaraste. La decisión final siempre la toma una persona."
    },
    {   pregunta: "¿Para qué sirven los botones 🗛+,A y 🗚-?",
        respuesta:"Son botones que permiten modificar el tamaño de la fuente de los títulos, subtítulos y otros campos textuales. 🗛+ aumenta el tamaño,A lo regresa a su tamaño original y 🗚- disminuye el tamaño"
    },
    {   pregunta: "¿Para qué sirven el bóton de la luna que se encuentra junto a mi nombre?",
        respuesta:"Sirve para cambiar la pestaña a modo nocturno para que sea más fácil de ver en la noche. En caso quiera retornar al modo de vista por defecto, presione otra vez el botón que ahora estará con el símbolo del sol "
    },
    {   pregunta: "¿Cómo funciona la búsqueda por voz en Seguimiento de Reportes?",
        respuesta:"Haz click en el botón que tiene un micrófono 🎤.Luego di el tipo de residuo, el receptor o el número de comprobante que buscas y presiona el botón que ahora tiene el símbolo ⏹ cuando termines."
    }
]

export default function HelpModal({ onClose,fontScale = 1 }) {
    return (
        <div className="help-modal-overlay" role="presentation" onClick={onClose} style={{ '--font-scale': fontScale }}>
            <div
                className="help-modal"
                role="dialog"
                aria-labelledby="help-modal-title"
                aria-modal="true"
                onClick={(e) => e.stopPropagation()}
            >
                <div className="help-modal__header">
                    <h2 id="help-modal-title" className="help-modal__title">
                        ¿Cómo funciona?
                    </h2>
                    <button
                        type="button"
                        className="help-modal__close"
                        onClick={onClose}
                        aria-label="Cerrar ayuda"
                    >
                        ×
                    </button>
                </div>

                <div className="help-modal__body">
                    <h3 className="help-modal__section-title">Pasos para registrar un reporte</h3>
                    <ol className="help-modal__steps">
                        {PASOS.map((paso, i) => (
                            <li key={i} className="help-modal__step">
                                <strong>{paso.titulo}</strong>
                                <p>{paso.descripcion}</p>
                            </li>
                        ))}
                    </ol>

                    <h3 className="help-modal__section-title">Preguntas frecuentes</h3>
                    <ul className="help-modal__faqs">
                        {FAQS.map((faq, i) => (
                            <li key={i} className="help-modal__faq">
                                <strong>{faq.pregunta}</strong>
                                <p>{faq.respuesta}</p>
                            </li>
                        ))}
                    </ul>
                </div>
            </div>
        </div>
    )
}
