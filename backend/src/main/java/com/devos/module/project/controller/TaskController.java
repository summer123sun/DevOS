package com.devos.module.project.controller;

import com.devos.common.Result;
import com.devos.module.project.dto.TaskStatusRequest;
import com.devos.module.project.dto.TaskUpdateRequest;
import com.devos.module.project.service.TaskService;
import com.devos.module.project.vo.TaskVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /** API-14 流转任务状态 */
    @PatchMapping("/{id}/status")
    public Result<TaskVO> changeStatus(@PathVariable Long id, @Valid @RequestBody TaskStatusRequest request) {
        return Result.ok(taskService.changeStatus(id, request.getTargetStatus()));
    }

    /** G-05 编辑任务 */
    @PutMapping("/{id}")
    public Result<TaskVO> update(@PathVariable Long id, @Valid @RequestBody TaskUpdateRequest request) {
        return Result.ok(taskService.update(id, request));
    }

    /** G-05 删除任务（软删除） */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(taskService.delete(id));
    }
}
