package com.devos.module.project.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.PageResult;
import com.devos.module.project.dto.EventCreateRequest;
import com.devos.module.project.dto.EventUpdateRequest;
import com.devos.module.project.entity.ProjectEvent;
import com.devos.module.project.mapper.ProjectEventMapper;
import com.devos.module.project.vo.EventVO;
import com.devos.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * M2 项目开发日志：手工日志可增改删（Q3 以需求为准）；系统生成事件只读。
 */
@Service
public class ProjectEventService {

    private final ProjectEventMapper eventMapper;
    private final ProjectService projectService;

    public ProjectEventService(ProjectEventMapper eventMapper, ProjectService projectService) {
        this.eventMapper = eventMapper;
        this.projectService = projectService;
    }

    public PageResult<EventVO> list(Long projectId, long page, long size) {
        projectService.requireOwned(projectId);
        Long userId = UserContext.requireUserId();
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<ProjectEvent> wrapper = Wrappers.<ProjectEvent>lambdaQuery()
                .eq(ProjectEvent::getProjectId, projectId)
                .eq(ProjectEvent::getUserId, userId)
                .orderByDesc(ProjectEvent::getCreatedAt)
                .orderByDesc(ProjectEvent::getId);
        Page<ProjectEvent> result = eventMapper.selectPage(new Page<>(p, s), wrapper);
        List<EventVO> records = result.getRecords().stream().map(EventVO::from).toList();
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    @Transactional
    public EventVO create(Long projectId, EventCreateRequest request) {
        projectService.requireOwned(projectId);
        Long userId = UserContext.requireUserId();
        ProjectEvent event = new ProjectEvent();
        event.setProjectId(projectId);
        event.setUserId(userId);
        event.setEventType(request.getEventType() == null ? 0 : request.getEventType());
        event.setTitle(request.getTitle().trim());
        event.setContent(trimToNull(request.getContent()));
        eventMapper.insert(event);
        projectService.touch(userId, projectId);
        return EventVO.from(eventMapper.selectById(event.getId()));
    }

    @Transactional
    public EventVO update(Long projectId, Long eventId, EventUpdateRequest request) {
        projectService.requireOwned(projectId);
        Long userId = UserContext.requireUserId();
        ProjectEvent event = requireOwnedEvent(userId, projectId, eventId);
        if (event.getEventType() == null || event.getEventType() != 0) {
            throw new BizException(ErrorCode.CONFLICT, "系统事件不可编辑");
        }
        var wrapper = Wrappers.<ProjectEvent>lambdaUpdate()
                .eq(ProjectEvent::getId, eventId)
                .eq(ProjectEvent::getProjectId, projectId)
                .eq(ProjectEvent::getUserId, userId);
        if (request.getTitle() != null) {
            String title = request.getTitle().trim();
            if (title.isEmpty()) {
                throw new BizException(ErrorCode.BAD_REQUEST, "日志标题不能为空");
            }
            wrapper.set(ProjectEvent::getTitle, title);
        }
        if (request.getContent() != null) {
            wrapper.set(ProjectEvent::getContent, trimToNull(request.getContent()));
        }
        eventMapper.update(null, wrapper);
        projectService.touch(userId, projectId);
        return EventVO.from(eventMapper.selectById(eventId));
    }

    @Transactional
    public Map<String, Object> delete(Long projectId, Long eventId) {
        projectService.requireOwned(projectId);
        Long userId = UserContext.requireUserId();
        ProjectEvent event = requireOwnedEvent(userId, projectId, eventId);
        if (event.getEventType() == null || event.getEventType() != 0) {
            throw new BizException(ErrorCode.CONFLICT, "系统事件不可删除");
        }
        eventMapper.deleteById(eventId);
        projectService.touch(userId, projectId);
        return Map.of("id", String.valueOf(eventId));
    }

    private ProjectEvent requireOwnedEvent(Long userId, Long projectId, Long eventId) {
        ProjectEvent event = eventMapper.selectOne(Wrappers.<ProjectEvent>lambdaQuery()
                .eq(ProjectEvent::getId, eventId)
                .eq(ProjectEvent::getProjectId, projectId)
                .eq(ProjectEvent::getUserId, userId));
        if (event == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return event;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
