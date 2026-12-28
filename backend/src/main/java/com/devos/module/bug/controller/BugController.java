package com.devos.module.bug.controller;

import com.devos.common.PageResult;
import com.devos.common.Result;
import com.devos.module.bug.dto.BugSaveRequest;
import com.devos.module.bug.dto.BugSolutionRequest;
import com.devos.module.bug.dto.BugUpdateRequest;
import com.devos.module.bug.service.BugService;
import com.devos.module.bug.vo.BugDetailVO;
import com.devos.module.bug.vo.BugVO;
import com.devos.module.bug.vo.SimilarBugVO;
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

/** M5 Bug 经验实验室接口：API-25、26、27、28、41、G-04。 */
@RestController
@RequestMapping("/api/bugs")
public class BugController {

    private final BugService bugService;

    public BugController(BugService bugService) {
        this.bugService = bugService;
    }

    /** API-25 分页查询 Bug 记录 */
    @GetMapping
    public Result<PageResult<BugVO>> list(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) Long projectId,
                                          @RequestParam(required = false) Integer status,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) String sort) {
        return Result.ok(bugService.list(page, size, projectId, status, keyword, sort));
    }

    /** API-26 登记 Bug */
    @PostMapping
    public Result<BugVO> create(@Valid @RequestBody BugSaveRequest request) {
        return Result.ok(bugService.create(request));
    }

    /** API-41 Bug 详情 */
    @GetMapping("/{id}")
    public Result<BugDetailVO> detail(@PathVariable Long id) {
        return Result.ok(bugService.detail(id));
    }

    /** G-04 修改 Bug */
    @PutMapping("/{id}")
    public Result<BugVO> update(@PathVariable Long id, @Valid @RequestBody BugUpdateRequest request) {
        return Result.ok(bugService.update(id, request));
    }

    /** G-04 逻辑删除 Bug */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(bugService.delete(id));
    }

    /** API-27 提交原因与解决方案 */
    @PostMapping("/{id}/solution")
    public Result<BugVO> submitSolution(@PathVariable Long id, @Valid @RequestBody BugSolutionRequest request) {
        return Result.ok(bugService.submitSolution(id, request));
    }

    /** API-28 相似历史问题推荐（前 5 条） */
    @GetMapping("/{id}/similar")
    public Result<List<SimilarBugVO>> similar(@PathVariable Long id) {
        return Result.ok(bugService.similar(id));
    }
}
