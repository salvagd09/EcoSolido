package com.DisenoProductos.EcoSolido.Services;

import com.DisenoProductos.EcoSolido.Integrations.CloudinaryIntegration;
import com.DisenoProductos.EcoSolido.Models.Entities.ReceptorEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteFotoEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.UsuarioEntity;
import com.DisenoProductos.EcoSolido.Models.States.GiroNegocio;
import com.DisenoProductos.EcoSolido.Models.States.ReporteEstados;
import com.DisenoProductos.EcoSolido.Models.States.Rol;
import com.DisenoProductos.EcoSolido.Models.States.TipoComprobante;
import com.DisenoProductos.EcoSolido.Models.States.TipoResiduo;
import com.DisenoProductos.EcoSolido.Repositories.ReceptorRepository;
import com.DisenoProductos.EcoSolido.Repositories.ReporteValorizacionRepository;
import com.DisenoProductos.EcoSolido.Repositories.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Modo demo (para mostrar la app en un portafolio). Mantiene cuentas y datos ficticios:
 * una empresa y un administrador con acceso directo desde el login, y dos empresas más
 * para que el dashboard tenga rankings. {@link #restablecer()} borra todo lo que los
 * visitantes hayan cambiado en esas cuentas y vuelve a crear los datos de ejemplo.
 * Solo existe si app.demo.habilitado=true (variable DEMO_HABILITADA).
 */
@Service
@ConditionalOnProperty(name = "app.demo.habilitado", havingValue = "true")
public class DemoService {

    private static final Logger log = LoggerFactory.getLogger(DemoService.class);

    public static final String USUARIO_EMPRESA = "demo_empresa";
    public static final String USUARIO_ADMIN = "demo_admin";
    private static final String USUARIO_BODEGA = "demo_bodega";
    private static final String USUARIO_COLEGIO = "demo_colegio";
    private static final List<String> USUARIOS_DEMO =
            List.of(USUARIO_EMPRESA, USUARIO_ADMIN, USUARIO_BODEGA, USUARIO_COLEGIO);

    // Receptores que crea ReceptoresIniciales; las boletas de ejemplo los usan
    private static final String RUC_ASOCIACION = "20600000064";
    private static final String RUC_EORS = "20600000072";

    private final UsuarioRepository usuarioRepository;
    private final ReceptorRepository receptorRepository;
    private final ReporteValorizacionRepository reporteRepository;
    private final InsigniaService insigniaService;
    private final CloudinaryIntegration cloudinary;
    private final EntityManager em;
    private final String urlBase;

    public DemoService(UsuarioRepository usuarioRepository,
                       ReceptorRepository receptorRepository,
                       ReporteValorizacionRepository reporteRepository,
                       InsigniaService insigniaService,
                       CloudinaryIntegration cloudinary,
                       EntityManager em,
                       @Value("${app.demo.url-base}") String urlBase) {
        this.usuarioRepository = usuarioRepository;
        this.receptorRepository = receptorRepository;
        this.reporteRepository = reporteRepository;
        this.insigniaService = insigniaService;
        this.cloudinary = cloudinary;
        this.em = em;
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
    }

    /** Usuario demo para entrar con un rol, sin contraseña. */
    @Transactional(readOnly = true)
    public UsuarioEntity usuarioParaRol(Rol rol) {
        String nombre = rol == Rol.ADMIN ? USUARIO_ADMIN : USUARIO_EMPRESA;
        return usuarioRepository.findByNombreUsuario(nombre)
                .orElseThrow(() -> new IllegalStateException("Los datos de la demo todavía no están listos"));
    }

    @Transactional
    public void restablecer() {
        borrarDatosDeVisitantes();

        ReceptorEntity asociacion = receptor(RUC_ASOCIACION);
        ReceptorEntity eors = receptor(RUC_EORS);
        if (asociacion == null || eors == null) {
            log.warn("Modo demo: faltan los receptores {} y {}; no se crean datos de ejemplo", RUC_ASOCIACION, RUC_EORS);
            return;
        }

        UsuarioEntity empresa = usuario(USUARIO_EMPRESA, Rol.EMPRESA, "Lucía", "Ramos (demo)", "20999000011",
                "EMPRESA DEMO ECOSOLIDO S.A.C.", GiroNegocio.RESTAURANTE, "900000011",
                -11.8721, -77.0402, "Av. Túpac Amaru 3200, Carabayllo (dirección ficticia)");
        usuario(USUARIO_ADMIN, Rol.ADMIN, "Administrador", "Municipal (demo)", null,
                null, null, "900000012", null, null, null);
        UsuarioEntity bodega = usuario(USUARIO_BODEGA, Rol.EMPRESA, "Jorge", "Salas (demo)", "20999000021",
                "BODEGA DEMO SAN PEDRO E.I.R.L.", GiroNegocio.COMERCIO, "900000021",
                -11.8580, -77.0310, "Jr. San Pedro 150, Carabayllo (dirección ficticia)");
        UsuarioEntity colegio = usuario(USUARIO_COLEGIO, Rol.EMPRESA, "Rosa", "Medina (demo)", "20999000031",
                "COLEGIO DEMO LOS OLIVOS S.A.C.", GiroNegocio.INSTITUCION_EDUCATIVA, "900000031",
                -11.8885, -77.0455, "Av. Universitaria 8800, Carabayllo (dirección ficticia)");

        LocalDate hoy = LocalDate.now();
        List<ReporteValorizacionEntity> reportes = new ArrayList<>();
        int n = 1; // número de comprobante (serie B900 o F900, únicos por receptor)

        // Historial de los últimos 6 meses, ya revisado por el administrador.
        // La empresa demo queda con 1890 pts (3 insignias): al validar su boleta pendiente
        // de cartón (+370 pts) desbloquea la cuarta, que es lo que se quiere mostrar en la demo.
        Object[][] historialEmpresa = {
                {170, TipoResiduo.CARTON, "10.00"}, {150, TipoResiduo.PAPEL, "14.50"},
                {128, TipoResiduo.VIDRIO, "5.00"}, {110, TipoResiduo.PET, "8.25"},
                {95, TipoResiduo.CARTON, "9.40"}, {70, TipoResiduo.METAL_ENVASES, "3.20"},
                {52, TipoResiduo.PAPEL, "12.00"}, {35, TipoResiduo.TETRAPAK, "4.80"},
                {20, TipoResiduo.CARTON, "8.75"}, {12, TipoResiduo.PLASTICO_DURO, "6.30"},
        };
        for (Object[] h : historialEmpresa) {
            reportes.add(validado(empresa, n % 2 == 0 ? eors : asociacion, hoy.minusDays((int) h[0]),
                    (TipoResiduo) h[1], h[2].toString(), n++));
        }
        reportes.add(observado(empresa, asociacion, hoy.minusDays(60), TipoResiduo.PET, "14.00", n++,
                "El peso de la boleta (4.00 kg) no coincide con el declarado. Registre de nuevo la entrega con el peso correcto."));
        reportes.add(observado(empresa, eors, hoy.minusDays(25), TipoResiduo.VIDRIO, "9.00", n++,
                "La foto del comprobante no se lee. Vuelva a registrar la entrega con una foto nítida."));

        Object[][] historialBodega = {
                {160, TipoResiduo.CARTON, "35.00"}, {120, TipoResiduo.PET, "12.50"},
                {90, TipoResiduo.CARTON, "28.00"}, {45, TipoResiduo.METAL_ENVASES, "7.20"},
                {15, TipoResiduo.PAPEL, "18.00"},
        };
        for (Object[] h : historialBodega) {
            reportes.add(validado(bodega, asociacion, hoy.minusDays((int) h[0]), (TipoResiduo) h[1], h[2].toString(), n++));
        }
        Object[][] historialColegio = {
                {140, TipoResiduo.PAPEL, "48.00"}, {100, TipoResiduo.PAPEL, "40.50"},
                {65, TipoResiduo.PLASTICO_DURO, "11.00"}, {30, TipoResiduo.TETRAPAK, "6.40"},
        };
        for (Object[] h : historialColegio) {
            reportes.add(validado(colegio, eors, hoy.minusDays((int) h[0]), (TipoResiduo) h[1], h[2].toString(), n++));
        }

        // Pendientes de revisión, con foto, para probar la verificación con IA:
        // 101-103 coinciden con su boleta, 104 tiene otro peso y la última no es un comprobante
        reportes.add(conFoto(pendiente(empresa, asociacion, LocalDate.of(2026, 12, 1), TipoResiduo.CARTON, "18.50", 101,
                ReporteEstados.PENDIENTE), "boleta_demo_B900-101.jpg"));
        reportes.add(conFoto(pendiente(empresa, asociacion, LocalDate.of(2026, 12, 3), TipoResiduo.PAPEL, "32.00", 102,
                ReporteEstados.EN_PROCESO), "boleta_demo_B900-102.jpg"));
        reportes.add(conFoto(pendiente(bodega, asociacion, LocalDate.of(2026, 12, 5), TipoResiduo.VIDRIO, "15.00", 103,
                ReporteEstados.PENDIENTE), "boleta_demo_B900-103.jpg"));
        reportes.add(conFoto(pendiente(colegio, asociacion, LocalDate.of(2026, 12, 7), TipoResiduo.PET, "9.80", 104,
                ReporteEstados.EN_PROCESO), "boleta_demo_B900-104.jpg"));
        reportes.add(conFoto(pendiente(empresa, asociacion, LocalDate.of(2026, 12, 9), TipoResiduo.METAL_ENVASES, "6.00", 105,
                ReporteEstados.PENDIENTE), "foto_demo_no_es_comprobante.jpg"));

        reporteRepository.saveAll(reportes);

        // Puntos = suma de lo validado; con ellos se desbloquean las insignias
        for (UsuarioEntity u : List.of(empresa, bodega, colegio)) {
            int puntos = reportes.stream()
                    .filter(r -> r.getEmpresa() == u && r.getPuntosOtorgados() != null)
                    .mapToInt(ReporteValorizacionEntity::getPuntosOtorgados).sum();
            u.setPuntos(puntos);
            usuarioRepository.save(u);
            insigniaService.evaluarYDesbloquearInsignias(u.getNombreUsuario());
        }
        log.info("Modo demo: datos de ejemplo restablecidos ({} reportes)", reportes.size());
    }

    /** Borra reportes, fotos e insignias de las cuentas demo (incluido lo que subieron los visitantes). */
    private void borrarDatosDeVisitantes() {
        List<String> publicIds = em.createQuery("""
                        SELECT f.publicId FROM ReporteFotoEntity f
                        WHERE f.reporte.empresa.nombreUsuario IN :usuarios AND f.publicId IS NOT NULL""", String.class)
                .setParameter("usuarios", USUARIOS_DEMO).getResultList();
        for (String publicId : publicIds) {
            try {
                cloudinary.eliminar(publicId);
            } catch (Exception e) {
                log.warn("Modo demo: no se pudo borrar la foto {} de Cloudinary: {}", publicId, e.getMessage());
            }
        }
        em.createQuery("""
                        DELETE FROM ReporteFotoEntity f WHERE f.reporte.idReporte IN
                        (SELECT r.idReporte FROM ReporteValorizacionEntity r WHERE r.empresa.nombreUsuario IN :usuarios)""")
                .setParameter("usuarios", USUARIOS_DEMO).executeUpdate();
        em.createQuery("""
                        DELETE FROM ReporteValorizacionEntity r WHERE r.empresa.idUsuario IN
                        (SELECT u.idUsuario FROM UsuarioEntity u WHERE u.nombreUsuario IN :usuarios)""")
                .setParameter("usuarios", USUARIOS_DEMO).executeUpdate();
        em.createQuery("""
                        DELETE FROM UsuarioInsigniaEntity ui WHERE ui.usuario.idUsuario IN
                        (SELECT u.idUsuario FROM UsuarioEntity u WHERE u.nombreUsuario IN :usuarios)""")
                .setParameter("usuarios", USUARIOS_DEMO).executeUpdate();
        em.flush();
        em.clear();
    }

    private ReceptorEntity receptor(String ruc) {
        return receptorRepository.findByRuc(ruc).orElse(null);
    }

    /** Crea la cuenta demo o la devuelve a sus datos originales. Su contraseña es aleatoria: se entra solo con el botón demo. */
    private UsuarioEntity usuario(String nombreUsuario, Rol rol, String nombre, String apellido, String ruc,
                                  String razonSocial, GiroNegocio giro, String telefono,
                                  Double latitud, Double longitud, String direccion) {
        UsuarioEntity u = usuarioRepository.findByNombreUsuario(nombreUsuario).orElseGet(UsuarioEntity::new);
        u.setNombreUsuario(nombreUsuario);
        u.setRol(rol);
        u.setNombreCompleto(nombre);
        u.setApellidoCompleto(apellido);
        u.setRuc(ruc);
        u.setRazonSocial(razonSocial);
        u.setGiro(giro);
        u.setTelefono(telefono);
        u.setCorreoElectronico(nombreUsuario + "@ecosolido.demo");
        u.setContrasena(UUID.randomUUID().toString());
        u.setPreguntaSeguridad("Cuenta de demostración");
        u.setRespuestaPregunta(UUID.randomUUID().toString());
        u.setLatitud(latitud);
        u.setLongitud(longitud);
        u.setDireccionTexto(direccion);
        u.setPuntos(0);
        return usuarioRepository.save(u);
    }

    private ReporteValorizacionEntity base(UsuarioEntity empresa, ReceptorEntity receptor, LocalDate fecha,
                                           TipoResiduo tipo, String peso, int numero, ReporteEstados estado) {
        ReporteValorizacionEntity r = new ReporteValorizacionEntity();
        r.setEmpresa(empresa);
        r.setReceptor(receptor);
        r.setFechaEntrega(fecha);
        r.setTipoResiduo(tipo);
        r.setPesoKg(new BigDecimal(peso));
        boolean factura = numero % 3 == 0 && numero < 100;
        r.setTipoComprobante(factura ? TipoComprobante.FACTURA : TipoComprobante.BOLETA);
        r.setSerie(factura ? "F900" : "B900");
        r.setNumero(String.valueOf(numero));
        r.setDeclaraNoProceso(false);
        r.setEstado(estado);
        r.setFechaRegistro(fecha.plusDays(1).atTime(10, 30));
        return r;
    }

    private ReporteValorizacionEntity validado(UsuarioEntity empresa, ReceptorEntity receptor, LocalDate fecha,
                                               TipoResiduo tipo, String peso, int numero) {
        ReporteValorizacionEntity r = base(empresa, receptor, fecha, tipo, peso, numero, ReporteEstados.VALIDADO);
        r.setPuntosOtorgados(tipo.calcularPuntos(r.getPesoKg()));
        return r;
    }

    private ReporteValorizacionEntity observado(UsuarioEntity empresa, ReceptorEntity receptor, LocalDate fecha,
                                                TipoResiduo tipo, String peso, int numero, String motivo) {
        ReporteValorizacionEntity r = base(empresa, receptor, fecha, tipo, peso, numero, ReporteEstados.OBSERVADO);
        r.setMotivoObservacion(motivo);
        return r;
    }

    private ReporteValorizacionEntity pendiente(UsuarioEntity empresa, ReceptorEntity receptor, LocalDate fecha,
                                                TipoResiduo tipo, String peso, int numero, ReporteEstados estado) {
        return base(empresa, receptor, fecha, tipo, peso, numero, estado);
    }

    private ReporteValorizacionEntity conFoto(ReporteValorizacionEntity r, String archivo) {
        r.agregarFoto(new ReporteFotoEntity(urlBase + "/demo/fotos/" + archivo, null));
        return r;
    }
}
