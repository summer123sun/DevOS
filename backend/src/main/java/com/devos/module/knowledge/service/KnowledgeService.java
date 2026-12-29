package com.devos.module.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.PageResult;
import com.devos.module.memory.dto.LinkCreateRequest;
import com.devos.module.memory.service.MemoryIndexService;
import com.devos.module.memory.service.MemoryLinkService;
import com.devos.module.memory.vo.LinkVO;
import com.devos.module.knowledge.dto.KnowledgeLinkRequest;
import com.devos.module.knowledge.dto.KnowledgeSaveRequest;
import com.devos.module.knowledge.dto.KnowledgeUpdateRequest;
import com.devos.module.knowledge.entity.KnowledgeCategory;
import com.devos.module.knowledge.entity.KnowledgeItem;
import com.devos.module.knowledge.mapper.KnowledgeCategoryMapper;
import com.devos.module.knowledge.mapper.KnowledgeItemMapper;
import com.devos.module.knowledge.vo.KnowledgeDetailVO;
import com.devos.module.knowledge.vo.KnowledgeVO;
import com.devos.module.knowledge.vo.NamedVO;
import com.devos.module.knowledge.vo.TagVO;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * M3 技术知识库：知识条目 CRUD、分类/标签/项目关联、统一索引维护。
 * 归属校验统一在 Service 层：UserContext.requireUserId() + id + user_id 条件，查不到 40301。
 */
