package com.barbersoft.barbersoft.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResumenResponse(
        int anio,
        Integer mes,
        long totalReservas,
        long reservasConfirmadas,
        long reservasCompletadas,
        long reservasCanceladas,
        BigDecimal valorReservasNoCanceladas,
        BigDecimal valorConfirmadoPendiente,
        BigDecimal ingresosCompletadosEstimados,
        List<TendenciaItem> tendencia,
        List<ServicioItem> servicios,
        List<BarberoItem> barberos,
        List<ReservaRecienteItem> recientes
) {
    public record TendenciaItem(
            String periodo,
            long reservas,
            long confirmadas,
            long completadas,
            long canceladas,
            BigDecimal valorConfirmado,
            BigDecimal ingresosCompletadosEstimados
    ) {}

    public record ServicioItem(
            Long servicioId,
            String nombre,
            long cantidad,
            BigDecimal valorReservado
    ) {}

    public record BarberoItem(
            Long barberoId,
            String nombre,
            long reservas,
            long completadas,
            BigDecimal ingresosCompletadosEstimados
    ) {}

    public record ReservaRecienteItem(
            Long id,
            String codigoReserva,
            String nombreCliente,
            String nombreBarbero,
            java.time.LocalDateTime fechaInicio,
            BigDecimal total,
            String estado
    ) {}
}
