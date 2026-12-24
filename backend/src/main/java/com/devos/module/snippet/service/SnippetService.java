package com.devos.module.snippet.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.PageResult;
import com.devos.module.knowledge.vo.NamedVO;
import com.devos.module.memory.service.MemoryIndexService;
import com.devos.module.snippet.dto.SnippetSaveRequest;
import com.devos.module.snippet.dto.SnippetUpdateRequest;
import com.devos.module.snippet.entity.CodeSnippet;
import com.devos.module.snippet.mapper.CodeSnippetMapper;
import com.devos.module.snippet.vo.CopyVO;
import com.devos.module.snippet.vo.SnippetDetailVO;
import com.devos.module.snippet.vo.SnippetVO;
import com.devos.security.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * M4 代码资产库：片段 CRUD、语言词表、标签与项目关联、复制计数、统一索引维护。
 * 归属校验统一在 Service 层：UserContext.requireUserId() + id + user_id 条件，查不到 40301。
 */
@Service
public class SnippetService {

    private static final Logger log = LoggerFactory.getLogger(SnippetService.class);
    private static final Set<String> LANGUAGES = Set.of("java", "sql", "js", "ts", "vue", "shell", "text");
    private static final int MAX_TITLE = 150;
    private static final int MAX_DESCRIPTION = 500;
    private static final int MAX_CODE = 200000;

    private final CodeSnippetMapper snippetMapper;
    private final JdbcTemplate jdbcTemplate;
    private final MemoryIndexService memoryIndexService;

    public SnippetService(CodeSnippetMapper snippetMapper, JdbcTemplate jdbcTemplate,
                          MemoryIndexService memoryIndexService) {
        this.snippetMapper = snippetMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.memoryIndexService = memoryIndexService;
    }

    /** API-22 分页查询（language、tagId、keyword 筛选；筛选条件取交集）。 */
    public PageResult<SnippetVO> list(long page, long size, String language, Long tagId, String keyword, String sort) {
        Long userId = UserContext.requireUserId();
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<CodeSnippet> wrapper = Wrappers.<CodeSnippet>lambdaQuery()
                .eq(CodeSnippet::getUserId, userId);
        if (language != null && !language.isBlank()) {
            wrapper.eq(CodeSnippet::getLanguage, requireLanguage(language));
        }
        if (tagId != null) {
            // tagId 为 Long，拼接仅含数字，无注入风险
            wrapper.inSql(CodeSnippet::getId, "SELECT snippet_id FROM snippet_tag WHERE tag_id = " + tagId);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(CodeSnippet::getTitle, kw)
                    .or().like(CodeSnippet::getDescription, kw)
                    .or().like(CodeSnippet::getCode, kw));
        }
        applySort(wrapper, sort);
        Page<CodeSnippet> result = snippetMapper.selectPage(new Page<>(p, s), wrapper);
        List<SnippetVO> records = result.getRecords().stream().map(SnippetVO::from).toList();
        enrich(userId, records);
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    private void applySort(LambdaQueryWrapper<CodeSnippet> wrapper, String sort) {
        String value = sort == null ? "" : sort.trim();
        switch (value) {
            case "", "updatedAt,desc" -> wrapper.orderByDesc(CodeSnippet::getUpdatedAt);
            case "createdAt,desc" -> wrapper.orderByDesc(CodeSnippet::getCreatedAt);
            case "title,asc" -> wrapper.orderByAsc(CodeSnippet::getTitle);
            case "copyCount,desc" -> wrapper.orderByDesc(CodeSnippet::getCopyCount);
            default -> throw new BizException(ErrorCode.BAD_REQUEST, "不支持的排序字段");
        }
        wrapper.orderByDesc(CodeSnippet::getId);
    }

