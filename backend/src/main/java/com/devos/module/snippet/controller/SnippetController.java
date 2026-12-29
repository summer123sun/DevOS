package com.devos.module.snippet.controller;

import com.devos.common.PageResult;
import com.devos.common.Result;
import com.devos.module.snippet.dto.SnippetSaveRequest;
import com.devos.module.snippet.dto.SnippetUpdateRequest;
import com.devos.module.snippet.service.SnippetService;
import com.devos.module.snippet.vo.CopyVO;
import com.devos.module.snippet.vo.SnippetDetailVO;
import com.devos.module.snippet.vo.SnippetVO;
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

import java.util.Map;

/** M4 代码资产库接口：API-22、23、24、42、G-03。 */
@RestController
@RequestMapping("/api/snippets")
public class SnippetController {

    private final SnippetService snippetService;

    public SnippetController(SnippetService snippetService) {
        this.snippetService = snippetService;
    }

    /** API-22 分页查询（language/tagId/keyword 筛选 + 分页） */
    @GetMapping
    public Result<PageResult<SnippetVO>> list(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String language,
                                              @RequestParam(required = false) Long tagId,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String sort) {
        return Result.ok(snippetService.list(page, size, language, tagId, keyword, sort));
    }

    /** API-23 保存代码片段 */
    @PostMapping
    public Result<SnippetVO> create(@Valid @RequestBody SnippetSaveRequest request) {
        return Result.ok(snippetService.create(request));
    }

    /** API-42 代码片段详情 */
    @GetMapping("/{id}")
    public Result<SnippetDetailVO> detail(@PathVariable Long id) {
        return Result.ok(snippetService.detail(id));
    }

    /** G-03 修改代码片段 */
    @PutMapping("/{id}")
    public Result<SnippetVO> update(@PathVariable Long id, @Valid @RequestBody SnippetUpdateRequest request) {
        return Result.ok(snippetService.update(id, request));
    }

    /** G-03 逻辑删除代码片段 */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(snippetService.delete(id));
    }

    /** API-24 记录复制次数并返回内容 */
    @PostMapping("/{id}/copy")
    public Result<CopyVO> copy(@PathVariable Long id) {
        return Result.ok(snippetService.copy(id));
    }
}
