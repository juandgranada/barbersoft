package com.barbersoft.barbersoft.controller;

import com.barbersoft.barbersoft.dto.DashboardResumenResponse;
import com.barbersoft.barbersoft.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/resumen")
    public DashboardResumenResponse obtenerResumen(
            @RequestParam int anio,
            @RequestParam(required = false) Integer mes
    ) {
        return dashboardService.obtenerResumen(anio, mes);
    }
}
