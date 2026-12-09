package pe.simco.aqua.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.simco.aqua.dto.DashboardStatsDto;
import pe.simco.aqua.service.DashboardService;

@RestController
public class DashboardController {
    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard/resumen")
    DashboardStatsDto resumen() { return dashboard.resumen(); }
}
