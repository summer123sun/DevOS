package com.devos.module.memory.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.module.memory.dto.LinkCreateRequest;
import com.devos.module.memory.entity.MemoryLink;
import com.devos.module.memory.mapper.MemoryLinkMapper;
import com.devos.module.memory.vo.LinkItemVO;
import com.devos.module.memory.vo.LinkVO;
import com.devos.security.UserContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * M6 内容关联：业务资源关联（knowledge_relation）统一写 memory_link 多态字段。
 * src_type / dst_type：1 项目，2 知识，3 代码，4 Bug。
 */
@Service
public class MemoryLinkService {

    private static final Set<String> RELATIONS = Set.of("belong", "related", "solve", "cite");
    private static final Map<Integer, String> TYPE_NAMES = Map.of(1, "项目", 2, "知识", 3, "代码", 4, "Bug");
    private static final Map<Integer, String> ROUTE_PREFIX = Map.of(1, "/projects/", 2, "/knowledge/", 3, "/snippets/", 4, "/bugs/");

    private final MemoryLinkMapper linkMapper;
    private final JdbcTemplate jdbcTemplate;

    public MemoryLinkService(MemoryLinkMapper linkMapper, JdbcTemplate jdbcTemplate) {
        this.linkMapper = linkMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public LinkVO create(LinkCreateRequest request) {
        Long userId = UserContext.requireUserId();
        int srcType = request.getSrcType();
        int dstType = request.getDstType();
        String relation = request.getRelation() == null || request.getRelation().isBlank()
                ? "related" : request.getRelation().trim();
        if (!RELATIONS.contains(relation)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "关系词仅支持 belong、related、solve、cite");
        }
        if (srcType == dstType && request.getSrcId().equals(request.getDstId())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能关联资源自身");
        }
        String srcTitle = titleOf(userId, srcType, request.getSrcId());
        if (srcTitle == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "源资源不存在或无权访问");
        }
        String dstTitle = titleOf(userId, dstType, request.getDstId());
        if (dstTitle == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "目标资源不存在或无权访问");
        }
        long duplicated = linkMapper.selectCount(Wrappers.<MemoryLink>lambdaQuery()
                .eq(MemoryLink::getUserId, userId)
                .eq(MemoryLink::getSrcType, srcType).eq(MemoryLink::getSrcId, request.getSrcId())
                .eq(MemoryLink::getDstType, dstType).eq(MemoryLink::getDstId, request.getDstId())
                .eq(MemoryLink::getRelation, relation));
        if (duplicated > 0) {
            throw new BizException(ErrorCode.CONFLICT, "关联已存在");
        }
        MemoryLink link = new MemoryLink();
        link.setUserId(userId);
        link.setSrcType(srcType);
        link.setSrcId(request.getSrcId());
        link.setDstType(dstType);
        link.setDstId(request.getDstId());
        link.setRelation(relation);
        linkMapper.insert(link);

        Long projectId = srcType == 1 ? request.getSrcId() : (dstType == 1 ? request.getDstId() : null);
        if (projectId != null) {
            addProjectEvent(userId, projectId, "新增内容关联",
                    typeName(srcType) + "《" + srcTitle + "》 → " + typeName(dstType) + "《" + dstTitle + "》", dstType, request.getDstId());
        }
        return LinkVO.from(linkMapper.selectById(link.getId()));
    }

    @Transactional
    public Map<String, Object> delete(Long id) {
        Long userId = UserContext.requireUserId();
        MemoryLink link = linkMapper.selectOne(Wrappers.<MemoryLink>lambdaQuery()
                .eq(MemoryLink::getId, id).eq(MemoryLink::getUserId, userId));
        if (link == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        linkMapper.deleteById(id);
        Long projectId = link.getSrcType() == 1 ? link.getSrcId() : (link.getDstType() == 1 ? link.getDstId() : null);
        if (projectId != null && titleOf(userId, 1, projectId) != null) {
            String srcTitle = titleOf(userId, link.getSrcType(), link.getSrcId());
            String dstTitle = titleOf(userId, link.getDstType(), link.getDstId());
            addProjectEvent(userId, projectId, "解除内容关联",
                    typeName(link.getSrcType()) + "《" + (srcTitle == null ? "已删除内容" : srcTitle) + "》 ✕ "
                            + typeName(link.getDstType()) + "《" + (dstTitle == null ? "已删除内容" : dstTitle) + "》",
                    null, null);
        }
        return Map.of("id", String.valueOf(id));
    }

    public List<LinkItemVO> listByResource(Integer resourceType, Long resourceId) {
        Long userId = UserContext.requireUserId();
        if (resourceType == null || !TYPE_NAMES.containsKey(resourceType)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "资源类型不合法");
        }
        if (titleOf(userId, resourceType, resourceId) == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        List<MemoryLink> links = linkMapper.selectList(Wrappers.<MemoryLink>lambdaQuery()
                .eq(MemoryLink::getUserId, userId)
                .and(w -> w.eq(MemoryLink::getSrcType, resourceType).eq(MemoryLink::getSrcId, resourceId)
                        .or()
                        .eq(MemoryLink::getDstType, resourceType).eq(MemoryLink::getDstId, resourceId))
                .orderByDesc(MemoryLink::getCreatedAt));
        List<LinkItemVO> items = new ArrayList<>();
        for (MemoryLink link : links) {
            boolean isSrc = link.getSrcType().equals(resourceType) && link.getSrcId().equals(resourceId);
            int counterpartType = isSrc ? link.getDstType() : link.getSrcType();
            Long counterpartId = isSrc ? link.getDstId() : link.getSrcId();
            String counterpartTitle = titleOf(userId, counterpartType, counterpartId);
            if (counterpartTitle == null) {
                continue;
            }
            LinkItemVO vo = new LinkItemVO();
            vo.setId(link.getId());
            vo.setRelation(link.getRelation());
            vo.setDirection(isSrc ? "src" : "dst");
            vo.setCounterpartType(counterpartType);
            vo.setCounterpartTypeName(typeName(counterpartType));
            vo.setCounterpartId(counterpartId);
            vo.setCounterpartTitle(counterpartTitle);
            vo.setCounterpartRoute(ROUTE_PREFIX.get(counterpartType) + counterpartId);
            vo.setCreatedAt(link.getCreatedAt());
            items.add(vo);
        }
        return items;
    }

    private String titleOf(Long userId, int type, Long id) {
        String sql = switch (type) {
            case 1 -> "SELECT name FROM project WHERE id = ? AND user_id = ? AND deleted = 0";
            case 2 -> "SELECT title FROM knowledge_item WHERE id = ? AND user_id = ? AND deleted = 0";
            case 3 -> "SELECT title FROM code_snippet WHERE id = ? AND user_id = ? AND deleted = 0";
            case 4 -> "SELECT title FROM bug_record WHERE id = ? AND user_id = ? AND deleted = 0";
            default -> null;
        };
        if (sql == null) {
            return null;
        }
        List<String> rows = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString(1), id, userId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void addProjectEvent(Long userId, Long projectId, String title, String content, Integer refType, Long refId) {
        jdbcTemplate.update(
                "INSERT INTO project_event (id, project_id, user_id, event_type, title, content, ref_type, ref_id) VALUES (?, ?, ?, 2, ?, ?, ?, ?)",
                com.baomidou.mybatisplus.core.toolkit.IdWorker.getId(), projectId, userId, title,
                truncate(content, 5000), refType, refId);
        jdbcTemplate.update("UPDATE project SET last_active_at = NOW() WHERE id = ? AND user_id = ? AND deleted = 0", projectId, userId);
    }

    private static String typeName(int type) {
        return TYPE_NAMES.getOrDefault(type, "未知");
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
