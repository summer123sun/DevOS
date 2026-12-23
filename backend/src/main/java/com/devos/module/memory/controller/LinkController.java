package com.devos.module.memory.controller;

import com.devos.common.Result;
import com.devos.module.memory.dto.LinkCreateRequest;
import com.devos.module.memory.service.MemoryLinkService;
import com.devos.module.memory.vo.LinkItemVO;
import com.devos.module.memory.vo.LinkVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/links")
public class LinkController {

    private final MemoryLinkService memoryLinkService;

    public LinkController(MemoryLinkService memoryLinkService) {
        this.memoryLinkService = memoryLinkService;
    }

    /** API-30 新增内容关联 */
    @PostMapping
    public Result<LinkVO> create(@Valid @RequestBody LinkCreateRequest request) {
        return Result.ok(memoryLinkService.create(request));
    }

    /** API-31 解除内容关联 */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(memoryLinkService.delete(id));
    }

    /** G-11 查询某资源的关联列表（resourceType: 1 项目 2 知识 3 代码 4 Bug） */
    @GetMapping
    public Result<List<LinkItemVO>> listByResource(@RequestParam Integer resourceType,
                                                   @RequestParam Long resourceId) {
        return Result.ok(memoryLinkService.listByResource(resourceType, resourceId));
    }
}
