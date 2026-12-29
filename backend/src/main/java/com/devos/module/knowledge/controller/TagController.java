package com.devos.module.knowledge.controller;

import com.devos.common.Result;
import com.devos.module.knowledge.dto.TagSaveRequest;
import com.devos.module.knowledge.service.TagService;
import com.devos.module.knowledge.vo.TagVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** M3 标签库接口：G-08 查询/新建/删除。 */
@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    /** G-08 标签列表 */
    @GetMapping
    public Result<List<TagVO>> list() {
        return Result.ok(tagService.list());
    }

    /** G-08 新建标签 */
    @PostMapping
    public Result<TagVO> create(@Valid @RequestBody TagSaveRequest request) {
        return Result.ok(tagService.create(request));
    }

    /** G-08 删除标签（只解除关联，不删正文） */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(tagService.delete(id));
    }
}
