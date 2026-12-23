package com.devos.module.growth.controller;

import com.devos.common.Result;
import com.devos.module.growth.service.DashboardService;
import com.devos.module.growth.vo.DashboardVO;
import com.devos.security.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** API-35 工作台概览数据（一次聚合） */
    @GetMapping
    public Result<DashboardVO> dashboard() {
        return Result.ok(dashboardService.dashboard(UserContext.requireUserId()));
    }
}
