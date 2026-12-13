package com.DisenoProductos.EcoSolido.Services;

import com.DisenoProductos.EcoSolido.Models.DTOs.InsigniaResponseDTO;
import com.DisenoProductos.EcoSolido.Models.Entities.InsigniaEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.UsuarioEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.UsuarioInsigniaEntity;
import com.DisenoProductos.EcoSolido.Repositories.InsigniaRepository;
import com.DisenoProductos.EcoSolido.Repositories.UsuarioInsigniaRepository;
import com.DisenoProductos.EcoSolido.Repositories.UsuarioRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Insignias por puntos acumulados. La empresa gana puntos cuando el ADMIN valida
 * sus reportes: 20 pts por kg de papel, cartón, PET, plástico duro y Tetra Pak,
 * y 50 pts por kg de vidrio y de latas o envases metálicos.
 */
@Service
public class InsigniaService {

    private final InsigniaRepository insigniaRepository;
    private final UsuarioInsigniaRepository usuarioInsigniaRepository;
    private final UsuarioRepository usuarioRepository;

    public InsigniaService(InsigniaRepository insigniaRepository,
                           UsuarioInsigniaRepository usuarioInsigniaRepository,
                           UsuarioRepository usuarioRepository) {
        this.insigniaRepository = insigniaRepository;
        this.usuarioInsigniaRepository = usuarioInsigniaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Insignias predefinidas (solo se crean si la tabla está vacía; para una BD que ya
    // tenía las insignias por incidencias, ejecutar Database/Script/03_Insignias_Por_Puntos.sql)
    @PostConstruct
    public void inicializarInsignias() {
        if (insigniaRepository.count() == 0) {
            crearInsignia("Primer Aporte", "🌱", 500,
                    "Tu empresa alcanzó 500 puntos con sus primeras entregas validadas de residuos reciclables.",
                    "Constancia digital de participación en el Programa RECICLA.");
            crearInsignia("Aliado del Reciclaje", "♻️", 1000,
                    "Tu empresa alcanzó 1000 puntos. Sus entregas ya aportan de forma constante a la meta del distrito.",
                    "Mención como empresa aliada en la web y redes sociales de la municipalidad.");
            crearInsignia("Empresa Comprometida", "🤝", 1500,
                    "Tu empresa alcanzó 1500 puntos. Su compromiso con la valorización de residuos es notable.",
                    "Distintivo físico \"Empresa Recicladora\" para exhibir en el local.");
            crearInsignia("Guardián Ambiental", "🛡️", 2000,
                    "Tu empresa alcanzó 2000 puntos. Es un referente de buenas prácticas ambientales en Carabayllo.",
                    "Propuesta: 5% de descuento en arbitrios municipales.");
            crearInsignia("Líder Verde", "🏆", 2500,
                    "Tu empresa alcanzó 2500 puntos. Lidera la valorización de residuos entre las empresas del distrito.",
                    "Propuesta: 10% de descuento en arbitrios + prioridad en capacitaciones ambientales.");
            crearInsignia("Embajador EcoSólido", "🌍", 3000,
                    "Tu empresa alcanzó 3000 puntos. Es embajadora del reciclaje y un ejemplo para la comunidad.",
                    "Propuesta: 15% de descuento en arbitrios + certificado de Embajador Ambiental.");
        }
    }

    private void crearInsignia(String nombre, String icono, int requisitoPuntos, String descripcion, String recompensa) {
        InsigniaEntity insignia = new InsigniaEntity();
        insignia.setNombre(nombre);
        insignia.setIcono(icono);
        insignia.setRequisitoPuntos(requisitoPuntos);
        insignia.setDescripcion(descripcion);
        insignia.setRecompensa(recompensa);
        insigniaRepository.save(insignia);
    }

    /** Las 6 insignias, de menor a mayor puntaje, indicando cuáles ya desbloqueó la empresa. */
    @Transactional(readOnly = true)
    public List<InsigniaResponseDTO> obtenerInsigniasDelUsuario(String nombreUsuario) {
        UsuarioEntity usuario = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        Map<Integer, UsuarioInsigniaEntity> desbloqueadas = usuarioInsigniaRepository
                .findByUsuario_IdUsuario(usuario.getIdUsuario()).stream()
                .collect(Collectors.toMap(ui -> ui.getInsignia().getIdInsignia(), ui -> ui));

        return insigniaRepository.findAllByOrderByRequisitoPuntosAsc().stream().map(insignia -> {
            UsuarioInsigniaEntity desbloqueada = desbloqueadas.get(insignia.getIdInsignia());
            return new InsigniaResponseDTO(
                    insignia.getIdInsignia(),
                    insignia.getNombre(),
                    insignia.getDescripcion(),
                    insignia.getIcono(),
                    insignia.getRequisitoPuntos(),
                    insignia.getRecompensa(),
                    desbloqueada != null,
                    desbloqueada != null ? desbloqueada.getFechaDesbloqueo() : null
            );
        }).collect(Collectors.toList());
    }

    /** Desbloquea las insignias cuyo puntaje ya alcanzó la empresa. Devuelve las nuevas. */
    @Transactional
    public List<InsigniaEntity> evaluarYDesbloquearInsignias(String nombreUsuario) {
        UsuarioEntity usuario = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        int puntos = usuario.getPuntos() == null ? 0 : usuario.getPuntos();

        Set<Integer> idsDesbloqueadas = usuarioInsigniaRepository.findByUsuario_IdUsuario(usuario.getIdUsuario())
                .stream()
                .map(ui -> ui.getInsignia().getIdInsignia())
                .collect(Collectors.toSet());

        List<InsigniaEntity> nuevasInsignias = new ArrayList<>();
        for (InsigniaEntity insignia : insigniaRepository.findAllByOrderByRequisitoPuntosAsc()) {
            if (!idsDesbloqueadas.contains(insignia.getIdInsignia()) && puntos >= insignia.getRequisitoPuntos()) {
                UsuarioInsigniaEntity ui = new UsuarioInsigniaEntity();
                ui.setUsuario(usuario);
                ui.setInsignia(insignia);
                usuarioInsigniaRepository.save(ui);
                nuevasInsignias.add(insignia);
            }
        }
        return nuevasInsignias;
    }
}
