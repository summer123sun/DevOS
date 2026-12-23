package com.devos.module.growth.service;

import com.devos.module.growth.vo.ActivityVO;
import com.devos.module.growth.vo.AdminStatsVO;
import com.devos.module.growth.vo.DashboardVO;
import com.devos.module.growth.vo.SnippetBriefVO;
import com.devos.module.growth.vo.TaskBriefVO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * M8 工作台聚合（API-35）与管理员统计（API-39）。
 * 跨模块只读统计统一用 JdbcTemplate 直查，不注入其他模块的 Mapper/Service（成长域内除外）。
 */
@Service
public class DashboardService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final JdbcTemplate jdbcTemplate;
    private final GrowthService growthService;

    public DashboardService(JdbcTemplate jdbcTemplate, GrowthService growthService) {
        this.jdbcTemplate = jdbcTemplate;
        this.growthService = growthService;
    }

    /** API-35 工作台概览（一次聚合） */
    public DashboardVO dashboard(Long userId) {
        DashboardVO vo = new DashboardVO();

        DashboardVO.Stats stats = new DashboardVO.Stats();
        stats.setActiveProjectCount(count("SELECT COUNT(*) FROM project WHERE user_id = ? AND deleted = 0 AND status <> 3", userId));
        stats.setTodoTaskCount(count("SELECT COUNT(*) FROM project_task t JOIN project p ON p.id = t.project_id AND p.deleted = 0 " +
                "WHERE t.user_id = ? AND t.deleted = 0 AND t.status IN (0, 1)", userId));
        stats.setKnowledgeCount(count("SELECT COUNT(*) FROM knowledge_item WHERE user_id = ? AND deleted = 0", userId));
        stats.setResolvedBugCount(count("SELECT COUNT(*) FROM bug_record WHERE user_id = ? AND deleted = 0 AND status = 2", userId));
        vo.setStats(stats);

        List<ActivityVO> activities = jdbcTemplate.query(
                "SELECT obj_type, obj_id, title, summary, updated_at FROM memory_item WHERE user_id = ? ORDER BY updated_at DESC, id DESC LIMIT 10",
                (rs, rowNum) -> {
                    ActivityVO a = new ActivityVO();
                    int objType = rs.getInt("obj_type");
                    long objId = rs.getLong("obj_id");
                    Timestamp ts = rs.getTimestamp("updated_at");
                    a.setObjType(objType);
                    a.setObjId(String.valueOf(objId));
                    a.setTitle(rs.getString("title"));
                    a.setSummary(rs.getString("summary"));
                    a.setRoute(routeOf(objType, objId));
                    a.setUpdatedAt(ts == null ? null : ts.toLocalDateTime());
                    return a;
                }, userId);
        vo.setRecentActivities(activities);

        vo.setGoals(growthService.listActiveGoals(userId));

        LocalDate today = LocalDate.now(ZONE);
        List<TaskBriefVO> tasks = jdbcTemplate.query(
                "SELECT t.id, t.project_id, p.name AS project_name, t.title, t.priority, t.status, t.due_date " +
                        "FROM project_task t JOIN project p ON p.id = t.project_id AND p.deleted = 0 " +
                        "WHERE t.user_id = ? AND t.deleted = 0 AND t.status IN (0, 1) " +
                        "ORDER BY t.priority DESC, CASE WHEN t.due_date IS NULL THEN 1 ELSE 0 END, t.due_date ASC, t.created_at DESC LIMIT 10",
                (rs, rowNum) -> {
                    TaskBriefVO t = new TaskBriefVO();
                    Date due = rs.getDate("due_date");
                    LocalDate dueDate = due == null ? null : due.toLocalDate();
                    t.setId(rs.getLong("id"));
                    t.setProjectId(rs.getLong("project_id"));
                    t.setProjectName(rs.getString("project_name"));
                    t.setTitle(rs.getString("title"));
                    t.setPriority(rs.getInt("priority"));
                    t.setStatus(rs.getInt("status"));
                    t.setDueDate(dueDate);
                    t.setOverdue(dueDate != null && dueDate.isBefore(today));
                    return t;
                }, userId);
        vo.setTodoTasks(tasks);

        List<SnippetBriefVO> snippets = jdbcTemplate.query(
                "SELECT id, project_id, title, language, description, copy_count FROM code_snippet " +
                        "WHERE user_id = ? AND deleted = 0 ORDER BY copy_count DESC, updated_at DESC LIMIT 3",
                (rs, rowNum) -> {
                    SnippetBriefVO s = new SnippetBriefVO();
                    long projectId = rs.getLong("project_id");
                    boolean projectIdNull = rs.wasNull();
                    s.setId(rs.getLong("id"));
                    s.setProjectId(projectIdNull ? null : projectId);
                    s.setTitle(rs.getString("title"));
                    s.setLanguage(rs.getString("language"));
                    s.setDescription(rs.getString("description"));
                    s.setCopyCount(rs.getInt("copy_count"));
                    return s;
                }, userId);
        vo.setTopSnippets(snippets);

        return vo;
    }

    /** API-39 管理员运行统计（ADMIN） */
    public AdminStatsVO adminStats() {
        AdminStatsVO vo = new AdminStatsVO();
        vo.setUserCount(count("SELECT COUNT(*) FROM user"));
        vo.setProjectCount(count("SELECT COUNT(*) FROM project WHERE deleted = 0"));
        vo.setKnowledgeCount(count("SELECT COUNT(*) FROM knowledge_item WHERE deleted = 0"));
        vo.setSnippetCount(count("SELECT COUNT(*) FROM code_snippet WHERE deleted = 0"));
        vo.setBugCount(count("SELECT COUNT(*) FROM bug_record WHERE deleted = 0"));
        vo.setConversationCount(count("SELECT COUNT(*) FROM ai_conversation"));
        vo.setMemoryItemCount(count("SELECT COUNT(*) FROM memory_item"));
        vo.setLearningRecordCount(count("SELECT COUNT(*) FROM learning_record"));
        return vo;
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private static String routeOf(int objType, long objId) {
        return switch (objType) {
            case 1 -> "/projects/" + objId;
            case 2 -> "/knowledge/" + objId;
            case 3 -> "/snippets/" + objId;
            case 4 -> "/bugs/" + objId;
            case 5 -> "/growth";
            default -> "/search";
        };
    }
}
