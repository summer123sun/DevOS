package com.devos.module.growth.controller;

import com.devos.common.Result;
import com.devos.module.growth.dto.LearningRecordCreateRequest;
import com.devos.module.growth.service.GrowthService;
import com.devos.module.growth.vo.RecordVO;
import com.devos.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/learning-records")
public class LearningRecordController {

    private final GrowthService growthService;

    public LearningRecordController(GrowthService growthService) {
        this.growthService = growthService;
    }

    /** API-47 新增学习记录 */
    @PostMapping
    public Result<RecordVO> create(@Valid @RequestBody LearningRecordCreateRequest request) {
        return Result.ok(growthService.addRecord(UserContext.requireUserId(), request));
    }

    /** API-48 删除学习记录（仅本人） */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(growthService.deleteRecord(UserContext.requireUserId(), id));
    }
}
