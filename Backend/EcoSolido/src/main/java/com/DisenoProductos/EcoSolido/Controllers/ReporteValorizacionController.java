package com.DisenoProductos.EcoSolido.Controllers;

import com.DisenoProductos.EcoSolido.Models.DTOs.CambiarEstadoReporteDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.MetricasReportesDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.ReporteRequestDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.ReporteResponseDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO;
import com.DisenoProductos.EcoSolido.Services.ReporteValorizacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/reportes")
public class ReporteValorizacionController {
    private final ReporteValorizacionService reporteService;

    public ReporteValorizacionController(ReporteValorizacionService reporteService) {
        this.reporteService = reporteService;
    }

    /** Receptores autorizados para el selector del formulario. */
    @GetMapping("/receptores")
    public ResponseEntity<?> listarReceptores() {
        return ResponseEntity.ok(reporteService.listarReceptoresActivos());
    }

    /** Giro de la empresa con sesión iniciada (y si debe aceptar la declaración de manufactura). */
    @GetMapping("/perfil-empresa")
    public ResponseEntity<?> perfilEmpresa(Authentication authentication) {
        return ResponseEntity.ok(reporteService.obtenerPerfilEmpresa(authentication.getName()));
    }

    /** Reportes de la empresa con sesión iniciada (pantalla "Seguimiento de Reportes"). */
    @GetMapping("/mis-reportes")
    public ResponseEntity<List<ReporteResponseDTO>> misReportes(Authentication authentication) {
        return ResponseEntity.ok(reporteService.listarMisReportes(authentication.getName()));
    }

    /** Totales por estado y kg acumulados de la empresa con sesión iniciada. */
    @GetMapping("/metricas")
    public ResponseEntity<MetricasReportesDTO> metricas(Authentication authentication) {
        return ResponseEntity.ok(reporteService.obtenerMetricas(authentication.getName()));
    }

    /** ADMIN: todos los reportes de todas las empresas (pantalla "Gestión de Reportes"). */
    @GetMapping("/admin")
    public ResponseEntity<List<ReporteResponseDTO>> todos(Authentication authentication) {
        return ResponseEntity.ok(reporteService.listarTodos(authentication.getName()));
    }

    /** ADMIN: cambia el estado de un reporte. Body: {"estado": "EN_PROCESO" | "VALIDADO" | "OBSERVADO", "motivo": "..."} */
    @PatchMapping("/{idReporte}/estado")
    public ResponseEntity<ReporteResponseDTO> cambiarEstado(
            @PathVariable Integer idReporte,
            @RequestBody @Valid CambiarEstadoReporteDTO cambio,
            Authentication authentication) {
        return ResponseEntity.ok(reporteService.cambiarEstado(idReporte, cambio, authentication.getName()));
    }

    /**
     * ADMIN: la IA lee la foto del comprobante y la compara con lo declarado.
     * Es solo una ayuda: responde 503 si Hugging Face no está disponible.
     */
    @PostMapping("/{idReporte}/verificar-ia")
    public ResponseEntity<VerificacionIADTO> verificarConIA(@PathVariable Integer idReporte, Authentication authentication) {
        return ResponseEntity.ok(reporteService.verificarConIA(idReporte, authentication.getName()));
    }

    /**
     * Registra una entrega. Multipart con:
     * - "reporte": JSON con los datos (ReporteRequestDTO)
     * - "fotos": archivos del comprobante, o "urlsFotos": URLs ya subidas a Cloudinary
     */
    @PostMapping("/registrar")
    public ResponseEntity<ReporteResponseDTO> registrar(
            @RequestPart("reporte") @Valid ReporteRequestDTO reporte,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> fotos,
            @RequestParam(value = "urlsFotos", required = false) List<String> urlsFotos,
            Authentication authentication) {
        ReporteResponseDTO creado = reporteService.registrar(reporte, fotos, urlsFotos, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}
