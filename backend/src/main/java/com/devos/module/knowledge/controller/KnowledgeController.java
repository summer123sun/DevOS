package com.devos.module.knowledge.controller;

import com.devos.common.PageResult;
import com.devos.common.Result;
import com.devos.module.memory.vo.LinkVO;
import com.devos.module.knowledge.dto.KnowledgeLinkRequest;
import com.devos.module.knowledge.dto.KnowledgeSaveRequest;
import com.devos.module.knowledge.dto.KnowledgeTagRequest;
import com.devos.module.knowledge.dto.KnowledgeUpdateRequest;
import com.devos.module.knowledge.service.KnowledgeService;
import com.devos.module.knowledge.vo.KnowledgeDetailVO;
import com.devos.module.knowledge.vo.KnowledgeVO;
import com.devos.module.knowledge.vo.TagVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** M3 技术知识库接口：API-16～18、API-20、API-21、API-40、G-02。 */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    /** API-16 分页查询（categoryId/tagId/projectId/status/keyword 筛选 + 分页） */
    @GetMapping
    public Result<PageResult<KnowledgeVO>> list(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) Long categoryId,
                                                @RequestParam(required = false) Long tagId,
                                                @RequestParam(required = false) Long projectId,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String sort) {
        return Result.ok(knowledgeService.list(page, size, categoryId, tagId, projectId, status, keyword, sort));
    }

    /** API-17 新建知识条目 */
    @PostMapping
    public Result<KnowledgeVO> create(@Valid @RequestBody KnowledgeSaveRequest request) {
        return Result.ok(knowledgeService.create(request));
    }

    /** API-40 知识详情（浏览时累加 viewCount） */
    @GetMapping("/{id}")
    public Result<KnowledgeDetailVO> detail(@PathVariable Long id) {
        return Result.ok(knowledgeService.detail(id));
    }

    /** API-18 修改知识条目（含状态切换、乐观锁 version） */
    @PutMapping("/{id}")
    public Result<KnowledgeVO> update(@PathVariable Long id, @Valid @RequestBody KnowledgeUpdateRequest request) {
        return Result.ok(knowledgeService.update(id, request));
    }

    /** G-02 逻辑删除知识条目 */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(knowledgeService.delete(id));
    }

    /** API-20 维护条目标签（tagIds 全量替换；不自动创建标签） */
    @PostMapping("/{id}/tags")
    public Result<List<TagVO>> setTags(@PathVariable Long id, @Valid @RequestBody KnowledgeTagRequest request) {
        return Result.ok(knowledgeService.setTags(id, request.getTagIds()));
    }

    /** API-21 关联项目/代码/Bug（写 memory_link，复用 M6 归属校验） */
    @PostMapping("/{id}/link")
    public Result<LinkVO> link(@PathVariable Long id, @Valid @RequestBody KnowledgeLinkRequest request) {
        return Result.ok(knowledgeService.link(id, request));
    }
}
