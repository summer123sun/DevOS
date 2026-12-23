package com.devos.module.memory.controller;

import com.devos.common.Result;
import com.devos.module.memory.service.MemorySearchService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理接口（/api/admin/** 需 ADMIN 角色，见 SecurityConfig）。
 */
@RestController
@RequestMapping("/api/admin")
public class MemoryAdminController {

    private final MemorySearchService memorySearchService;

    public MemoryAdminController(MemorySearchService memorySearchService) {
        this.memorySearchService = memorySearchService;
    }

    /** G-10 全量重建 memory_item 索引（FR-6.4） */
    @PostMapping("/index/rebuild")
    public Result<Map<String, Object>> rebuildIndex() {
        return Result.ok(memorySearchService.rebuildAll());
    }
}
