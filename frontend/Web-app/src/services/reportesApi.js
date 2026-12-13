const API_BASE = import.meta.env.VITE_API_URL || "http://localhost:8080";
function extraerMensajeError(cuerpo, status) {
  if (status === 502) {
    return (
      "No se pudo conectar con el backend. " +
      "Abre una terminal en Backend/EcoSolido y ejecuta: .\\mvnw.cmd spring-boot:run"
    );
  }

  if (status === 503) {
    try {
      const data = JSON.parse(cuerpo);
      if (data.message) return data.message;
      if (data.error) return data.error;
    } catch {
      return (
        cuerpo ||
        "Servicio de IA no disponible. Configura GEMINI_API_KEY antes de iniciar el backend."
      );
    }
  }

  if (!cuerpo) {
    return `Error del servidor (${status}).`;
  }

  try {
    const data = JSON.parse(cuerpo);
    return data.message ?? data.error ?? cuerpo;
  } catch {
    return cuerpo;
  }
}

export async function obtenerPerfilEmpresa() {
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}/reportes/perfil-empresa`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  const cuerpo = await response.text();
  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }
  return JSON.parse(cuerpo);
}

export async function obtenerReceptores() {
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}/reportes/receptores`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  const cuerpo = await response.text();
  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }
  return JSON.parse(cuerpo);
}

async function obtenerJson(ruta) {
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}${ruta}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  const cuerpo = await response.text();
  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }
  return JSON.parse(cuerpo);
}

/** Reportes de la empresa con sesión iniciada, del más reciente al más antiguo. */
export function obtenerMisReportes() {
  return obtenerJson("/reportes/mis-reportes");
}

/** { total, pendientes, validados, observados, kgValidados, kgPendientes } */
export function obtenerMetricasReportes() {
  return obtenerJson("/reportes/metricas");
}

/** ADMIN: todos los reportes de todas las empresas. */
export function obtenerTodosLosReportes() {
  return obtenerJson("/reportes/admin");
}

/**
 * ADMIN: cambia el estado de un reporte.
 * estado: "EN_PROCESO" | "VALIDADO" | "OBSERVADO" (el motivo es obligatorio al observar)
 */
export async function cambiarEstadoReporte(idReporte, estado, motivo = null) {
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}/reportes/${idReporte}/estado`, {
    method: "PATCH",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
    },
    body: JSON.stringify({ estado, motivo }),
  });
  const cuerpo = await response.text();
  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }
  return JSON.parse(cuerpo);
}

/**
 * ADMIN: la IA lee la foto del comprobante y la compara con lo declarado.
 * Devuelve { resultado, resumen, campos: [{ campo, declarado, leido, estado }] }.
 */
export async function verificarComprobanteConIA(idReporte) {
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}/reportes/${idReporte}/verificar-ia`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
  });
  const cuerpo = await response.text();
  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }
  return JSON.parse(cuerpo);
}

export async function registrarReporte(datos, urlsFotos, archivos) {
  const formData = new FormData();
  formData.append(
    "reporte",
    new Blob([JSON.stringify(datos)], { type: "application/json" }),
  );
  if (urlsFotos.length > 0) {
    urlsFotos.forEach((url) => formData.append("urlsFotos", url));
  } else {
    archivos.forEach((file) => formData.append("fotos", file));
  }

  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}/reportes/registrar`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: formData,
  });

  const cuerpo = await response.text();
  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }
  return JSON.parse(cuerpo);
}

export async function subirFotosACloudinary(archivos) {
  const formData = new FormData();
  archivos.forEach((file) => formData.append("fotos", file));
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}/incidencias/subir-fotos`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
  });

  const cuerpo = await response.text();

  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }

  const data = JSON.parse(cuerpo);
  return data.urls;
}

export async function obtenerPuntosUsuario() {
  const token = localStorage.getItem("token");
  console.log("Token puntos:", token);
  const response = await fetch(`${API_BASE}/incidencias/puntos`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });

  const cuerpo = await response.text();

  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }

  const data = JSON.parse(cuerpo);
  return data.puntos ?? 0;
}

export async function obtenerInsigniasUsuario() {
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE}/insignias/mis-insignias`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });

  const cuerpo = await response.text();

  if (!response.ok) {
    throw new Error(extraerMensajeError(cuerpo, response.status));
  }

  return JSON.parse(cuerpo);
}
