package com.barbersoft.barbersoft.repository;

import com.barbersoft.barbersoft.entity.ReservaServicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReservaServicioRepository
        extends JpaRepository<ReservaServicio, Long> {

    List<ReservaServicio> findByReservaId(Long reservaId);

        @Query("""
            SELECT rs
            FROM ReservaServicio rs
            JOIN FETCH rs.servicio
            JOIN FETCH rs.reserva
            WHERE rs.reserva.id IN :reservaIds
            """)
        List<ReservaServicio> findDetallesConServicioPorReservaIds(
            @Param("reservaIds") List<Long> reservaIds
        );

}