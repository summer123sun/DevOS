package com.devos.module.growth.controller;

import com.devos.common.Result;
import com.devos.module.growth.dto.GoalSaveRequest;
import com.devos.module.growth.service.GrowthService;
import com.devos.module.growth.vo.GoalVO;
import com.devos.module.growth.vo.GrowthVO;
import com.devos.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GrowthService growthService;

    public GoalController(GrowthService growthService) {
        this.growthService = growthService;
    }

    /** API-36 查询学习目标、学习记录与近 6 个月月度投入统计 */
    @GetMapping
    public Result<GrowthVO> overview() {
        return Result.ok(growthService.overview(UserContext.requireUserId()));
    }

    /** API-37 新增或更新学习目标（有 id 更新，无 id 新增） */
    @PostMapping
    public Result<GoalVO> save(@Valid @RequestBody GoalSaveRequest request) {
        return Result.ok(growthService.saveGoal(UserContext.requireUserId(), request));
    }
}
