package com.DisenoProductos.EcoSolido.Services;

import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteLeidoDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO.CampoVerificado;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO.EstadoCampo;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO.Resultado;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Models.States.TipoResiduo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Compara un reporte con los datos que la IA leyó de su comprobante. Sin dependencias: fácil de probar. */
public final class ComparadorComprobante {

    /** Diferencia de peso aceptada: 2 % de lo declarado, y como mínimo 0.5 kg. */
    private static final BigDecimal TOLERANCIA_RELATIVA = new BigDecimal("0.02");
    private static final BigDecimal TOLERANCIA_MINIMA_KG = new BigDecimal("0.5");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private ComparadorComprobante() {}

    public static VerificacionIADTO comparar(ReporteValorizacionEntity reporte, ComprobanteLeidoDTO leido) {
        LocalDateTime ahora = LocalDateTime.now();
        if (!leido.esComprobante()) {
            return new VerificacionIADTO(Resultado.NO_ES_COMPROBANTE,
                    "La imagen no parece un comprobante de pago. Revise la foto antes de decidir.", List.of(), ahora);
        }

        List<CampoVerificado> campos = new ArrayList<>();
        campos.add(texto("Comprobante", reporte.getTipoComprobante().name(), leido.tipoComprobante()));
        campos.add(texto("RUC receptor", reporte.getReceptor().getRuc(), soloDigitos(leido.rucEmisor())));
        campos.add(texto("Serie", reporte.getSerie(), leido.serie()));
        campos.add(numero(reporte.getNumero(), leido.numero()));
        campos.add(fecha(reporte.getFechaEntrega(), leido.fecha()));
        campos.add(peso(reporte.getPesoKg(), leido.pesoKg()));
        campos.add(residuo(reporte.getTipoResiduo(), leido.tipoResiduo()));

        long coinciden = campos.stream().filter(c -> c.estado() == EstadoCampo.COINCIDE).count();
        long noCoinciden = campos.stream().filter(c -> c.estado() == EstadoCampo.NO_COINCIDE).count();
        long noEncontrados = campos.size() - coinciden - noCoinciden;

        Resultado resultado;
        String resumen;
        if (coinciden == 0 && noCoinciden == 0) {
            resultado = Resultado.ILEGIBLE;
            resumen = "La IA no pudo leer los datos del comprobante. Revise la foto manualmente.";
        } else if (noCoinciden > 0) {
            resultado = Resultado.REVISAR;
            resumen = noCoinciden + (noCoinciden == 1 ? " dato no coincide" : " datos no coinciden")
                    + " con lo declarado por la empresa. Revise la foto antes de validar.";
        } else {
            resultado = Resultado.COINCIDE;
            resumen = coinciden + " de " + campos.size() + " datos coinciden con lo declarado"
                    + (noEncontrados > 0 ? " (" + noEncontrados + " no se encontraron en la foto)." : ".");
        }
        return new VerificacionIADTO(resultado, resumen, campos, ahora);
    }

    private static CampoVerificado texto(String campo, String declarado, String leido) {
        if (vacio(leido)) return new CampoVerificado(campo, declarado, null, EstadoCampo.NO_ENCONTRADO);
        boolean igual = declarado.trim().equalsIgnoreCase(leido.trim());
        return new CampoVerificado(campo, declarado, leido.trim().toUpperCase(), igual ? EstadoCampo.COINCIDE : EstadoCampo.NO_COINCIDE);
    }

    /** "0001234" y "1234" son el mismo número de comprobante. */
    private static CampoVerificado numero(String declarado, String leido) {
        String digitos = soloDigitos(leido);
        if (vacio(digitos)) return new CampoVerificado("Número", declarado, null, EstadoCampo.NO_ENCONTRADO);
        boolean igual = sinCerosIzquierda(declarado).equals(sinCerosIzquierda(digitos));
        return new CampoVerificado("Número", declarado, digitos, igual ? EstadoCampo.COINCIDE : EstadoCampo.NO_COINCIDE);
    }

    private static CampoVerificado fecha(LocalDate declarada, LocalDate leida) {
        String texto = declarada.format(FORMATO_FECHA);
        if (leida == null) return new CampoVerificado("Fecha", texto, null, EstadoCampo.NO_ENCONTRADO);
        return new CampoVerificado("Fecha", texto, leida.format(FORMATO_FECHA),
                declarada.equals(leida) ? EstadoCampo.COINCIDE : EstadoCampo.NO_COINCIDE);
    }

    private static CampoVerificado peso(BigDecimal declarado, BigDecimal leido) {
        String texto = declarado.stripTrailingZeros().toPlainString() + " kg";
        if (leido == null) return new CampoVerificado("Peso", texto, null, EstadoCampo.NO_ENCONTRADO);
        BigDecimal tolerancia = declarado.multiply(TOLERANCIA_RELATIVA).max(TOLERANCIA_MINIMA_KG);
        boolean igual = declarado.subtract(leido).abs().compareTo(tolerancia) <= 0;
        return new CampoVerificado("Peso", texto, leido.stripTrailingZeros().toPlainString() + " kg",
                igual ? EstadoCampo.COINCIDE : EstadoCampo.NO_COINCIDE);
    }

    private static CampoVerificado residuo(TipoResiduo declarado, String leido) {
        if (vacio(leido)) return new CampoVerificado("Residuo", declarado.getEtiqueta(), null, EstadoCampo.NO_ENCONTRADO);
        TipoResiduo tipoLeido;
        try {
            tipoLeido = TipoResiduo.valueOf(leido.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return new CampoVerificado("Residuo", declarado.getEtiqueta(), leido.trim(), EstadoCampo.NO_COINCIDE);
        }
        return new CampoVerificado("Residuo", declarado.getEtiqueta(), tipoLeido.getEtiqueta(),
                tipoLeido == declarado ? EstadoCampo.COINCIDE : EstadoCampo.NO_COINCIDE);
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String soloDigitos(String s) {
        return s == null ? null : s.replaceAll("\\D", "");
    }

    private static String sinCerosIzquierda(String s) {
        String sin = s.replaceFirst("^0+", "");
        return sin.isEmpty() ? "0" : sin;
    }
}
