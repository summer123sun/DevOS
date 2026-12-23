package com.devos.module.memory.controller;

import com.devos.common.RateLimitService;
import com.devos.common.Result;
import com.devos.module.memory.service.MemorySearchService;
import com.devos.module.memory.vo.SearchResultVO;
import com.devos.security.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final MemorySearchService memorySearchService;
    private final RateLimitService rateLimitService;

    public SearchController(MemorySearchService memorySearchService, RateLimitService rateLimitService) {
        this.memorySearchService = memorySearchService;
        this.rateLimitService = rateLimitService;
    }

    /** API-29 全局检索（按类型分组；type 支持 project/knowledge/snippet/bug 逗号多选；单用户 20 次/分钟） */
    @GetMapping
    public Result<SearchResultVO> search(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) String type,
                                         @RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(defaultValue = "false") boolean includeArchived) {
        Long userId = UserContext.requireUserId();
        rateLimitService.check(userId, "search", 20, 60_000L);
        return Result.ok(memorySearchService.search(userId, q, type, page, size, includeArchived));
    }
}
