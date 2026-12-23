package com.devos.module.growth.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * API-38 导出个人资料包（JSON，仅当前用户数据，不含 password_hash、user_id 与任何 token）。
 * 跨模块只读用 JdbcTemplate 直查；时间统一格式化为 yyyy-MM-dd HH:mm:ss / yyyy-MM-dd，BIGINT 主键字符串化。
 */
@Service
public class ExportService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final JdbcTemplate jdbcTemplate;

    public ExportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record ExportFile(String filename, Map<String, Object> payload) {
    }

    public ExportFile build(Long userId) {
        List<Map<String, Object>> accountRows = query(
                "SELECT username, email, nickname, avatar_url AS avatarUrl, bio, role, created_at AS createdAt, last_login_at AS lastLoginAt " +
                        "FROM user WHERE id = ?", userId);
        Map<String, Object> account = accountRows.isEmpty() ? new LinkedHashMap<>() : accountRows.get(0);
        String username = account.get("username") == null ? "user" : String.valueOf(account.get("username"));
        String safeName = username.replaceAll("[^A-Za-z0-9_-]", "_");

        LocalDateTime now = LocalDateTime.now(ZONE);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("exportVersion", "1.0");
        payload.put("exportedAt", now.format(DT));
        payload.put("account", account);
        payload.put("projects", query(
                "SELECT id, name, description, tech_stack AS techStack, status, repo_url AS repoUrl, start_date AS startDate, " +
                        "archived_at AS archivedAt, last_active_at AS lastActiveAt, created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM project WHERE user_id = ? AND deleted = 0 ORDER BY created_at ASC", userId));
        payload.put("tasks", query(
                "SELECT id, project_id AS projectId, title, description, priority, status, due_date AS dueDate, finished_at AS finishedAt, " +
                        "sort_no AS sortNo, created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM project_task WHERE user_id = ? AND deleted = 0 ORDER BY project_id ASC, sort_no ASC, created_at ASC", userId));
        payload.put("events", query(
                "SELECT id, project_id AS projectId, event_type AS eventType, title, content, ref_type AS refType, ref_id AS refId, " +
                        "created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM project_event WHERE user_id = ? ORDER BY created_at ASC", userId));
        payload.put("knowledge", query(
                "SELECT id, category_id AS categoryId, project_id AS projectId, title, content, summary, keywords, status, " +
                        "source_type AS sourceType, source_id AS sourceId, view_count AS viewCount, created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM knowledge_item WHERE user_id = ? AND deleted = 0 ORDER BY created_at ASC", userId));
        payload.put("snippets", query(
                "SELECT id, project_id AS projectId, title, language, code, description, copy_count AS copyCount, " +
                        "created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM code_snippet WHERE user_id = ? AND deleted = 0 ORDER BY created_at ASC", userId));

        List<Map<String, Object>> bugs = query(
                "SELECT id, project_id AS projectId, title, environment, error_message AS errorMessage, reproduce_step AS reproduceStep, " +
                        "status, happened_at AS happenedAt, resolved_at AS resolvedAt, created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM bug_record WHERE user_id = ? AND deleted = 0 ORDER BY created_at ASC", userId);
        Map<String, List<Map<String, Object>>> solutionsByBug = new HashMap<>();
        for (Map<String, Object> s : query(
                "SELECT id, bug_id AS bugId, cause, solution, ref_url AS refUrl, verified, created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM bug_solution WHERE user_id = ? ORDER BY created_at ASC", userId)) {
            solutionsByBug.computeIfAbsent(String.valueOf(s.get("bugId")), k -> new ArrayList<>()).add(s);
        }
        for (Map<String, Object> bug : bugs) {
            bug.put("solutions", solutionsByBug.getOrDefault(String.valueOf(bug.get("id")), List.of()));
        }
        payload.put("bugs", bugs);

        payload.put("learningGoals", query(
                "SELECT id, title, description, target_date AS targetDate, progress, status, created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM learning_goal WHERE user_id = ? ORDER BY created_at ASC", userId));
        payload.put("learningRecords", query(
                "SELECT id, goal_id AS goalId, content, duration_min AS durationMinutes, record_date AS studyDate, " +
                        "created_at AS createdAt, updated_at AS updatedAt " +
                        "FROM learning_record WHERE user_id = ? ORDER BY record_date ASC, created_at ASC", userId));

        String filename = "devos-" + safeName + "-" + now.format(FILE_TS) + ".json";
        return new ExportFile(filename, payload);
    }

    private List<Map<String, Object>> query(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, args);
        List<Map<String, Object>> out = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            Map<String, Object> normalized = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                normalized.put(entry.getKey(), normalize(entry.getValue()));
            }
            out.add(normalized);
        }
        return out;
    }

    private static Object normalize(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime().format(DT);
        }
        if (value instanceof LocalDateTime ldt) {
            return ldt.format(DT);
        }
        if (value instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        if (value instanceof LocalDate ld) {
            return ld.toString();
        }
        if (value instanceof Long l) {
            return String.valueOf(l);
        }
        if (value instanceof BigInteger b) {
            return b.toString();
        }
        return value;
    }
}
