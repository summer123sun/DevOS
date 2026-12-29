package com.devos.module.knowledge.controller;

import com.devos.common.Result;
import com.devos.module.knowledge.dto.CategorySaveRequest;
import com.devos.module.knowledge.dto.CategoryUpdateRequest;
import com.devos.module.knowledge.service.CategoryService;
import com.devos.module.knowledge.vo.CategoryVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** M3 分类树接口：API-19 查询 + G-07 维护。 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** API-19 分类树（含各分类条目数；最多三层） */
    @GetMapping
    public Result<List<CategoryVO>> tree() {
        return Result.ok(categoryService.tree());
    }

    /** G-07 新建分类 */
    @PostMapping
    public Result<CategoryVO> create(@Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(categoryService.create(request));
    }

    /** G-07 修改分类 */
    @PutMapping("/{id}")
    public Result<CategoryVO> update(@PathVariable Long id, @Valid @RequestBody CategoryUpdateRequest request) {
        return Result.ok(categoryService.update(id, request));
    }

    /** G-07 删除分类（条目 category_id 置空） */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(categoryService.delete(id));
    }
}
