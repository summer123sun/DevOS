package com.devos.module.project.controller;

import com.devos.common.PageResult;
import com.devos.common.Result;
import com.devos.module.project.dto.EventCreateRequest;
import com.devos.module.project.dto.EventUpdateRequest;
import com.devos.module.project.dto.ProjectCreateRequest;
import com.devos.module.project.dto.ProjectUpdateRequest;
import com.devos.module.project.dto.TaskCreateRequest;
import com.devos.module.project.service.ProjectEventService;
import com.devos.module.project.service.ProjectService;
import com.devos.module.project.service.TaskService;
import com.devos.module.project.vo.EventVO;
import com.devos.module.project.vo.ProjectOverviewVO;
import com.devos.module.project.vo.ProjectVO;
import com.devos.module.project.vo.TaskVO;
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

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final TaskService taskService;
    private final ProjectEventService eventService;

    public ProjectController(ProjectService projectService, TaskService taskService, ProjectEventService eventService) {
        this.projectService = projectService;
        this.taskService = taskService;
        this.eventService = eventService;
    }

    /** API-07 分页查询项目（status、keyword 筛选；sort：lastActiveAt,desc / createdAt,desc / name,asc） */
    @GetMapping
    public Result<PageResult<ProjectVO>> list(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) Integer status,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String sort) {
        return Result.ok(projectService.list(page, size, status, keyword, sort));
    }

    /** API-08 创建项目 */
    @PostMapping
    public Result<ProjectVO> create(@Valid @RequestBody ProjectCreateRequest request) {
        return Result.ok(projectService.create(request));
    }

    /** API-09 修改项目（含状态流转，乐观锁 version） */
    @PutMapping("/{id}")
    public Result<ProjectVO> update(@PathVariable Long id, @Valid @RequestBody ProjectUpdateRequest request) {
        return Result.ok(projectService.update(id, request));
    }

    /** API-10 删除项目（软删除） */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(projectService.delete(id));
    }

    /** API-11 项目概览 */
    @GetMapping("/{id}/overview")
    public Result<ProjectOverviewVO> overview(@PathVariable Long id) {
        return Result.ok(projectService.overview(id));
    }

    /** API-12 查询项目任务 */
    @GetMapping("/{id}/tasks")
    public Result<PageResult<TaskVO>> listTasks(@PathVariable Long id,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "100") long size,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) Integer priority) {
        return Result.ok(taskService.list(id, page, size, status, priority));
    }

    /** API-13 新增任务 */
    @PostMapping("/{id}/tasks")
    public Result<TaskVO> createTask(@PathVariable Long id, @Valid @RequestBody TaskCreateRequest request) {
        return Result.ok(taskService.create(id, request));
    }

    /** API-15 查询项目开发日志 */
    @GetMapping("/{id}/events")
    public Result<PageResult<EventVO>> listEvents(@PathVariable Long id,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "20") long size) {
        return Result.ok(eventService.list(id, page, size));
    }

    /** G-06 新增手工开发日志 */
    @PostMapping("/{id}/events")
    public Result<EventVO> createEvent(@PathVariable Long id, @Valid @RequestBody EventCreateRequest request) {
        return Result.ok(eventService.create(id, request));
    }

    /** G-06 修改手工开发日志 */
    @PutMapping("/{id}/events/{eventId}")
    public Result<EventVO> updateEvent(@PathVariable Long id, @PathVariable Long eventId,
                                       @Valid @RequestBody EventUpdateRequest request) {
        return Result.ok(eventService.update(id, eventId, request));
    }

    /** G-06 删除手工开发日志 */
    @DeleteMapping("/{id}/events/{eventId}")
    public Result<Map<String, Object>> deleteEvent(@PathVariable Long id, @PathVariable Long eventId) {
        return Result.ok(eventService.delete(id, eventId));
    }
}