@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);
    private static final int MAX_TITLE = 120;
    private static final int MAX_SUMMARY = 300;
    private static final int MAX_KEYWORDS = 255;

    private final KnowledgeItemMapper itemMapper;
    private final KnowledgeCategoryMapper categoryMapper;
    private final JdbcTemplate jdbcTemplate;
    private final MemoryIndexService memoryIndexService;
    private final MemoryLinkService memoryLinkService;

    public KnowledgeService(KnowledgeItemMapper itemMapper, KnowledgeCategoryMapper categoryMapper,
                            JdbcTemplate jdbcTemplate, MemoryIndexService memoryIndexService,
                            MemoryLinkService memoryLinkService) {
        this.itemMapper = itemMapper;
        this.categoryMapper = categoryMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.memoryIndexService = memoryIndexService;
        this.memoryLinkService = memoryLinkService;
    }

    /** API-16 分页查询（categoryId/tagId/projectId/status/keyword 筛选）。 */
    public PageResult<KnowledgeVO> list(long page, long size, Long categoryId, Long tagId, Long projectId,
                                        Integer status, String keyword, String sort) {
        Long userId = UserContext.requireUserId();
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<KnowledgeItem> wrapper = Wrappers.<KnowledgeItem>lambdaQuery()
                .eq(KnowledgeItem::getUserId, userId);
        if (categoryId != null) {
            wrapper.eq(KnowledgeItem::getCategoryId, categoryId);
        }
        if (tagId != null) {
            // tagId 为 Long，拼接仅含数字，无注入风险
            wrapper.inSql(KnowledgeItem::getId, "SELECT knowledge_id FROM knowledge_tag WHERE tag_id = " + tagId);
        }
        if (projectId != null) {
            wrapper.eq(KnowledgeItem::getProjectId, projectId);
        }
        if (status != null) {
            wrapper.eq(KnowledgeItem::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(KnowledgeItem::getTitle, kw)
                    .or().like(KnowledgeItem::getSummary, kw)
                    .or().like(KnowledgeItem::getContent, kw));
        }
        applySort(wrapper, sort);
        Page<KnowledgeItem> result = itemMapper.selectPage(new Page<>(p, s), wrapper);
        List<KnowledgeVO> records = result.getRecords().stream().map(KnowledgeVO::from).toList();
        enrich(userId, records);
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    private void applySort(LambdaQueryWrapper<KnowledgeItem> wrapper, String sort) {
        String value = sort == null ? "" : sort.trim();
        switch (value) {
            case "", "updatedAt,desc" -> wrapper.orderByDesc(KnowledgeItem::getUpdatedAt);
            case "createdAt,desc" -> wrapper.orderByDesc(KnowledgeItem::getCreatedAt);
            case "title,asc" -> wrapper.orderByAsc(KnowledgeItem::getTitle);
            case "viewCount,desc" -> wrapper.orderByDesc(KnowledgeItem::getViewCount);
            default -> throw new BizException(ErrorCode.BAD_REQUEST, "不支持的排序字段");
        }
        wrapper.orderByDesc(KnowledgeItem::getId);
    }

    /** API-17 新建知识条目（含 Bug 转化草稿）。 */
    @Transactional
    public KnowledgeVO create(KnowledgeSaveRequest request) {
        Long userId = UserContext.requireUserId();
        String title = requireTitle(request.getTitle());
        String content = request.getContent();
        if (content == null || content.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "正文不能为空");
        }
        int sourceType = request.getSourceType() == null ? 1 : request.getSourceType();
        if (sourceType != 1 && sourceType != 3) {
            throw new BizException(ErrorCode.BAD_REQUEST, "本接口仅支持手工创建或 Bug 转化，AI 保存请使用 /api/ai/save");
        }
        int status = request.getStatus() == null ? (sourceType == 3 ? 0 : 1) : request.getStatus();
        if (status < 0 || status > 2) {
            throw new BizException(ErrorCode.BAD_REQUEST, "状态不合法");
        }
        Long sourceId = null;
        if (sourceType == 3) {
            if (request.getSourceId() == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "Bug 转化缺少 sourceId");
            }
            requireBug(userId, request.getSourceId());
            sourceId = request.getSourceId();
        }
        Long categoryId = normalizeRef(request.getCategoryId());
        if (categoryId != null) {
            requireCategory(userId, categoryId);
        }
        Long projectId = normalizeRef(request.getProjectId());
        if (projectId != null) {
            requireProject(userId, projectId);
        }
        List<Long> tagIds = normalizeTagIds(userId, request.getTagIds());

        KnowledgeItem item = new KnowledgeItem();
        item.setUserId(userId);
        item.setTitle(title);
        item.setContent(content);
        item.setSummary(truncate(content, MAX_SUMMARY));
        item.setKeywords(trimToNull(truncate(request.getKeywords(), MAX_KEYWORDS)));
        item.setCategoryId(categoryId);
        item.setProjectId(projectId);
        item.setStatus(status);
        item.setSourceType(sourceType);
        item.setSourceId(sourceId);
        item.setViewCount(0);
        item.setVersion(0);
        item.setDeleted(0);
        itemMapper.insert(item);
        KnowledgeItem saved = itemMapper.selectById(item.getId());
        replaceTags(userId, saved.getId(), tagIds);
        refreshIndex(saved);
        return toVO(userId, saved);
    }

    /** API-18 修改知识条目（含状态切换、乐观锁 version 冲突 40901）。 */
    @Transactional
    public KnowledgeVO update(Long id, KnowledgeUpdateRequest request) {
        Long userId = UserContext.requireUserId();
        KnowledgeItem current = requireOwned(id);
        LambdaUpdateWrapper<KnowledgeItem> wrapper = Wrappers.<KnowledgeItem>lambdaUpdate()
                .eq(KnowledgeItem::getId, id)
                .eq(KnowledgeItem::getUserId, userId)
                .eq(KnowledgeItem::getVersion, request.getVersion());
        if (request.getTitle() != null) {
            wrapper.set(KnowledgeItem::getTitle, requireTitle(request.getTitle()));
        }
        if (request.getContent() != null) {
            if (request.getContent().isBlank()) {
                throw new BizException(ErrorCode.BAD_REQUEST, "正文不能为空");
            }
            wrapper.set(KnowledgeItem::getContent, request.getContent());
            wrapper.set(KnowledgeItem::getSummary, truncate(request.getContent(), MAX_SUMMARY));
        }
        if (request.getCategoryId() != null) {
            Long categoryId = normalizeRef(request.getCategoryId());
            if (categoryId == null) {
                wrapper.setSql("category_id = NULL");
            } else {
                requireCategory(userId, categoryId);
                wrapper.set(KnowledgeItem::getCategoryId, categoryId);
            }
        }
        if (request.getProjectId() != null) {
            Long projectId = normalizeRef(request.getProjectId());
            if (projectId == null) {
                wrapper.setSql("project_id = NULL");
            } else {
                requireProject(userId, projectId);
                wrapper.set(KnowledgeItem::getProjectId, projectId);
            }
        }
        if (request.getStatus() != null) {
            wrapper.set(KnowledgeItem::getStatus, request.getStatus());
        }
        if (request.getKeywords() != null) {
            String keywords = trimToNull(truncate(request.getKeywords(), MAX_KEYWORDS));
            if (keywords == null) {
                wrapper.setSql("keywords = NULL");
            } else {
                wrapper.set(KnowledgeItem::getKeywords, keywords);
            }
        }
        wrapper.set(KnowledgeItem::getVersion, request.getVersion() + 1);
        int rows = itemMapper.update(null, wrapper);
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        if (request.getTagIds() != null) {
            replaceTags(userId, id, normalizeTagIds(userId, request.getTagIds()));
        }
        KnowledgeItem saved = itemMapper.selectById(id);
        refreshIndex(saved);
        return toVO(userId, saved);
    }

    /** API-40 知识详情（浏览时累加 viewCount）。 */
    public KnowledgeDetailVO detail(Long id) {
        Long userId = UserContext.requireUserId();
        KnowledgeItem item = requireOwned(id);
        jdbcTemplate.update("UPDATE knowledge_item SET view_count = view_count + 1 WHERE id = ? AND user_id = ? AND deleted = 0",
                id, userId);
        item.setViewCount((item.getViewCount() == null ? 0 : item.getViewCount()) + 1);
        KnowledgeDetailVO vo = KnowledgeDetailVO.from(item);
        if (item.getCategoryId() != null) {
            KnowledgeCategory category = categoryMapper.selectOne(Wrappers.<KnowledgeCategory>lambdaQuery()
                    .eq(KnowledgeCategory::getId, item.getCategoryId())
                    .eq(KnowledgeCategory::getUserId, userId));
            if (category != null) {
                vo.setCategory(NamedVO.of(category.getId(), category.getName()));
            }
        }
        vo.setTags(namedTagsOf(userId, id));
        vo.setProjects(projectsOf(userId, id, item.getProjectId()));
        return vo;
    }

    /** API-20 维护条目标签（tagIds 全量替换；不自动创建标签）。 */
    @Transactional
    public List<TagVO> setTags(Long id, List<Long> tagIds) {
        Long userId = UserContext.requireUserId();
        requireOwned(id);
        replaceTags(userId, id, normalizeTagIds(userId, tagIds));
        return tagsOf(userId, id);
    }

    /** API-21 关联项目/代码/Bug：复用 M6 MemoryLinkService（含归属校验与重复 40901）。 */
    public LinkVO link(Long id, KnowledgeLinkRequest request) {
        requireOwned(id);
        LinkCreateRequest link = new LinkCreateRequest();
        link.setSrcType(2);
        link.setSrcId(id);
        link.setDstType(request.getDstType());
        link.setDstId(request.getDstId());
        link.setRelation(request.getRelation());
        return memoryLinkService.create(link);
    }

    /** G-02 逻辑删除：清理标签/关联与索引。 */
    @Transactional
    public Map<String, Object> delete(Long id) {
        Long userId = UserContext.requireUserId();
        requireOwned(id);
        int rows = itemMapper.update(null, Wrappers.<KnowledgeItem>lambdaUpdate()
                .eq(KnowledgeItem::getId, id)
                .eq(KnowledgeItem::getUserId, userId)
                .set(KnowledgeItem::getDeleted, 1));
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        jdbcTemplate.update("DELETE FROM knowledge_tag WHERE knowledge_id = ?", id);
        jdbcTemplate.update("DELETE FROM memory_link WHERE user_id = ? AND ((src_type = 2 AND src_id = ?) OR (dst_type = 2 AND dst_id = ?))",
                userId, id, id);
        try {
            memoryIndexService.delete(userId, MemoryIndexService.OBJ_KNOWLEDGE, id);
        } catch (Exception e) {
            log.warn("删除知识索引失败 knowledgeId={}", id, e);
        }
        return Map.of("id", String.valueOf(id));
    }

    /** 校验资源归属当前用户；不存在或不属于当前用户统一 40301。 */
    public KnowledgeItem requireOwned(Long id) {
        Long userId = UserContext.requireUserId();
        KnowledgeItem item = itemMapper.selectOne(Wrappers.<KnowledgeItem>lambdaQuery()
                .eq(KnowledgeItem::getId, id)
                .eq(KnowledgeItem::getUserId, userId));
        if (item == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return item;
    }

    /* ---------------- 内部辅助 ---------------- */

    private KnowledgeVO toVO(Long userId, KnowledgeItem item) {
        KnowledgeVO vo = KnowledgeVO.from(item);
        enrich(userId, List.of(vo));
        return vo;
    }

    /** 批量补齐分类名、项目名与标签，避免列表 N+1 查询。 */
    private void enrich(Long userId, List<KnowledgeVO> records) {
        if (records.isEmpty()) {
            return;
        }
        Set<Long> itemIds = new HashSet<>();
        Set<Long> categoryIds = new HashSet<>();
        Set<Long> projectIds = new HashSet<>();
        for (KnowledgeVO vo : records) {
            itemIds.add(vo.getId());
            if (vo.getCategoryId() != null) {
                categoryIds.add(vo.getCategoryId());
            }
            if (vo.getProjectId() != null) {
                projectIds.add(vo.getProjectId());
            }
        }
        Map<Long, String> categoryNames = new HashMap<>();
        if (!categoryIds.isEmpty()) {
            for (KnowledgeCategory c : categoryMapper.selectList(Wrappers.<KnowledgeCategory>lambdaQuery()
                    .eq(KnowledgeCategory::getUserId, userId)
                    .in(KnowledgeCategory::getId, categoryIds))) {
                categoryNames.put(c.getId(), c.getName());
            }
        }
        Map<Long, String> projectNames = new HashMap<>();
        if (!projectIds.isEmpty()) {
            for (Map<String, Object> row : jdbcTemplate.queryForList(
                    "SELECT id, name FROM project WHERE user_id = ? AND deleted = 0 AND id IN (" + inClause(projectIds) + ")", userId)) {
                projectNames.put(num(row.get("id")), str(row.get("name")));
            }
        }
        Map<Long, List<TagVO>> tagMap = new HashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT kt.knowledge_id, t.id, t.name, t.color FROM knowledge_tag kt JOIN tag t ON t.id = kt.tag_id "
                        + "WHERE t.user_id = ? AND kt.knowledge_id IN (" + inClause(itemIds) + ") ORDER BY t.id", userId)) {
            TagVO tag = new TagVO();
            tag.setId(num(row.get("id")));
            tag.setName(str(row.get("name")));
            tag.setColor(str(row.get("color")));
            tagMap.computeIfAbsent(num(row.get("knowledge_id")), k -> new ArrayList<>()).add(tag);
        }
        for (KnowledgeVO vo : records) {
            vo.setCategoryName(vo.getCategoryId() == null ? null : categoryNames.get(vo.getCategoryId()));
            vo.setProjectName(vo.getProjectId() == null ? null : projectNames.get(vo.getProjectId()));
            vo.setTags(tagMap.getOrDefault(vo.getId(), List.of()));
        }
    }

    private List<TagVO> tagsOf(Long userId, Long id) {
        List<TagVO> tags = new ArrayList<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT t.id, t.name, t.color, t.created_at FROM knowledge_tag kt JOIN tag t ON t.id = kt.tag_id "
                        + "WHERE kt.knowledge_id = ? AND t.user_id = ? ORDER BY t.id", id, userId)) {
            TagVO tag = new TagVO();
            tag.setId(num(row.get("id")));
            tag.setName(str(row.get("name")));
            tag.setColor(str(row.get("color")));
            tags.add(tag);
        }
        return tags;
    }

    private List<NamedVO> namedTagsOf(Long userId, Long id) {
        return tagsOf(userId, id).stream().map(t -> NamedVO.of(t.getId(), t.getName(), t.getColor())).toList();
    }

    /** 项目关联：project_id 字段 + memory_link 多态关联（两种来源合并去重）。 */
    private List<NamedVO> projectsOf(Long userId, Long id, Long projectId) {
        List<NamedVO> result = new ArrayList<>();
        String sql = "SELECT DISTINCT project_id FROM ( "
                + "SELECT dst_id AS project_id FROM memory_link WHERE user_id = ? AND src_type = 2 AND src_id = ? AND dst_type = 1 "
                + "UNION SELECT src_id AS project_id FROM memory_link WHERE user_id = ? AND dst_type = 2 AND dst_id = ? AND src_type = 1 "
                + (projectId == null ? "" : "UNION SELECT ? AS project_id ")
                + ") t";
        Object[] args = projectId == null ? new Object[]{userId, id, userId, id}
                : new Object[]{userId, id, userId, id, projectId};
        List<Long> ids = jdbcTemplate.queryForList(sql, Long.class, args).stream().distinct().toList();
        for (Long pid : ids) {
            List<String> names = jdbcTemplate.query(
                    "SELECT name FROM project WHERE id = ? AND user_id = ? AND deleted = 0",
                    (rs, n) -> rs.getString(1), pid, userId);
            if (!names.isEmpty()) {
                result.add(NamedVO.of(pid, names.get(0)));
            }
        }
        return result;
    }

    private void replaceTags(Long userId, Long knowledgeId, List<Long> tagIds) {
        jdbcTemplate.update("DELETE FROM knowledge_tag WHERE knowledge_id = ?", knowledgeId);
        for (Long tagId : tagIds) {
            jdbcTemplate.update("INSERT INTO knowledge_tag (knowledge_id, tag_id) VALUES (?, ?)", knowledgeId, tagId);
        }
    }

    private List<Long> normalizeTagIds(Long userId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        Set<Long> distinct = new java.util.LinkedHashSet<>(tagIds);
        for (Long tagId : distinct) {
            if (tagId == null || count("SELECT COUNT(*) FROM tag WHERE id = ? AND user_id = ?", tagId, userId) == 0) {
                throw new BizException(ErrorCode.FORBIDDEN, "标签不存在或无权访问");
            }
        }
        return new ArrayList<>(distinct);
    }

    /** 与 M6 rebuildKnowledge 保持一致的索引内容，索引失败不阻塞主流程。 */
    private void refreshIndex(KnowledgeItem item) {
        try {
            StringBuilder text = new StringBuilder();
            append(text, item.getTitle());
            append(text, item.getKeywords());
            append(text, item.getSummary());
            if (item.getContent() != null) {
                text.append(truncate(item.getContent(), 2000));
            }
            memoryIndexService.upsert(item.getUserId(), MemoryIndexService.OBJ_KNOWLEDGE, item.getId(),
                    truncate(item.getTitle(), 200), truncate(item.getSummary(), MAX_SUMMARY),
                    truncate(item.getKeywords(), MAX_KEYWORDS), truncate(text.toString().trim(), 8000));
        } catch (Exception e) {
            log.warn("更新知识索引失败 knowledgeId={}", item.getId(), e);
        }
    }

    private void requireCategory(Long userId, Long categoryId) {
        if (count("SELECT COUNT(*) FROM knowledge_category WHERE id = ? AND user_id = ?", categoryId, userId) == 0) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireProject(Long userId, Long projectId) {
        if (count("SELECT COUNT(*) FROM project WHERE id = ? AND user_id = ? AND deleted = 0", projectId, userId) == 0) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireBug(Long userId, Long bugId) {
        if (count("SELECT COUNT(*) FROM bug_record WHERE id = ? AND user_id = ? AND deleted = 0", bugId, userId) == 0) {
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
            throw new BizException(ErrorCode.BAD_REQUEST, "标题不能超过 120 字");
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
        return ids.stream().filter(java.util.Objects::nonNull).map(String::valueOf).collect(Collectors.joining(","));
    }

    private static long num(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private static String str(Object value) {
        return value == null ? null : value.toString();
    }
}
