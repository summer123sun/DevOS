package com.devos.module.growth.controller;

import com.devos.common.Result;
import com.devos.module.growth.service.DashboardService;
import com.devos.module.growth.vo.AdminStatsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理接口（/api/admin/** 需 ADMIN 角色，见 SecurityConfig）。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminStatsController {

    private final DashboardService dashboardService;

    public AdminStatsController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** API-39 管理员查看运行统计（ADMIN） */
    @GetMapping("/stats")
    public Result<AdminStatsVO> stats() {
        return Result.ok(dashboardService.adminStats());
    }
}
