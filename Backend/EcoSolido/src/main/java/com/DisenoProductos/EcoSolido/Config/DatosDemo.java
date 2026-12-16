package com.DisenoProductos.EcoSolido.Config;

import com.DisenoProductos.EcoSolido.Services.DemoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Restablece los datos de la demo al arrancar y cada día a las 4:00 (hora de Lima).
 * En el plan gratuito de Render el servidor se duerme y vuelve a arrancar, así que
 * en la práctica también se restablecen cada vez que despierta.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.demo.habilitado", havingValue = "true")
public class DatosDemo implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);
    private final DemoService demoService;

    public DatosDemo(DemoService demoService) {
        this.demoService = demoService;
    }

    @Override
    public void run(String... args) {
        restablecer();
    }

    @Scheduled(cron = "0 0 4 * * *", zone = "America/Lima")
    public void restablecer() {
        try {
            demoService.restablecer();
        } catch (Exception e) {
            // Un fallo de la demo no debe impedir que la aplicación arranque
            log.error("Modo demo: no se pudieron restablecer los datos de ejemplo", e);
        }
    }
}
