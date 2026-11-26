package com.barbersoft.barbersoft.service;

import com.barbersoft.barbersoft.dto.DashboardResumenResponse;
import com.barbersoft.barbersoft.entity.Reserva;
import com.barbersoft.barbersoft.entity.ReservaServicio;
import com.barbersoft.barbersoft.repository.ReservaRepository;
import com.barbersoft.barbersoft.repository.ReservaServicioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private static final String CONFIRMADA = "CONFIRMADA";
    private static final String COMPLETADA = "COMPLETADA";
    private static final String CANCELADA = "CANCELADA";
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final Locale SPANISH = Locale.forLanguageTag("es-CO");

    private final ReservaRepository reservaRepository;
    private final ReservaServicioRepository reservaServicioRepository;

    public DashboardService(
            ReservaRepository reservaRepository,
            ReservaServicioRepository reservaServicioRepository
    ) {
        this.reservaRepository = reservaRepository;
        this.reservaServicioRepository = reservaServicioRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResumenResponse obtenerResumen(int anio, Integer mes) {
        if (anio < 2000 || anio > 2100 || (mes != null && (mes < 1 || mes > 12))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El año o mes solicitado no es válido"
            );
        }

        LocalDate desde = mes == null
                ? LocalDate.of(anio, 1, 1)
                : LocalDate.of(anio, mes, 1);
        LocalDate hasta = mes == null
                ? LocalDate.of(anio + 1, 1, 1)
                : desde.plusMonths(1);

        List<Reserva> reservas = reservaRepository.buscarReservas(
                null,
                null,
                desde.atStartOfDay(),
                hasta.atStartOfDay()
        );

        List<ReservaServicio> detalles = reservas.isEmpty()
                ? List.of()
                : reservaServicioRepository.findDetallesConServicioPorReservaIds(
                        reservas.stream().map(Reserva::getId).toList()
                );

        Map<Long, TendenciaAcumulada> tendencia = crearPeriodos(anio, mes);
        Map<Long, ServicioAcumulado> servicios = new LinkedHashMap<>();
        Map<Long, BarberoAcumulado> barberos = new LinkedHashMap<>();
        Map<Long, Reserva> reservasPorId = reservas.stream()
                .collect(Collectors.toMap(Reserva::getId, Function.identity()));

        long confirmadas = 0;
        long completadas = 0;
        long canceladas = 0;
        BigDecimal valorConfirmado = ZERO;
        BigDecimal ingresosCompletados = ZERO;

        for (Reserva reserva : reservas) {
            String estado = reserva.getEstado().toUpperCase(Locale.ROOT);
            TendenciaAcumulada periodo = tendencia.get(indicePeriodo(reserva, mes));
            BigDecimal total = valor(reserva.getTotal());
            BarberoAcumulado barbero = barberos.computeIfAbsent(
                    reserva.getBarbero().getId(),
                    ignored -> new BarberoAcumulado(
                            reserva.getBarbero().getId(),
                            (reserva.getBarbero().getNombre() + " "
                                    + reserva.getBarbero().getApellido()).trim()
                    )
            );

            periodo.reservas++;
                        switch (estado) {
                                case CONFIRMADA -> {
                                        confirmadas++;
                                        periodo.confirmadas++;
                                        periodo.valorConfirmado = periodo.valorConfirmado.add(total);
                                        valorConfirmado = valorConfirmado.add(total);
                                        barbero.reservas++;
                                }
                                case COMPLETADA -> {
                                        completadas++;
                                        periodo.completadas++;
                                        periodo.ingresosCompletados = periodo.ingresosCompletados.add(total);
                                        ingresosCompletados = ingresosCompletados.add(total);
                                        barbero.reservas++;
                                        barbero.completadas++;
                                        barbero.ingresosCompletados = barbero.ingresosCompletados.add(total);
                                }
                                case CANCELADA -> {
                                        canceladas++;
                                        periodo.canceladas++;
                                }
                                default -> { }
            }
        }

        for (ReservaServicio detalle : detalles) {
            Reserva reserva = reservasPorId.get(detalle.getReserva().getId());
            if (reserva == null || CANCELADA.equalsIgnoreCase(reserva.getEstado())) {
                continue;
            }

            Long servicioId = detalle.getServicio().getId();
            ServicioAcumulado servicio = servicios.computeIfAbsent(
                    servicioId,
                    ignored -> new ServicioAcumulado(servicioId, detalle.getServicio().getNombre())
            );
            servicio.cantidad++;
            servicio.valorReservado = servicio.valorReservado.add(valor(detalle.getPrecio()));
        }

        List<DashboardResumenResponse.TendenciaItem> tendenciaResponse = tendencia.values().stream()
                .map(item -> new DashboardResumenResponse.TendenciaItem(
                        item.periodo,
                        item.reservas,
                        item.confirmadas,
                        item.completadas,
                        item.canceladas,
                        item.valorConfirmado,
                        item.ingresosCompletados
                ))
                .toList();

        List<DashboardResumenResponse.ServicioItem> serviciosResponse = servicios.values().stream()
                .map(item -> new DashboardResumenResponse.ServicioItem(
                        item.id, item.nombre, item.cantidad, item.valorReservado
                ))
                .sorted(Comparator.comparing(
                        DashboardResumenResponse.ServicioItem::valorReservado
                ).reversed())
                .limit(6)
                .toList();

        List<DashboardResumenResponse.BarberoItem> barberosResponse = barberos.values().stream()
                .map(item -> new DashboardResumenResponse.BarberoItem(
                        item.id, item.nombre, item.reservas, item.completadas, item.ingresosCompletados
                ))
                .sorted(Comparator.comparing(
                        DashboardResumenResponse.BarberoItem::ingresosCompletadosEstimados
                ).reversed())
                .limit(6)
                .toList();

        List<DashboardResumenResponse.ReservaRecienteItem> recientes = reservas.stream()
                .sorted(Comparator.comparing(Reserva::getFechaInicio).reversed())
                .limit(7)
                .map(reserva -> new DashboardResumenResponse.ReservaRecienteItem(
                        reserva.getId(),
                        reserva.getCodigoReserva(),
                        reserva.getNombreCliente(),
                        (reserva.getBarbero().getNombre() + " "
                                + reserva.getBarbero().getApellido()).trim(),
                        reserva.getFechaInicio(),
                        reserva.getTotal(),
                        reserva.getEstado()
                ))
                .toList();

        return new DashboardResumenResponse(
                anio,
                mes,
                reservas.size(),
                confirmadas,
                completadas,
                canceladas,
                valorConfirmado.add(ingresosCompletados),
                valorConfirmado,
                ingresosCompletados,
                tendenciaResponse,
                serviciosResponse,
                barberosResponse,
                recientes
        );
    }

    private Map<Long, TendenciaAcumulada> crearPeriodos(int anio, Integer mes) {
        int cantidad = mes == null ? 12 : YearMonth.of(anio, mes).lengthOfMonth();
        Map<Long, TendenciaAcumulada> periodos = new LinkedHashMap<>();

        for (int indice = 1; indice <= cantidad; indice++) {
            String label = mes == null
                    ? LocalDate.of(anio, indice, 1).getMonth().getDisplayName(TextStyle.SHORT, SPANISH)
                    : Integer.toString(indice);
            if (!label.isEmpty()) {
                label = label.substring(0, 1).toUpperCase(SPANISH) + label.substring(1).replace(".", "");
            }
            periodos.put((long) indice, new TendenciaAcumulada(label));
        }

        return periodos;
    }

    private long indicePeriodo(Reserva reserva, Integer mes) {
        return mes == null
                ? reserva.getFechaInicio().getMonthValue()
                : reserva.getFechaInicio().getDayOfMonth();
    }

    private BigDecimal valor(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    private static class TendenciaAcumulada {
        private final String periodo;
        private long reservas;
        private long confirmadas;
        private long completadas;
        private long canceladas;
        private BigDecimal valorConfirmado = ZERO;
        private BigDecimal ingresosCompletados = ZERO;

        private TendenciaAcumulada(String periodo) {
            this.periodo = periodo;
        }
    }

    private static class ServicioAcumulado {
        private final Long id;
        private final String nombre;
        private long cantidad;
        private BigDecimal valorReservado = ZERO;

        private ServicioAcumulado(Long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }
    }

    private static class BarberoAcumulado {
        private final Long id;
        private final String nombre;
        private long reservas;
        private long completadas;
        private BigDecimal ingresosCompletados = ZERO;

        private BarberoAcumulado(Long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }
    }
}
