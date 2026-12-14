package com.DisenoProductos.EcoSolido.Services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LimitesCarabaylloTest {

    @Test
    void aceptaPuntosDeCarabayllo() {
        assertTrue(LimitesCarabayllo.contiene(-11.879, -77.042)); // Av. Universitaria
        assertTrue(LimitesCarabayllo.contiene(-11.865, -77.035)); // Av. Túpac Amaru km 18
    }

    @Test
    void rechazaPuntosFueraDeCarabayllo() {
        assertFalse(LimitesCarabayllo.contiene(-12.1219, -77.0297)); // Miraflores
        assertFalse(LimitesCarabayllo.contiene(-12.0464, -77.0428)); // Cercado de Lima
        assertFalse(LimitesCarabayllo.contiene(-13.16, -74.22));     // Ayacucho
    }

    @Test
    void rechazaCoordenadasVacias() {
        assertFalse(LimitesCarabayllo.contiene(null, -77.04));
        assertFalse(LimitesCarabayllo.contiene(-11.88, null));
    }
}
