package com.DisenoProductos.EcoSolido.Controllers;

import com.DisenoProductos.EcoSolido.Models.DTOs.LoginResponseDTO;
import com.DisenoProductos.EcoSolido.Models.Entities.UsuarioEntity;
import com.DisenoProductos.EcoSolido.Models.States.Rol;
import com.DisenoProductos.EcoSolido.Security.JwtUtil;
import com.DisenoProductos.EcoSolido.Services.DemoService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Acceso directo a las cuentas demo, sin contraseña. Solo existe con app.demo.habilitado=true. */
@RestController
@RequestMapping("/demo")
@ConditionalOnProperty(name = "app.demo.habilitado", havingValue = "true")
public class DemoController {

    private final DemoService demoService;
    private final JwtUtil jwtUtil;

    public DemoController(DemoService demoService, JwtUtil jwtUtil) {
        this.demoService = demoService;
        this.jwtUtil = jwtUtil;
    }

    /** rol: "empresa" o "admin". */
    @PostMapping("/entrar/{rol}")
    public ResponseEntity<?> entrar(@PathVariable String rol) {
        Rol destino = switch (rol.toLowerCase()) {
            case "empresa" -> Rol.EMPRESA;
            case "admin" -> Rol.ADMIN;
            default -> null;
        };
        if (destino == null) {
            return ResponseEntity.badRequest().body("Rol de demo no válido: use 'empresa' o 'admin'");
        }
        try {
            UsuarioEntity u = demoService.usuarioParaRol(destino);
            String token = jwtUtil.generarToken(u.getNombreUsuario());
            return ResponseEntity.ok(new LoginResponseDTO(token, u.getNombreUsuario(), u.getRol(), u.getPuntos(), u.getGiro()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(e.getMessage());
        }
    }
}
