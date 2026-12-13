package com.DisenoProductos.EcoSolido.Services;

import com.DisenoProductos.EcoSolido.Integrations.CloudinaryIntegration;
import com.DisenoProductos.EcoSolido.Integrations.ValidadorRUC;
import com.DisenoProductos.EcoSolido.Models.DTOs.CambiarEstadoReporteDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.MetricasReportesDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.PerfilEmpresaDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.ReceptorResponseDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.ReporteRequestDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.ReporteResponseDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO;
import com.DisenoProductos.EcoSolido.Models.Entities.ReceptorEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteFotoEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.UsuarioEntity;
import com.DisenoProductos.EcoSolido.Models.States.ReporteEstados;
import com.DisenoProductos.EcoSolido.Models.States.Rol;
import com.DisenoProductos.EcoSolido.Repositories.ReceptorRepository;
import com.DisenoProductos.EcoSolido.Repositories.ReporteValorizacionRepository;
import com.DisenoProductos.EcoSolido.Repositories.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ReporteValorizacionService {
    private static final Logger log = LoggerFactory.getLogger(ReporteValorizacionService.class);
    private static final int MAX_FOTOS = 2;
    static final String MENSAJE_DUPLICADO =
            "Este comprobante ya fue registrado para ese receptor. No se puede reportar dos veces la misma entrega.";

    private final ReporteValorizacionRepository reporteRepository;
    private final ReceptorRepository receptorRepository;
    private final UsuarioRepository usuarioRepository;
    private final CloudinaryIntegration cloudinaryIntegration;
    private final ValidadorRUC validadorRUC;
    private final InsigniaService insigniaService;
    private final VerificacionIAService verificacionIAService;

    public ReporteValorizacionService(ReporteValorizacionRepository reporteRepository,
                                      ReceptorRepository receptorRepository,
                                      UsuarioRepository usuarioRepository,
                                      CloudinaryIntegration cloudinaryIntegration,
                                      ValidadorRUC validadorRUC,
                                      InsigniaService insigniaService,
                                      VerificacionIAService verificacionIAService) {
        this.insigniaService = insigniaService;
        this.verificacionIAService = verificacionIAService;
        this.reporteRepository = reporteRepository;
        this.receptorRepository = receptorRepository;
        this.usuarioRepository = usuarioRepository;
        this.cloudinaryIntegration = cloudinaryIntegration;
        this.validadorRUC = validadorRUC;
    }

    @Transactional(readOnly = true)
    public List<ReceptorResponseDTO> listarReceptoresActivos() {
        return receptorRepository.findByActivoTrueOrderByRazonSocialAsc().stream()
                .map(ReceptorResponseDTO::desde)
                .toList();
    }

    /** Giro actual según la base de datos: el formulario lo usa para mostrar la declaración. */
    @Transactional(readOnly = true)
    public PerfilEmpresaDTO obtenerPerfilEmpresa(String nombreUsuario) {
        UsuarioEntity usuario = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new ReporteInvalidoException("Usuario no encontrado"));
        return new PerfilEmpresaDTO(
                usuario.getRazonSocial(),
                usuario.getGiro() == null ? null : usuario.getGiro().name(),
                usuario.getGiro() != null && usuario.getGiro().requiereDeclaracion());
    }

    /** Reportes de la empresa con sesión iniciada, del más reciente al más antiguo. */
    @Transactional(readOnly = true)
    public List<ReporteResponseDTO> listarMisReportes(String nombreUsuario) {
        return reporteRepository.findByEmpresa_NombreUsuarioOrderByFechaRegistroDescIdReporteDesc(nombreUsuario).stream()
                .map(ReporteResponseDTO::desde)
                .toList();
    }

    /** Cantidad de reportes por estado y kg acumulados de la empresa con sesión iniciada. */
    @Transactional(readOnly = true)
    public MetricasReportesDTO obtenerMetricas(String nombreUsuario) {
        long pendientes = 0, enProceso = 0, validados = 0, observados = 0;
        BigDecimal kgValidados = BigDecimal.ZERO, kgPorRevisar = BigDecimal.ZERO;
        for (Object[] fila : reporteRepository.resumirPorEstado(nombreUsuario)) {
            ReporteEstados estado = (ReporteEstados) fila[0];
            long cantidad = ((Number) fila[1]).longValue();
            BigDecimal kg = new BigDecimal(fila[2].toString());
            switch (estado) {
                case PENDIENTE -> { pendientes = cantidad; kgPorRevisar = kgPorRevisar.add(kg); }
                case EN_PROCESO -> { enProceso = cantidad; kgPorRevisar = kgPorRevisar.add(kg); }
                case VALIDADO -> { validados = cantidad; kgValidados = kg; }
                case OBSERVADO -> observados = cantidad;
            }
        }
        return new MetricasReportesDTO(pendientes + enProceso + validados + observados,
                pendientes, enProceso, validados, observados, kgValidados, kgPorRevisar);
    }

    /** Todos los reportes de todas las empresas. Solo ADMIN. */
    @Transactional(readOnly = true)
    public List<ReporteResponseDTO> listarTodos(String nombreUsuario) {
        exigirAdmin(nombreUsuario);
        return reporteRepository.findAllByOrderByFechaRegistroDescIdReporteDesc().stream()
                .map(ReporteResponseDTO::desde)
                .toList();
    }

    /**
     * El ADMIN revisa un reporte: PENDIENTE -> EN_PROCESO -> VALIDADO u OBSERVADO.
     * Al observar es obligatorio indicar el motivo, que la empresa ve en su Seguimiento.
     */
    @Transactional
    public ReporteResponseDTO cambiarEstado(Integer idReporte, CambiarEstadoReporteDTO dto, String nombreUsuario) {
        exigirAdmin(nombreUsuario);
        ReporteValorizacionEntity reporte = reporteRepository.buscarParaActualizar(idReporte)
                .orElseThrow(() -> new ReporteNoEncontradoException("No existe el reporte " + idReporte));

        ReporteEstados actual = reporte.getEstado();
        ReporteEstados nuevo = dto.estado();
        if (!actual.puedeCambiarA(nuevo)) {
            throw new EstadoReporteException("No se puede pasar un reporte de " + actual + " a " + nuevo);
        }

        if (nuevo == ReporteEstados.OBSERVADO) {
            String motivo = dto.motivo() == null ? "" : dto.motivo().trim();
            if (motivo.length() < 5) {
                throw new ReporteInvalidoException("Indique el motivo de la observación (mínimo 5 caracteres)");
            }
            reporte.setMotivoObservacion(motivo);
        } else {
            reporte.setMotivoObservacion(null);
        }
        reporte.setEstado(nuevo);

        // Al validar, la empresa gana puntos por los kg entregados (20 o 50 pts/kg según el residuo)
        int puntos = 0;
        if (nuevo == ReporteEstados.VALIDADO) {
            puntos = reporte.getTipoResiduo().calcularPuntos(reporte.getPesoKg());
            reporte.setPuntosOtorgados(puntos);
        }
        ReporteResponseDTO respuesta = ReporteResponseDTO.desde(reporteRepository.save(reporte));

        if (puntos > 0) {
            UsuarioEntity empresa = reporte.getEmpresa();
            usuarioRepository.sumarPuntos(empresa.getIdUsuario(), puntos);
            insigniaService.evaluarYDesbloquearInsignias(empresa.getNombreUsuario());
        }
        log.info("ADMIN {} cambió el reporte {} de {} a {} (+{} pts)", nombreUsuario, idReporte, actual, nuevo, puntos);
        return respuesta;
    }

    /** ADMIN: compara con IA lo declarado en el reporte con lo que se lee en la foto del comprobante. */
    public VerificacionIADTO verificarConIA(Integer idReporte, String nombreUsuario) {
        exigirAdmin(nombreUsuario);
        return verificacionIAService.verificar(idReporte);
    }

    private void exigirAdmin(String nombreUsuario) {
        UsuarioEntity usuario = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new AccesoDenegadoException("Usuario no encontrado"));
        if (usuario.getRol() != Rol.ADMIN) {
            throw new AccesoDenegadoException("Solo el administrador puede gestionar los reportes");
        }
    }

    @Transactional
    public ReporteResponseDTO registrar(ReporteRequestDTO dto, List<MultipartFile> fotos,
                                        List<String> urlsFotos, String nombreUsuario) {
        // 1. Quién reporta: solo empresas, con giro definido
        UsuarioEntity empresa = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new ReporteInvalidoException("Usuario no encontrado"));
        if (empresa.getRol() != Rol.EMPRESA) {
            throw new ReporteInvalidoException("Solo las empresas pueden registrar reportes de entrega");
        }
        if (empresa.getGiro() == null) {
            throw new ReporteInvalidoException("Complete el giro de su negocio antes de registrar reportes");
        }
        if (empresa.getGiro().requiereDeclaracion() && !dto.isDeclaraNoProceso()) {
            throw new ReporteInvalidoException(
                    "Debe declarar que el residuo proviene de oficina o del consumo del personal, no del proceso productivo");
        }

        // 2. Fotos del comprobante (1 o 2)
        List<MultipartFile> archivos = fotos == null ? List.of()
                : fotos.stream().filter(f -> f != null && !f.isEmpty()).toList();
        List<String> urls = urlsFotos == null ? List.of()
                : urlsFotos.stream().filter(u -> u != null && !u.isBlank()).toList();
        int totalFotos = archivos.isEmpty() ? urls.size() : archivos.size();
        if (totalFotos == 0) {
            throw new ReporteInvalidoException("Adjunte la foto del comprobante");
        }
        if (totalFotos > MAX_FOTOS) {
            throw new ReporteInvalidoException("Puede adjuntar como máximo " + MAX_FOTOS + " fotos");
        }
        for (MultipartFile archivo : archivos) {
            String tipo = archivo.getContentType();
            if (tipo == null || !tipo.startsWith("image/")) {
                throw new ReporteInvalidoException("Solo se aceptan imágenes como foto del comprobante");
            }
        }

        // 3. Receptor autorizado
        ReceptorEntity receptor = receptorRepository.findById(dto.getReceptorId())
                .filter(ReceptorEntity::isActivo)
                .orElseThrow(() -> new ReporteInvalidoException("El receptor seleccionado no está autorizado"));

        // 4. Comprobante: normalizar y evitar duplicados (regla "comprobante único")
        String serie = dto.getSerie().trim().toUpperCase();
        String numero = normalizarNumero(dto.getNumero());
        if (reporteRepository.existsByReceptor_IdReceptorAndTipoComprobanteAndSerieAndNumero(
                receptor.getIdReceptor(), dto.getTipoComprobante(), serie, numero)) {
            throw new DuplicateIncidentException(MENSAJE_DUPLICADO);
        }
        ComprobanteDTO comprobante = validadorRUC.verificarComprobante(receptor.getRuc(), serie, numero);
        if (!comprobante.existe()) {
            throw new ReporteInvalidoException(comprobante.mensaje());
        }

        // 5. Armar el reporte
        ReporteValorizacionEntity reporte = new ReporteValorizacionEntity();
        reporte.setEmpresa(empresa);
        reporte.setReceptor(receptor);
        reporte.setFechaEntrega(dto.getFechaEntrega());
        reporte.setTipoResiduo(dto.getTipoResiduo());
        reporte.setPesoKg(dto.getPesoKg());
        reporte.setTipoComprobante(dto.getTipoComprobante());
        reporte.setSerie(serie);
        reporte.setNumero(numero);
        String observaciones = dto.getObservaciones() == null ? null : dto.getObservaciones().trim();
        reporte.setObservaciones(observaciones == null || observaciones.isEmpty() ? null : observaciones);
        reporte.setDeclaraNoProceso(dto.isDeclaraNoProceso());
        reporte.setEstado(ReporteEstados.PENDIENTE);

        // 6. Fotos: se suben al final, cuando todo lo demás ya es válido
        List<String> publicIdsSubidos = new ArrayList<>();
        if (!archivos.isEmpty()) {
            try {
                for (MultipartFile archivo : archivos) {
                    Map<?, ?> resultado = cloudinaryIntegration.subir(archivo);
                    String publicId = (String) resultado.get("public_id");
                    publicIdsSubidos.add(publicId);
                    reporte.agregarFoto(new ReporteFotoEntity((String) resultado.get("secure_url"), publicId));
                }
            } catch (IOException | RuntimeException e) {
                log.error("Error al subir la foto del comprobante a Cloudinary", e);
                eliminarFotos(publicIdsSubidos);
                throw new IllegalStateException("No se pudo subir la foto del comprobante. Intente nuevamente en unos minutos.");
            }
        } else {
            urls.forEach(url -> reporte.agregarFoto(new ReporteFotoEntity(url, null)));
        }
        try {
            ReporteValorizacionEntity guardado = reporteRepository.saveAndFlush(reporte);
            return ReporteResponseDTO.desde(guardado);
        } catch (DataIntegrityViolationException e) {
            // Dos envíos simultáneos del mismo comprobante: lo frena la restricción única de la BD
            eliminarFotos(publicIdsSubidos);
            throw new DuplicateIncidentException(MENSAJE_DUPLICADO);
        } catch (RuntimeException e) {
            eliminarFotos(publicIdsSubidos);
            throw e;
        }
    }

    /** "00001234" y "1234" son el mismo comprobante. */
    static String normalizarNumero(String numero) {
        String limpio = numero.trim().replaceFirst("^0+(?=\\d)", "");
        if (limpio.equals("0")) {
            throw new ReporteInvalidoException("El número del comprobante no puede ser 0");
        }
        return limpio;
    }

    private void eliminarFotos(List<String> publicIds) {
        for (String publicId : publicIds) {
            try {
                cloudinaryIntegration.eliminar(publicId);
            } catch (Exception e) {
                log.warn("No se pudo eliminar la foto {} de Cloudinary: {}", publicId, e.getMessage());
            }
        }
    }
}
