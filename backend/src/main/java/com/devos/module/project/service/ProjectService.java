package com.devos.module.project.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.PageResult;
import com.devos.module.memory.service.MemoryIndexService;
import com.devos.module.project.dto.ProjectCreateRequest;
import com.devos.module.project.dto.ProjectUpdateRequest;
import com.devos.module.project.entity.Project;
import com.devos.module.project.entity.ProjectEvent;
import com.devos.module.project.mapper.ProjectEventMapper;
import com.devos.module.project.mapper.ProjectMapper;
import com.devos.module.project.vo.EventVO;
import com.devos.module.project.vo.ProjectOverviewVO;
import com.devos.module.project.vo.ProjectVO;
import com.devos.security.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * M2 项目管理：项目 CRUD、状态流转、归档、软删除与项目索引维护。
 */
@Service
public class ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectService.class);

    private static final Map<Integer, Set<Integer>> STATUS_TRANSITIONS = Map.of(
            0, Set.of(1),
            1, Set.of(2),
            2, Set.of(3),
            3, Set.of(1));

    private final ProjectMapper projectMapper;
    private final ProjectEventMapper eventMapper;
    private final JdbcTemplate jdbcTemplate;
    private final MemoryIndexService memoryIndexService;

    public ProjectService(ProjectMapper projectMapper, ProjectEventMapper eventMapper,
                          JdbcTemplate jdbcTemplate, MemoryIndexService memoryIndexService) {
        this.projectMapper = projectMapper;
        this.eventMapper = eventMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.memoryIndexService = memoryIndexService;
    }

    public PageResult<ProjectVO> list(long page, long size, Integer status, String keyword, String sort) {
        Long userId = UserContext.requireUserId();
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<Project> wrapper = Wrappers.<Project>lambdaQuery().eq(Project::getUserId, userId);
        if (status != null) {
            wrapper.eq(Project::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Project::getName, keyword.trim());
        }
        applySort(wrapper, sort);
        Page<Project> result = projectMapper.selectPage(new Page<>(p, s), wrapper);
        List<ProjectVO> records = result.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    private void applySort(LambdaQueryWrapper<Project> wrapper, String sort) {
        String value = sort == null ? "" : sort.trim();
        switch (value) {
            case "", "lastActiveAt,desc" -> wrapper.orderByDesc(Project::getLastActiveAt);
            case "createdAt,desc" -> wrapper.orderByDesc(Project::getCreatedAt);
            case "name,asc" -> wrapper.orderByAsc(Project::getName);
            default -> throw new BizException(ErrorCode.BAD_REQUEST, "不支持的排序字段");
        }
        wrapper.orderByDesc(Project::getId);
    }

    @Transactional
    public ProjectVO create(ProjectCreateRequest request) {
        Long userId = UserContext.requireUserId();
        String name = request.getName().trim();
        validateRepoUrl(request.getRepoUrl());
        if (projectMapper.selectCount(Wrappers.<Project>lambdaQuery()
                .eq(Project::getUserId, userId).eq(Project::getName, name)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "项目名称已存在");
        }
        Project project = new Project();
        project.setUserId(userId);
        project.setName(name);
        project.setDescription(trimToNull(request.getDescription()));
        project.setTechStack(trimToNull(request.getTechStack()));
        project.setRepoUrl(trimToNull(request.getRepoUrl()));
        project.setStartDate(request.getStartDate());
        project.setStatus(0);
        project.setVersion(0);
        project.setDeleted(0);
        project.setLastActiveAt(LocalDateTime.now());
        projectMapper.insert(project);
        Project saved = projectMapper.selectById(project.getId());
        refreshIndex(saved);
        return toVO(saved);
    }

    @Transactional
    public ProjectVO update(Long id, ProjectUpdateRequest request) {
        Long userId = UserContext.requireUserId();
        Project current = requireOwned(id);

        LambdaUpdateWrapper<Project> wrapper = Wrappers.<Project>lambdaUpdate()
                .eq(Project::getId, id)
                .eq(Project::getUserId, userId)
                .eq(Project::getVersion, request.getVersion());

        if (request.getName() != null) {
            String name = request.getName().trim();
            if (name.isEmpty()) {
                throw new BizException(ErrorCode.BAD_REQUEST, "项目名称不能为空");
            }
            if (!name.equals(current.getName())) {
                if (projectMapper.selectCount(Wrappers.<Project>lambdaQuery()
                        .eq(Project::getUserId, userId).eq(Project::getName, name)
                        .ne(Project::getId, id)) > 0) {
                    throw new BizException(ErrorCode.CONFLICT, "项目名称已存在");
                }
                wrapper.set(Project::getName, name);
            }
        }
        if (request.getDescription() != null) {
            wrapper.set(Project::getDescription, trimToNull(request.getDescription()));
        }
        if (request.getTechStack() != null) {
            wrapper.set(Project::getTechStack, trimToNull(request.getTechStack()));
        }
        if (request.getRepoUrl() != null) {
            validateRepoUrl(request.getRepoUrl());
            wrapper.set(Project::getRepoUrl, trimToNull(request.getRepoUrl()));
        }
        if (request.getStartDate() != null) {
            wrapper.set(Project::getStartDate, request.getStartDate());
        }
        if (request.getStatus() != null && !request.getStatus().equals(current.getStatus())) {
            Set<Integer> allowed = STATUS_TRANSITIONS.getOrDefault(current.getStatus(), Set.of());
            if (!allowed.contains(request.getStatus())) {
                throw new BizException(ErrorCode.CONFLICT, "不允许的状态流转");
            }
            wrapper.set(Project::getStatus, request.getStatus());
            if (request.getStatus() == 3) {
                wrapper.set(Project::getArchivedAt, LocalDateTime.now());
            } else if (current.getStatus() != null && current.getStatus() == 3) {
                wrapper.set(Project::getArchivedAt, null);
            }
        }
        wrapper.set(Project::getVersion, request.getVersion() + 1);
        int rows = projectMapper.update(null, wrapper);
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        Project saved = projectMapper.selectById(id);
        refreshIndex(saved);
        return toVO(saved);
    }

    @Transactional
    public Map<String, Object> delete(Long id) {
        Long userId = UserContext.requireUserId();
        Project project = requireOwned(id);
        String suffix = "#del#" + id;
        String baseName = project.getName();
        if (baseName.length() + suffix.length() > 100) {
            baseName = baseName.substring(0, 100 - suffix.length());
        }
        // Q1：软删时改写名称，避免 uk_project_user_name(user_id,name,deleted) 在二次软删同名项目时冲突
        int rows = projectMapper.update(null, Wrappers.<Project>lambdaUpdate()
                .eq(Project::getId, id)
                .eq(Project::getUserId, userId)
                .set(Project::getName, baseName + suffix)
                .set(Project::getDeleted, 1)
                .set(Project::getVersion, (project.getVersion() == null ? 0 : project.getVersion()) + 1));
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        jdbcTemplate.update("UPDATE project_task SET deleted = 1, updated_at = NOW() WHERE project_id = ? AND user_id = ? AND deleted = 0", id, userId);
        jdbcTemplate.update("UPDATE knowledge_item SET project_id = NULL WHERE project_id = ? AND user_id = ?", id, userId);
        jdbcTemplate.update("UPDATE code_snippet SET project_id = NULL WHERE project_id = ? AND user_id = ?", id, userId);
        jdbcTemplate.update("UPDATE bug_record SET project_id = NULL WHERE project_id = ? AND user_id = ?", id, userId);
        jdbcTemplate.update("DELETE FROM memory_link WHERE user_id = ? AND ((src_type = 1 AND src_id = ?) OR (dst_type = 1 AND dst_id = ?))", userId, id, id);
        try {
            memoryIndexService.delete(userId, MemoryIndexService.OBJ_PROJECT, id);
        } catch (Exception e) {
            log.warn("删除项目索引失败 projectId={}", id, e);
        }
        return Map.of("id", String.valueOf(id));
    }

    public ProjectOverviewVO overview(Long id) {
        Project project = requireOwned(id);
        ProjectVO pv = toVO(project);
        ProjectOverviewVO vo = new ProjectOverviewVO();
        vo.setProject(pv);
        vo.setKnowledgeCount(pv.getKnowledgeCount());
        vo.setSnippetCount(pv.getSnippetCount());
        vo.setBugCount(pv.getBugCount());
        vo.setOpenTaskCount(pv.getOpenTaskCount());
        vo.setTaskCount(count("SELECT COUNT(*) FROM project_task WHERE project_id = ? AND user_id = ? AND deleted = 0", id, project.getUserId()));
        List<ProjectEvent> events = eventMapper.selectList(Wrappers.<ProjectEvent>lambdaQuery()
                .eq(ProjectEvent::getProjectId, id)
                .eq(ProjectEvent::getUserId, project.getUserId())
                .orderByDesc(ProjectEvent::getCreatedAt)
                .orderByDesc(ProjectEvent::getId)
                .last("LIMIT 10"));
        vo.setRecentEvents(events.stream().map(EventVO::from).toList());
        return vo;
    }

    /**
     * 校验资源归属当前用户；不存在或不属于当前用户统一返回 40301。
     */
    public Project requireOwned(Long projectId) {
        Long userId = UserContext.requireUserId();
        Project project = projectMapper.selectOne(Wrappers.<Project>lambdaQuery()
                .eq(Project::getId, projectId)
                .eq(Project::getUserId, userId));
        if (project == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return project;
    }

    /**
     * 刷新项目最近活动时间，并重建项目索引（含最近日志文本）。
     */
    public void touch(Long userId, Long projectId) {
        projectMapper.update(null, Wrappers.<Project>lambdaUpdate()
                .eq(Project::getId, projectId)
                .eq(Project::getUserId, userId)
                .set(Project::getLastActiveAt, LocalDateTime.now()));
        refreshIndexByUser(userId, projectId);
    }

    public void refreshIndexByUser(Long userId, Long projectId) {
        Project project = projectMapper.selectOne(Wrappers.<Project>lambdaQuery()
                .eq(Project::getId, projectId).eq(Project::getUserId, userId));
        if (project != null) {
            refreshIndex(project);
        }
    }

    private void refreshIndex(Project project) {
        try {
            List<ProjectEvent> events = eventMapper.selectList(Wrappers.<ProjectEvent>lambdaQuery()
                    .eq(ProjectEvent::getProjectId, project.getId())
                    .eq(ProjectEvent::getUserId, project.getUserId())
                    .orderByDesc(ProjectEvent::getCreatedAt)
                    .last("LIMIT 10"));
            StringBuilder text = new StringBuilder(project.getName()).append(' ');
            if (project.getTechStack() != null) {
                text.append(project.getTechStack()).append(' ');
            }
            if (project.getDescription() != null) {
                text.append(truncate(project.getDescription(), 300)).append(' ');
            }
            for (ProjectEvent event : events) {
                text.append(event.getTitle()).append(' ');
                if (event.getContent() != null) {
                    text.append(truncate(event.getContent(), 200)).append(' ');
                }
            }
            String summary = project.getDescription() == null ? null : truncate(project.getDescription(), 300);
            memoryIndexService.upsert(project.getUserId(), MemoryIndexService.OBJ_PROJECT, project.getId(),
                    project.getName(), summary, project.getTechStack(), truncate(text.toString().trim(), 4000));
        } catch (Exception e) {
            log.warn("更新项目索引失败 projectId={}", project.getId(), e);
        }
    }

    private ProjectVO toVO(Project project) {
        ProjectVO vo = ProjectVO.from(project);
        Long id = project.getId();
        Long uid = project.getUserId();
        vo.setKnowledgeCount(count("SELECT COUNT(*) FROM knowledge_item WHERE project_id = ? AND user_id = ? AND deleted = 0", id, uid));
        vo.setSnippetCount(count("SELECT COUNT(*) FROM code_snippet WHERE project_id = ? AND user_id = ? AND deleted = 0", id, uid));
        vo.setBugCount(count("SELECT COUNT(*) FROM bug_record WHERE project_id = ? AND user_id = ? AND deleted = 0", id, uid));
        vo.setOpenTaskCount(count("SELECT COUNT(*) FROM project_task WHERE project_id = ? AND user_id = ? AND deleted = 0 AND status < 2", id, uid));
        return vo;
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }

    private void validateRepoUrl(String repoUrl) {
        String value = trimToNull(repoUrl);
        if (value != null && !(value.startsWith("http://") || value.startsWith("https://"))) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仓库地址需以 http:// 或 https:// 开头");
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
