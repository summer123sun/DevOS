package com.devos.module.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.module.knowledge.dto.CategorySaveRequest;
import com.devos.module.knowledge.dto.CategoryUpdateRequest;
import com.devos.module.knowledge.entity.KnowledgeCategory;
import com.devos.module.knowledge.mapper.KnowledgeCategoryMapper;
import com.devos.module.knowledge.vo.CategoryVO;
import com.devos.security.UserContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** M3 分类树维护：API-19 查询 + G-07 增改删（最多三层、删除时置空条目分类）。 */
@Service
public class CategoryService {

    private static final int MAX_LEVEL = 3;

    private final KnowledgeCategoryMapper categoryMapper;
    private final JdbcTemplate jdbcTemplate;

    public CategoryService(KnowledgeCategoryMapper categoryMapper, JdbcTemplate jdbcTemplate) {
        this.categoryMapper = categoryMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** API-19 分类树（含本分类条目数）。 */
    public List<CategoryVO> tree() {
        Long userId = UserContext.requireUserId();
        List<KnowledgeCategory> all = allOf(userId);
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT category_id, COUNT(*) AS cnt FROM knowledge_item "
                        + "WHERE user_id = ? AND deleted = 0 AND category_id IS NOT NULL GROUP BY category_id", userId)) {
            counts.put(num(row.get("category_id")), num(row.get("cnt")));
        }
        Map<Long, CategoryVO> nodes = new LinkedHashMap<>();
        for (KnowledgeCategory c : all) {
            CategoryVO vo = CategoryVO.from(c);
            vo.setCount(counts.getOrDefault(c.getId(), 0L));
            nodes.put(c.getId(), vo);
        }
        List<CategoryVO> roots = new ArrayList<>();
        for (KnowledgeCategory c : all) {
            CategoryVO vo = nodes.get(c.getId());
            CategoryVO parent = c.getParentId() == null ? null : nodes.get(c.getParentId());
            if (parent == null || parent == vo) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    /** G-07 新建分类。 */
    @Transactional
    public CategoryVO create(CategorySaveRequest request) {
        Long userId = UserContext.requireUserId();
        String name = requireName(request.getName());
        Long parentId = request.getParentId() == null ? 0L : request.getParentId();
        int parentDepth = depthOf(userId, parentId);
        if (parentDepth >= MAX_LEVEL) {
            throw new BizException(ErrorCode.BAD_REQUEST, "分类最多三层");
        }
        if (nameExists(userId, parentId, name, null)) {
            throw new BizException(ErrorCode.CONFLICT, "同一父级下分类名称已存在");
        }
        KnowledgeCategory category = new KnowledgeCategory();
        category.setUserId(userId);
        category.setParentId(parentId);
        category.setName(name);
        category.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        categoryMapper.insert(category);
        return toVO(categoryMapper.selectById(category.getId()), 0);
    }

    /** G-07 修改分类（不传字段表示不修改）。 */
    @Transactional
    public CategoryVO update(Long id, CategoryUpdateRequest request) {
        Long userId = UserContext.requireUserId();
        KnowledgeCategory current = requireOwned(id);
        String name = current.getName();
        if (request.getName() != null) {
            name = requireName(request.getName());
        }
        Long parentId = current.getParentId() == null ? 0L : current.getParentId();
        if (request.getParentId() != null) {
            parentId = request.getParentId();
            if (parentId.equals(id)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "父分类不能是自身");
            }
            List<KnowledgeCategory> all = allOf(userId);
            if (isDescendant(childrenMap(all), id, parentId)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "父分类不能是自身的子分类");
            }
            int parentDepth = depthOf(userId, parentId);
            int subtreeDepth = maxSubtreeDepth(childrenMap(all), id);
            if (parentDepth + subtreeDepth > MAX_LEVEL) {
                throw new BizException(ErrorCode.BAD_REQUEST, "分类最多三层");
            }
        }
        if (nameExists(userId, parentId, name, id)) {
            throw new BizException(ErrorCode.CONFLICT, "同一父级下分类名称已存在");
        }
        categoryMapper.update(null, Wrappers.<KnowledgeCategory>lambdaUpdate()
                .eq(KnowledgeCategory::getId, id)
                .eq(KnowledgeCategory::getUserId, userId)
                .set(KnowledgeCategory::getName, name)
                .set(KnowledgeCategory::getParentId, parentId)
                .set(KnowledgeCategory::getSortNo,
                        request.getSortNo() == null ? (current.getSortNo() == null ? 0 : current.getSortNo()) : request.getSortNo()));
        return toVO(categoryMapper.selectById(id), countOf(userId, id));
    }

    /** G-07 删除分类：连同子分类一起删除，并把这些分类下条目的 category_id 置空。 */
    @Transactional
    public Map<String, Object> delete(Long id) {
        Long userId = UserContext.requireUserId();
        requireOwned(id);
        Set<Long> ids = new HashSet<>();
        List<Long> queue = new ArrayList<>(List.of(id));
        Map<Long, List<KnowledgeCategory>> children = childrenMap(allOf(userId));
        while (!queue.isEmpty()) {
            Long current = queue.remove(0);
            if (!ids.add(current)) {
                continue;
            }
            for (KnowledgeCategory c : children.getOrDefault(current, List.of())) {
                queue.add(c.getId());
            }
        }
        String in = ids.stream().map(String::valueOf).collect(Collectors.joining(","));
        jdbcTemplate.update("UPDATE knowledge_item SET category_id = NULL WHERE user_id = ? AND category_id IN (" + in + ")", userId);
        jdbcTemplate.update("DELETE FROM knowledge_category WHERE user_id = ? AND id IN (" + in + ")", userId);
        return Map.of("id", String.valueOf(id));
    }

    private KnowledgeCategory requireOwned(Long id) {
        Long userId = UserContext.requireUserId();
        KnowledgeCategory category = categoryMapper.selectOne(Wrappers.<KnowledgeCategory>lambdaQuery()
                .eq(KnowledgeCategory::getId, id)
                .eq(KnowledgeCategory::getUserId, userId));
        if (category == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return category;
    }

    private List<KnowledgeCategory> allOf(Long userId) {
        return categoryMapper.selectList(Wrappers.<KnowledgeCategory>lambdaQuery()
                .eq(KnowledgeCategory::getUserId, userId)
                .orderByAsc(KnowledgeCategory::getSortNo)
                .orderByAsc(KnowledgeCategory::getId));
    }

    private int depthOf(Long userId, Long parentId) {
        if (parentId == null || parentId == 0L) {
            return 0;
        }
        int depth = 0;
        Long cursor = parentId;
        Set<Long> seen = new HashSet<>();
        while (cursor != null && cursor != 0L) {
            if (!seen.add(cursor)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "分类层级异常");
            }
            KnowledgeCategory c = categoryMapper.selectOne(Wrappers.<KnowledgeCategory>lambdaQuery()
                    .eq(KnowledgeCategory::getId, cursor)
                    .eq(KnowledgeCategory::getUserId, userId));
            if (c == null) {
                throw new BizException(ErrorCode.FORBIDDEN);
            }
            depth++;
            if (depth > MAX_LEVEL) {
                throw new BizException(ErrorCode.BAD_REQUEST, "分类最多三层");
            }
            cursor = c.getParentId();
        }
        return depth;
    }

    private Map<Long, List<KnowledgeCategory>> childrenMap(List<KnowledgeCategory> all) {
        Map<Long, List<KnowledgeCategory>> map = new HashMap<>();
        for (KnowledgeCategory c : all) {
            Long parent = c.getParentId() == null ? 0L : c.getParentId();
            map.computeIfAbsent(parent, k -> new ArrayList<>()).add(c);
        }
        return map;
    }

    private boolean isDescendant(Map<Long, List<KnowledgeCategory>> children, Long rootId, Long candidateId) {
        for (KnowledgeCategory c : children.getOrDefault(rootId, List.of())) {
            if (c.getId().equals(candidateId) || isDescendant(children, c.getId(), candidateId)) {
                return true;
            }
        }
        return false;
    }

    /** 以 id 为根的子树最大相对深度（自身为 1）。 */
    private int maxSubtreeDepth(Map<Long, List<KnowledgeCategory>> children, Long id) {
        int max = 1;
        for (KnowledgeCategory c : children.getOrDefault(id, List.of())) {
            max = Math.max(max, 1 + maxSubtreeDepth(children, c.getId()));
        }
        return max;
    }

    private boolean nameExists(Long userId, Long parentId, String name, Long excludeId) {
        Long value = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM knowledge_category WHERE user_id = ? AND parent_id = ? AND name = ?"
                        + (excludeId == null ? "" : " AND id <> ?"),
                Long.class, excludeId == null ? new Object[]{userId, parentId, name}
                        : new Object[]{userId, parentId, name, excludeId});
        return value != null && value > 0;
    }

    private long countOf(Long userId, Long categoryId) {
        Long value = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM knowledge_item WHERE user_id = ? AND category_id = ? AND deleted = 0",
                Long.class, userId, categoryId);
        return value == null ? 0 : value;
    }

    private CategoryVO toVO(KnowledgeCategory category, long count) {
        CategoryVO vo = CategoryVO.from(category);
        vo.setCount(count);
        return vo;
    }

    private static String requireName(String name) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "分类名称不能为空");
        }
        if (value.length() > 50) {
            throw new BizException(ErrorCode.BAD_REQUEST, "分类名称不能超过 50 字");
        }
        return value;
    }

    private static long num(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
}