    /** API-23 保存代码片段。 */
    @Transactional
    public SnippetVO create(SnippetSaveRequest request) {
        Long userId = UserContext.requireUserId();
        String title = requireTitle(request.getTitle());
        String code = requireCode(request.getCode());
        String language = request.getLanguage() == null || request.getLanguage().isBlank()
                ? "text" : requireLanguage(request.getLanguage());
        String description = checkLength(request.getDescription(), MAX_DESCRIPTION, "说明不能超过 500 字");
        Long projectId = normalizeRef(request.getProjectId());
        if (projectId != null) {
            requireProject(userId, projectId);
        }
        List<Long> tagIds = normalizeTagIds(userId, request.getTagIds());

        CodeSnippet snippet = new CodeSnippet();
        snippet.setUserId(userId);
        snippet.setTitle(title);
        snippet.setCode(code);
        snippet.setLanguage(language);
        snippet.setDescription(trimToNull(description));
        snippet.setProjectId(projectId);
        snippet.setCopyCount(0);
        snippet.setVersion(0);
        snippet.setDeleted(0);
        snippetMapper.insert(snippet);
        CodeSnippet saved = snippetMapper.selectById(snippet.getId());
        replaceTags(userId, saved.getId(), tagIds);
        refreshIndex(saved);
        return toVO(userId, saved);
    }

    /** G-03 修改代码片段（乐观锁 version 冲突 40901）。 */
    @Transactional
    public SnippetVO update(Long id, SnippetUpdateRequest request) {
        Long userId = UserContext.requireUserId();
        requireOwned(id);
        LambdaUpdateWrapper<CodeSnippet> wrapper = Wrappers.<CodeSnippet>lambdaUpdate()
                .eq(CodeSnippet::getId, id)
                .eq(CodeSnippet::getUserId, userId)
                .eq(CodeSnippet::getVersion, request.getVersion());
        if (request.getTitle() != null) {
            wrapper.set(CodeSnippet::getTitle, requireTitle(request.getTitle()));
        }
        if (request.getCode() != null) {
            wrapper.set(CodeSnippet::getCode, requireCode(request.getCode()));
        }
        if (request.getLanguage() != null) {
            wrapper.set(CodeSnippet::getLanguage, requireLanguage(request.getLanguage()));
        }
        if (request.getDescription() != null) {
            String description = checkLength(request.getDescription(), MAX_DESCRIPTION, "说明不能超过 500 字");
            if (description == null || description.isBlank()) {
                wrapper.setSql("description = NULL");
            } else {
                wrapper.set(CodeSnippet::getDescription, description.trim());
            }
        }
        if (request.getProjectId() != null) {
            Long projectId = normalizeRef(request.getProjectId());
            if (projectId == null) {
                wrapper.setSql("project_id = NULL");
            } else {
                requireProject(userId, projectId);
                wrapper.set(CodeSnippet::getProjectId, projectId);
            }
        }
        wrapper.set(CodeSnippet::getVersion, request.getVersion() + 1);
        int rows = snippetMapper.update(null, wrapper);
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        if (request.getTagIds() != null) {
            replaceTags(userId, id, normalizeTagIds(userId, request.getTagIds()));
        }
        CodeSnippet saved = snippetMapper.selectById(id);
        refreshIndex(saved);
        return toVO(userId, saved);
    }

    /** API-42 代码片段详情。 */
    public SnippetDetailVO detail(Long id) {
        Long userId = UserContext.requireUserId();
        CodeSnippet snippet = requireOwned(id);
        SnippetDetailVO vo = SnippetDetailVO.from(snippet);
        vo.setTags(namedTagsOf(userId, id));
        if (snippet.getProjectId() != null) {
            vo.setProjectName(projectName(userId, snippet.getProjectId()));
        }
        return vo;
    }

    /** API-24 复制：copy_count+1 并返回内容以便粘贴。 */
    @Transactional
    public CopyVO copy(Long id) {
        Long userId = UserContext.requireUserId();
        requireOwned(id);
        snippetMapper.update(null, Wrappers.<CodeSnippet>lambdaUpdate()
                .eq(CodeSnippet::getId, id)
                .eq(CodeSnippet::getUserId, userId)
                .setSql("copy_count = copy_count + 1"));
        CodeSnippet saved = snippetMapper.selectById(id);
        return CopyVO.of(saved.getCode(), saved.getCopyCount());
    }

