package com.devos.module.project.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.PageResult;
import com.devos.module.project.dto.TaskCreateRequest;
import com.devos.module.project.dto.TaskUpdateRequest;
import com.devos.module.project.entity.ProjectEvent;
import com.devos.module.project.entity.ProjectTask;
import com.devos.module.project.mapper.ProjectEventMapper;
import com.devos.module.project.mapper.ProjectTaskMapper;
import com.devos.module.project.vo.TaskVO;
import com.devos.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * M2 任务管理：增改删、状态机流转与项目事件记录。
 */
@Service
public class TaskService {

    private static final Map<Integer, Set<Integer>> TRANSITIONS = Map.of(
            0, Set.of(1, 2, 3),
            1, Set.of(2, 3),
            2, Set.of(1),
            3, Set.of(0));
    private static final String[] STATUS_NAMES = {"待办", "进行中", "已完成", "已取消"};

    private final ProjectTaskMapper taskMapper;
    private final ProjectEventMapper eventMapper;
    private final ProjectService projectService;

    public TaskService(ProjectTaskMapper taskMapper, ProjectEventMapper eventMapper, ProjectService projectService) {
        this.taskMapper = taskMapper;
        this.eventMapper = eventMapper;
        this.projectService = projectService;
    }

    public PageResult<TaskVO> list(Long projectId, long page, long size, Integer status, Integer priority) {
        projectService.requireOwned(projectId);
        Long userId = UserContext.requireUserId();
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<ProjectTask> wrapper = Wrappers.<ProjectTask>lambdaQuery()
                .eq(ProjectTask::getProjectId, projectId)
                .eq(ProjectTask::getUserId, userId);
        if (status != null) {
            wrapper.eq(ProjectTask::getStatus, status);
        }
        if (priority != null) {
            wrapper.eq(ProjectTask::getPriority, priority);
        }
        wrapper.orderByAsc(ProjectTask::getSortNo).orderByDesc(ProjectTask::getPriority).orderByDesc(ProjectTask::getCreatedAt);
        Page<ProjectTask> result = taskMapper.selectPage(new Page<>(p, s), wrapper);
        List<TaskVO> records = result.getRecords().stream().map(TaskVO::from).toList();
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    @Transactional
    public TaskVO create(Long projectId, TaskCreateRequest request) {
        projectService.requireOwned(projectId);
        Long userId = UserContext.requireUserId();
        ProjectTask task = new ProjectTask();
        task.setProjectId(projectId);
        task.setUserId(userId);
        task.setTitle(request.getTitle().trim());
        task.setDescription(trimToNull(request.getDescription()));
        task.setPriority(request.getPriority() == null ? 1 : request.getPriority());
        task.setStatus(0);
        task.setDueDate(request.getDueDate());
        task.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        task.setVersion(0);
        task.setDeleted(0);
        taskMapper.insert(task);
        recordEvent(task, "新增任务：" + task.getTitle());
        projectService.touch(userId, projectId);
        return TaskVO.from(taskMapper.selectById(task.getId()));
    }

    @Transactional
    public TaskVO changeStatus(Long taskId, Integer targetStatus) {
        Long userId = UserContext.requireUserId();
        // 行锁读取当前状态，避免并发流转竞争
        ProjectTask task = taskMapper.selectOne(Wrappers.<ProjectTask>lambdaQuery()
                .eq(ProjectTask::getId, taskId)
                .eq(ProjectTask::getUserId, userId)
                .last("FOR UPDATE"));
        if (task == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        int current = task.getStatus() == null ? 0 : task.getStatus();
        if (!TRANSITIONS.getOrDefault(current, Set.of()).contains(targetStatus)) {
            throw new BizException(ErrorCode.CONFLICT, "不允许的状态流转");
        }
        LocalDateTime finishedAt = targetStatus == 2 ? LocalDateTime.now() : null;
        taskMapper.update(null, Wrappers.<ProjectTask>lambdaUpdate()
                .eq(ProjectTask::getId, taskId)
                .eq(ProjectTask::getUserId, userId)
                .set(ProjectTask::getStatus, targetStatus)
                .set(ProjectTask::getFinishedAt, finishedAt)
                .set(ProjectTask::getVersion, (task.getVersion() == null ? 0 : task.getVersion()) + 1));
        recordEvent(task, "任务状态变更为「" + STATUS_NAMES[targetStatus] + "」：" + task.getTitle());
        projectService.touch(userId, task.getProjectId());
        return TaskVO.from(taskMapper.selectById(taskId));
    }

    @Transactional
    public TaskVO update(Long taskId, TaskUpdateRequest request) {
        Long userId = UserContext.requireUserId();
        ProjectTask task = taskMapper.selectOne(Wrappers.<ProjectTask>lambdaQuery()
                .eq(ProjectTask::getId, taskId).eq(ProjectTask::getUserId, userId));
        if (task == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        var wrapper = Wrappers.<ProjectTask>lambdaUpdate()
                .eq(ProjectTask::getId, taskId)
                .eq(ProjectTask::getUserId, userId)
                .set(ProjectTask::getVersion, (task.getVersion() == null ? 0 : task.getVersion()) + 1);
        if (request.getTitle() != null) {
            String title = request.getTitle().trim();
            if (title.isEmpty()) {
                throw new BizException(ErrorCode.BAD_REQUEST, "任务标题不能为空");
            }
            wrapper.set(ProjectTask::getTitle, title);
        }
        if (request.getDescription() != null) {
            wrapper.set(ProjectTask::getDescription, trimToNull(request.getDescription()));
        }
        if (request.getPriority() != null) {
            wrapper.set(ProjectTask::getPriority, request.getPriority());
        }
        if (request.getDueDate() != null) {
            wrapper.set(ProjectTask::getDueDate, request.getDueDate());
        }
        if (request.getSortNo() != null) {
            wrapper.set(ProjectTask::getSortNo, request.getSortNo());
        }
        taskMapper.update(null, wrapper);
        return TaskVO.from(taskMapper.selectById(taskId));
    }

    @Transactional
    public Map<String, Object> delete(Long taskId) {
        Long userId = UserContext.requireUserId();
        ProjectTask task = taskMapper.selectOne(Wrappers.<ProjectTask>lambdaQuery()
                .eq(ProjectTask::getId, taskId).eq(ProjectTask::getUserId, userId));
        if (task == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        taskMapper.update(null, Wrappers.<ProjectTask>lambdaUpdate()
                .eq(ProjectTask::getId, taskId)
                .eq(ProjectTask::getUserId, userId)
                .set(ProjectTask::getDeleted, 1)
                .set(ProjectTask::getVersion, (task.getVersion() == null ? 0 : task.getVersion()) + 1));
        recordEvent(task, "删除任务：" + task.getTitle());
        projectService.touch(userId, task.getProjectId());
        return Map.of("id", String.valueOf(taskId));
    }

    private void recordEvent(ProjectTask task, String title) {
        ProjectEvent event = new ProjectEvent();
        event.setProjectId(task.getProjectId());
        event.setUserId(task.getUserId());
        event.setEventType(1);
        event.setTitle(title.length() > 120 ? title.substring(0, 120) : title);
        event.setRefType(4);
        event.setRefId(task.getId());
        eventMapper.insert(event);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