    /** G-03 逻辑删除：清理标签、关联与索引。 */
    @Transactional
    public Map<String, Object> delete(Long id) {
        Long userId = UserContext.requireUserId();
        requireOwned(id);
        int rows = snippetMapper.update(null, Wrappers.<CodeSnippet>lambdaUpdate()
                .eq(CodeSnippet::getId, id)
                .eq(CodeSnippet::getUserId, userId)
                .set(CodeSnippet::getDeleted, 1));
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        jdbcTemplate.update("DELETE FROM snippet_tag WHERE snippet_id = ?", id);
        jdbcTemplate.update("DELETE FROM memory_link WHERE user_id = ? AND ((src_type = 3 AND src_id = ?) OR (dst_type = 3 AND dst_id = ?))",
                userId, id, id);
        try {
            memoryIndexService.delete(userId, MemoryIndexService.OBJ_SNIPPET, id);
        } catch (Exception e) {
            log.warn("删除代码片段索引失败 snippetId={}", id, e);
        }
        return Map.of("id", String.valueOf(id));
    }

    /** 校验资源归属当前用户；不存在或不属于当前用户统一 40301。 */
    public CodeSnippet requireOwned(Long id) {
        Long userId = UserContext.requireUserId();
        CodeSnippet snippet = snippetMapper.selectOne(Wrappers.<CodeSnippet>lambdaQuery()
                .eq(CodeSnippet::getId, id)
                .eq(CodeSnippet::getUserId, userId));
        if (snippet == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return snippet;
    }

    /* ---------------- 内部辅助 ---------------- */

    private SnippetVO toVO(Long userId, CodeSnippet snippet) {
        SnippetVO vo = SnippetVO.from(snippet);
        enrich(userId, List.of(vo));
        return vo;
    }

    /** 批量补齐项目名与标签，避免列表 N+1 查询。 */
    private void enrich(Long userId, List<SnippetVO> records) {
        if (records.isEmpty()) {
            return;
        }
        Set<Long> itemIds = new HashSet<>();
        Set<Long> projectIds = new HashSet<>();
        for (SnippetVO vo : records) {
            itemIds.add(vo.getId());
            if (vo.getProjectId() != null) {
                projectIds.add(vo.getProjectId());
            }
        }
        Map<Long, String> projectNames = new HashMap<>();
        if (!projectIds.isEmpty()) {
            for (Map<String, Object> row : jdbcTemplate.queryForList(
                    "SELECT id, name FROM project WHERE user_id = ? AND deleted = 0 AND id IN (" + inClause(projectIds) + ")", userId)) {
                projectNames.put(num(row.get("id")), str(row.get("name")));
            }
        }
        Map<Long, List<NamedVO>> tagMap = new HashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT st.snippet_id, t.id, t.name, t.color FROM snippet_tag st JOIN tag t ON t.id = st.tag_id "
                        + "WHERE t.user_id = ? AND st.snippet_id IN (" + inClause(itemIds) + ") ORDER BY t.id", userId)) {
            tagMap.computeIfAbsent(num(row.get("snippet_id")), k -> new ArrayList<>())
                    .add(NamedVO.of(num(row.get("id")), str(row.get("name")), str(row.get("color"))));
        }
        for (SnippetVO vo : records) {
            vo.setProjectName(vo.getProjectId() == null ? null : projectNames.get(vo.getProjectId()));
            vo.setTags(tagMap.getOrDefault(vo.getId(), List.of()));
        }
    }

    private List<NamedVO> namedTagsOf(Long userId, Long id) {
        List<NamedVO> tags = new ArrayList<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT t.id, t.name, t.color FROM snippet_tag st JOIN tag t ON t.id = st.tag_id "
                        + "WHERE st.snippet_id = ? AND t.user_id = ? ORDER BY t.id", id, userId)) {
            tags.add(NamedVO.of(num(row.get("id")), str(row.get("name")), str(row.get("color"))));
        }
        return tags;
    }

    private String projectName(Long userId, Long projectId) {
        List<String> names = jdbcTemplate.query(
                "SELECT name FROM project WHERE id = ? AND user_id = ? AND deleted = 0",
                (rs, n) -> rs.getString(1), projectId, userId);
        return names.isEmpty() ? null : names.get(0);
    }

    private void replaceTags(Long userId, Long snippetId, List<Long> tagIds) {
        jdbcTemplate.update("DELETE FROM snippet_tag WHERE snippet_id = ?", snippetId);
        for (Long tagId : tagIds) {
            jdbcTemplate.update("INSERT INTO snippet_tag (snippet_id, tag_id) VALUES (?, ?)", snippetId, tagId);
        }
    }

    private List<Long> normalizeTagIds(Long userId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        Set<Long> distinct = new LinkedHashSet<>(tagIds);
        for (Long tagId : distinct) {
            if (tagId == null || count("SELECT COUNT(*) FROM tag WHERE id = ? AND user_id = ?", tagId, userId) == 0) {
                throw new BizException(ErrorCode.FORBIDDEN, "标签不存在或无权访问");
            }
        }
        return new ArrayList<>(distinct);
    }

    /** 与 M6 rebuildSnippets 保持一致的索引内容，索引失败不阻塞主流程。 */
    private void refreshIndex(CodeSnippet snippet) {
        try {
            StringBuilder text = new StringBuilder();
            append(text, snippet.getTitle());
            append(text, snippet.getLanguage());
            append(text, snippet.getDescription());
            if (snippet.getCode() != null) {
                text.append(truncate(snippet.getCode(), 2000));
            }
            memoryIndexService.upsert(snippet.getUserId(), MemoryIndexService.OBJ_SNIPPET, snippet.getId(),
                    truncate(snippet.getTitle(), 200), truncate(snippet.getDescription(), 300),
                    truncate(snippet.getLanguage(), 255), truncate(text.toString().trim(), 6000));
        } catch (Exception e) {
            log.warn("更新代码片段索引失败 snippetId={}", snippet.getId(), e);
        }
    }

    private void requireProject(Long userId, Long projectId) {
        if (count("SELECT COUNT(*) FROM project WHERE id = ? AND user_id = ? AND deleted = 0", projectId, userId) == 0) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }

    private static String requireTitle(String title) {
        String value = title == null ? "" : title.trim();
        if (value.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "标题不能为空");
        }
        if (value.length() > MAX_TITLE) {
            throw new BizException(ErrorCode.BAD_REQUEST, "标题不能超过 150 字");
        }
        return value;
    }

    private static String requireCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "代码正文不能为空");
        }
        if (code.length() > MAX_CODE) {
            throw new BizException(ErrorCode.BAD_REQUEST, "代码正文不能超过 200000 字符");
        }
        return code;
    }

    private static String requireLanguage(String language) {
        String value = language == null ? "" : language.trim().toLowerCase();
        if (!LANGUAGES.contains(value)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "语言仅支持 java/sql/js/ts/vue/shell/text");
        }
        return value;
    }

    private static String checkLength(String value, int max, String message) {
        if (value != null && value.length() > max) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

    /** 0 或 null 视为不关联（PUT 传 0 表示清空）。 */
    private static Long normalizeRef(Long value) {
        return value == null || value == 0L ? null : value;
    }

    private static void append(StringBuilder text, String value) {
        if (value != null && !value.isBlank()) {
            text.append(value).append(' ');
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

    /** ids 均来自数据库或 Long 入参，仅拼接数字。 */
    private static String inClause(Collection<Long> ids) {
        return ids.stream().filter(Objects::nonNull).map(String::valueOf).collect(Collectors.joining(","));
    }

    private static long num(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private static String str(Object value) {
        return value == null ? null : value.toString();
    }
}
