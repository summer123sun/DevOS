package com.devos.module.bug.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.PageResult;
import com.devos.module.bug.dto.BugSaveRequest;
import com.devos.module.bug.dto.BugSolutionRequest;
import com.devos.module.bug.dto.BugUpdateRequest;
import com.devos.module.bug.entity.BugRecord;
import com.devos.module.bug.entity.BugSolution;
import com.devos.module.bug.mapper.BugRecordMapper;
import com.devos.module.bug.mapper.BugSimilarMapper;
import com.devos.module.bug.mapper.BugSolutionMapper;
import com.devos.module.bug.vo.BugDetailVO;
import com.devos.module.bug.vo.BugSolutionVO;
import com.devos.module.bug.vo.BugVO;
import com.devos.module.bug.vo.SimilarBugVO;
import com.devos.module.memory.service.MemoryIndexService;
import com.devos.security.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * M5 Bug 经验实验室：Bug 登记/编辑/删除、1:1 原因与方案、相似历史问题推荐、统一索引维护。
 * 归属校验统一在 Service 层：UserContext.requireUserId() + id + user_id 条件，查不到 40301。
 */
@Service
public class BugService {

    private static final Logger log = LoggerFactory.getLogger(BugService.class);
    private static final int MAX_TITLE = 200;
    private static final int MAX_ENVIRONMENT = 200;
    private static final int MAX_REF_URL = 255;
    private static final int SIMILAR_LIMIT = 5;

    /** 状态单向相邻流转：0 待处理 → 1 排查中 → 2 已解决 → 3 已关闭 */
    private static final Map<Integer, Set<Integer>> STATUS_TRANSITIONS = Map.of(
            0, Set.of(1),
            1, Set.of(2),
            2, Set.of(3));

    private final BugRecordMapper bugMapper;
    private final BugSolutionMapper solutionMapper;
    private final BugSimilarMapper similarMapper;
    private final JdbcTemplate jdbcTemplate;
    private final MemoryIndexService memoryIndexService;

    public BugService(BugRecordMapper bugMapper, BugSolutionMapper solutionMapper,
                      BugSimilarMapper similarMapper, JdbcTemplate jdbcTemplate,
                      MemoryIndexService memoryIndexService) {
        this.bugMapper = bugMapper;
        this.solutionMapper = solutionMapper;
        this.similarMapper = similarMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.memoryIndexService = memoryIndexService;
    }

    /** API-25 分页查询（projectId、status、keyword 筛选）。 */
    public PageResult<BugVO> list(long page, long size, Long projectId, Integer status,
                                  String keyword, String sort) {
        Long userId = UserContext.requireUserId();
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<BugRecord> wrapper = Wrappers.<BugRecord>lambdaQuery()
                .eq(BugRecord::getUserId, userId);
        if (projectId != null) {
            wrapper.eq(BugRecord::getProjectId, projectId);
        }
        if (status != null) {
            if (status < 0 || status > 3) {
                throw new BizException(ErrorCode.BAD_REQUEST, "状态不合法");
            }
            wrapper.eq(BugRecord::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(BugRecord::getTitle, kw)
                    .or().like(BugRecord::getEnvironment, kw)
                    .or().like(BugRecord::getErrorMessage, kw));
        }
        applySort(wrapper, sort);
        Page<BugRecord> result = bugMapper.selectPage(new Page<>(p, s), wrapper);
        List<BugVO> records = result.getRecords().stream().map(BugVO::from).toList();
        enrich(userId, records);
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    private void applySort(LambdaQueryWrapper<BugRecord> wrapper, String sort) {
        String value = sort == null ? "" : sort.trim();
        switch (value) {
            case "", "happenedAt,desc" -> wrapper.orderByDesc(BugRecord::getHappenedAt);
            case "createdAt,desc" -> wrapper.orderByDesc(BugRecord::getCreatedAt);
            case "updatedAt,desc" -> wrapper.orderByDesc(BugRecord::getUpdatedAt);
            case "title,asc" -> wrapper.orderByAsc(BugRecord::getTitle);
            default -> throw new BizException(ErrorCode.BAD_REQUEST, "不支持的排序字段");
        }
        wrapper.orderByDesc(BugRecord::getId);
    }

    /** API-26 登记 Bug。 */
    @Transactional
    public BugVO create(BugSaveRequest request) {
        Long userId = UserContext.requireUserId();
        String title = requireTitle(request.getTitle());
        String environment = checkLength(request.getEnvironment(), MAX_ENVIRONMENT, "环境不能超过 200 字");
        int status = request.getStatus() == null ? 0 : request.getStatus();
        if (status < 0 || status > 3) {
            throw new BizException(ErrorCode.BAD_REQUEST, "状态不合法");
        }
        Long projectId = normalizeRef(request.getProjectId());
        if (projectId != null) {
            requireProject(userId, projectId);
        }
        if (request.getReproduceStep() == null || request.getReproduceStep().isBlank()) {
            // 温和提示：允许缺复现步骤登记，记录日志供后续补全
            log.info("Bug 登记时缺少复现步骤，允许保存 title={}", title);
        }
        BugRecord record = new BugRecord();
        record.setUserId(userId);
        record.setProjectId(projectId);
        record.setTitle(title);
        record.setEnvironment(trimToNull(environment));
        record.setErrorMessage(trimToNull(request.getErrorMessage()));
        record.setReproduceStep(trimToNull(request.getReproduceStep()));
        record.setStatus(status);
        record.setHappenedAt(request.getHappenedAt() == null ? LocalDateTime.now() : request.getHappenedAt());
        record.setVersion(0);
        record.setDeleted(0);
        bugMapper.insert(record);
        BugRecord saved = bugMapper.selectById(record.getId());
        refreshIndex(saved, null);
        return toVO(userId, saved);
    }

    /** API-27 提交原因与解决方案（1:1 upsert，状态置 2 已解决并写 resolved_at）。 */
    @Transactional
    public BugVO submitSolution(Long id, BugSolutionRequest request) {
        Long userId = UserContext.requireUserId();
        BugRecord bug = requireOwned(id);
        if (bug.getStatus() != null && bug.getStatus() >= 3) {
            throw new BizException(ErrorCode.CONFLICT, "已关闭的 Bug 不允许再提交解决方案");
        }
        String refUrl = checkLength(request.getRefUrl(), MAX_REF_URL, "参考链接不能超过 255 字符");
        int verified = request.getVerified() == null || request.getVerified() == 0 ? 0 : 1;
        BugSolution existing = solutionMapper.selectOne(Wrappers.<BugSolution>lambdaQuery()
                .eq(BugSolution::getBugId, id)
                .eq(BugSolution::getUserId, userId));
        if (existing == null) {
            BugSolution solution = new BugSolution();
            solution.setBugId(id);
            solution.setUserId(userId);
            solution.setCause(trimToNull(request.getCause()));
            solution.setSolution(trimToNull(request.getSolution()));
            solution.setRefUrl(trimToNull(refUrl));
            solution.setVerified(verified);
            solutionMapper.insert(solution);
        } else {
            solutionMapper.update(null, Wrappers.<BugSolution>lambdaUpdate()
                    .eq(BugSolution::getId, existing.getId())
                    .eq(BugSolution::getBugId, id)
                    .eq(BugSolution::getUserId, userId)
                    .set(BugSolution::getCause, trimToNull(request.getCause()))
                    .set(BugSolution::getSolution, trimToNull(request.getSolution()))
                    .set(BugSolution::getRefUrl, trimToNull(refUrl))
                    .set(BugSolution::getVerified, verified));
        }
        bugMapper.update(null, Wrappers.<BugRecord>lambdaUpdate()
                .eq(BugRecord::getId, id)
                .eq(BugRecord::getUserId, userId)
                .set(BugRecord::getStatus, 2)
                .set(BugRecord::getResolvedAt, bug.getResolvedAt() == null ? LocalDateTime.now() : bug.getResolvedAt()));
        BugRecord saved = bugMapper.selectById(id);
        BugSolution solution = solutionMapper.selectOne(Wrappers.<BugSolution>lambdaQuery()
                .eq(BugSolution::getBugId, id).eq(BugSolution::getUserId, userId));
        refreshIndex(saved, solution);
        return toVO(userId, saved);
    }

    /** API-28 相似历史问题推荐（前 5 条，排除自身）。 */
    public List<SimilarBugVO> similar(Long id) {
        Long userId = UserContext.requireUserId();
        BugRecord bug = requireOwned(id);
        LinkedHashSet<String> terms = extractTerms(bug.getTitle(), bug.getErrorMessage());
        if (terms.isEmpty()) {
            return List.of();
        }
        String booleanExpr = String.join(" ", terms);
        String likePattern = "%" + escapeLike(terms.iterator().next()) + "%";
        try {
            List<SimilarBugVO> rows = similarMapper.findSimilar(userId, id, booleanExpr, likePattern, SIMILAR_LIMIT);
            for (SimilarBugVO vo : rows) {
                vo.setRoute("/bugs/" + vo.getId());
            }
            return rows;
        } catch (Exception e) {
            // 全文检索降级：无匹配或索引不可用时返回空数组，不阻塞主流程
            log.warn("相似问题检索降级 bugId={}", id, e);
            return List.of();
        }
    }

    /** API-41 Bug 详情。 */
    public BugDetailVO detail(Long id) {
        Long userId = UserContext.requireUserId();
        BugRecord bug = requireOwned(id);
        BugDetailVO vo = BugDetailVO.from(bug);
        if (bug.getProjectId() != null) {
            vo.setProjectName(projectName(userId, bug.getProjectId()));
        }
        BugSolution solution = solutionMapper.selectOne(Wrappers.<BugSolution>lambdaQuery()
                .eq(BugSolution::getBugId, id)
                .eq(BugSolution::getUserId, userId));
        if (solution != null) {
            vo.setSolution(BugSolutionVO.from(solution));
        }
        return vo;
    }

    /** G-04 修改 Bug（含单向状态流转与乐观锁）。 */
    @Transactional
    public BugVO update(Long id, BugUpdateRequest request) {
        Long userId = UserContext.requireUserId();
        BugRecord current = requireOwned(id);
        int currentStatus = current.getStatus() == null ? 0 : current.getStatus();
        LambdaUpdateWrapper<BugRecord> wrapper = Wrappers.<BugRecord>lambdaUpdate()
                .eq(BugRecord::getId, id)
                .eq(BugRecord::getUserId, userId)
                .eq(BugRecord::getVersion, request.getVersion());
        if (request.getTitle() != null) {
            wrapper.set(BugRecord::getTitle, requireTitle(request.getTitle()));
        }
        if (request.getEnvironment() != null) {
            wrapper.set(BugRecord::getEnvironment, trimToNull(checkLength(request.getEnvironment(), MAX_ENVIRONMENT, "环境不能超过 200 字")));
        }
        if (request.getErrorMessage() != null) {
            wrapper.set(BugRecord::getErrorMessage, trimToNull(request.getErrorMessage()));
        }
        if (request.getReproduceStep() != null) {
            wrapper.set(BugRecord::getReproduceStep, trimToNull(request.getReproduceStep()));
        }
        if (request.getProjectId() != null) {
            Long projectId = normalizeRef(request.getProjectId());
            if (projectId == null) {
                wrapper.setSql("project_id = NULL");
            } else {
                requireProject(userId, projectId);
                wrapper.set(BugRecord::getProjectId, projectId);
            }
        }
        if (request.getHappenedAt() != null) {
            wrapper.set(BugRecord::getHappenedAt, request.getHappenedAt());
        }
        if (request.getStatus() != null && !request.getStatus().equals(currentStatus)) {
            // 状态单向相邻流转 0→1→2→3，跳级与回退均 40901
            Set<Integer> allowed = STATUS_TRANSITIONS.getOrDefault(currentStatus, Set.of());
            if (!allowed.contains(request.getStatus())) {
                throw new BizException(ErrorCode.CONFLICT, "不允许的状态流转");
            }
            wrapper.set(BugRecord::getStatus, request.getStatus());
            if (request.getStatus() == 2 && current.getResolvedAt() == null) {
                wrapper.set(BugRecord::getResolvedAt, LocalDateTime.now());
            }
        }
        wrapper.set(BugRecord::getVersion, request.getVersion() + 1);
        int rows = bugMapper.update(null, wrapper);
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        BugRecord saved = bugMapper.selectById(id);
        BugSolution solution = solutionMapper.selectOne(Wrappers.<BugSolution>lambdaQuery()
                .eq(BugSolution::getBugId, id).eq(BugSolution::getUserId, userId));
        refreshIndex(saved, solution);
        return toVO(userId, saved);
    }

    /** G-04 逻辑删除：清方案、标签无关、清关联与索引。 */
    @Transactional
    public Map<String, Object> delete(Long id) {
        Long userId = UserContext.requireUserId();
        requireOwned(id);
        int rows = bugMapper.update(null, Wrappers.<BugRecord>lambdaUpdate()
                .eq(BugRecord::getId, id)
                .eq(BugRecord::getUserId, userId)
                .set(BugRecord::getDeleted, 1));
        if (rows == 0) {
            throw new BizException(ErrorCode.CONFLICT, "内容已被修改，请刷新后重试");
        }
        solutionMapper.delete(Wrappers.<BugSolution>lambdaQuery()
                .eq(BugSolution::getBugId, id)
                .eq(BugSolution::getUserId, userId));
        jdbcTemplate.update("DELETE FROM memory_link WHERE user_id = ? AND ((src_type = 4 AND src_id = ?) OR (dst_type = 4 AND dst_id = ?))",
                userId, id, id);
        try {
            memoryIndexService.delete(userId, MemoryIndexService.OBJ_BUG, id);
        } catch (Exception e) {
            log.warn("删除 Bug 索引失败 bugId={}", id, e);
        }
        return Map.of("id", String.valueOf(id));
    }

    /** 校验资源归属当前用户；不存在或不属于当前用户统一 40301。 */
    public BugRecord requireOwned(Long id) {
        Long userId = UserContext.requireUserId();
        BugRecord bug = bugMapper.selectOne(Wrappers.<BugRecord>lambdaQuery()
                .eq(BugRecord::getId, id)
                .eq(BugRecord::getUserId, userId));
        if (bug == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return bug;
    }

    /* ---------------- 内部辅助 ---------------- */

    private BugVO toVO(Long userId, BugRecord bug) {
        BugVO vo = BugVO.from(bug);
        if (bug.getProjectId() != null) {
            Map<Long, String> projectNames = projectNames(userId, Set.of(bug.getProjectId()));
            vo.setProjectName(projectNames.get(bug.getProjectId()));
        }
        vo.setHasSolution(solutionMapper.selectCount(Wrappers.<BugSolution>lambdaQuery()
                .eq(BugSolution::getBugId, bug.getId())
                .eq(BugSolution::getUserId, userId)) > 0);
        return vo;
    }

    private void enrich(Long userId, List<BugVO> records) {
        if (records.isEmpty()) {
            return;
        }
        Set<Long> ids = new java.util.HashSet<>();
        Set<Long> projectIds = new java.util.HashSet<>();
        for (BugVO vo : records) {
            ids.add(vo.getId());
            if (vo.getProjectId() != null) {
                projectIds.add(vo.getProjectId());
            }
        }
        Map<Long, String> projectNames = projectIds.isEmpty() ? Map.of() : projectNames(userId, projectIds);
        List<Long> withSolution = jdbcTemplate.queryForList(
                "SELECT bug_id FROM bug_solution WHERE user_id = ? AND bug_id IN (" + inClause(ids) + ")", Long.class, userId);
        Set<Long> solutionSet = new java.util.HashSet<>(withSolution);
        for (BugVO vo : records) {
            vo.setProjectName(vo.getProjectId() == null ? null : projectNames.get(vo.getProjectId()));
            vo.setHasSolution(solutionSet.contains(vo.getId()));
        }
    }

    private Map<Long, String> projectNames(Long userId, Set<Long> projectIds) {
        Map<Long, String> result = new HashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(
                "SELECT id, name FROM project WHERE user_id = ? AND deleted = 0 AND id IN (" + inClause(projectIds) + ")", userId)) {
            result.put(((Number) row.get("id")).longValue(), str(row.get("name")));
        }
        return result;
    }

    private String projectName(Long userId, Long projectId) {
        List<String> names = jdbcTemplate.query(
                "SELECT name FROM project WHERE id = ? AND user_id = ? AND deleted = 0",
                (rs, n) -> rs.getString(1), projectId, userId);
        return names.isEmpty() ? null : names.get(0);
    }

    /** 与 M6 rebuildBugs 保持一致的索引内容，索引失败不阻塞主流程。 */
    private void refreshIndex(BugRecord bug, BugSolution solution) {
        try {
            String title = bug.getTitle();
            String environment = bug.getEnvironment();
            String errorMessage = bug.getErrorMessage();
            String summary = truncate(errorMessage != null ? errorMessage : title, 300);
            StringBuilder text = new StringBuilder();
            append(text, title);
            append(text, environment);
            if (errorMessage != null) {
                text.append(truncate(errorMessage, 1500)).append(' ');
            }
            if (bug.getReproduceStep() != null) {
                text.append(truncate(bug.getReproduceStep(), 800)).append(' ');
            }
            if (solution != null) {
                append(text, solution.getCause() == null ? null : truncate(solution.getCause(), 800));
                append(text, solution.getSolution() == null ? null : truncate(solution.getSolution(), 800));
            }
            memoryIndexService.upsert(bug.getUserId(), MemoryIndexService.OBJ_BUG, bug.getId(),
                    truncate(title, 200), summary, truncate(environment, 255), truncate(text.toString().trim(), 8000));
        } catch (Exception e) {
            log.warn("更新 Bug 索引失败 bugId={}", bug.getId(), e);
        }
    }

    /** 与 M6 naturalLanguageHits 对齐：CJK 二元组 + 英文数字词，空格 OR 召回。 */
    private static LinkedHashSet<String> extractTerms(String... sources) {
        StringBuilder raw = new StringBuilder();
        for (String s : sources) {
            if (s != null) {
                raw.append(s).append(' ');
            }
        }
        String cleaned = raw.toString().replaceAll("[^\\p{IsHan}A-Za-z0-9]+", " ").toLowerCase(Locale.ROOT).trim();
        LinkedHashSet<String> termSet = new LinkedHashSet<>();
        if (cleaned.isEmpty()) {
            return termSet;
        }
        for (String token : cleaned.split("\\s+")) {
            if (token.isEmpty()) {
                continue;
            }
            boolean hasHan = token.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN);
            if (!hasHan) {
                if (token.length() >= 2 && termSet.size() < 24) {
                    termSet.add(token);
                }
                continue;
            }
            int[] cps = token.codePoints().toArray();
            if (cps.length == 1) {
                termSet.add(token);
            } else {
                for (int i = 0; i + 1 < cps.length && termSet.size() < 24; i++) {
                    termSet.add(new String(cps, i, 2));
                }
            }
        }
        return termSet;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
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
            throw new BizException(ErrorCode.BAD_REQUEST, "标题不能超过 200 字");
        }
        return value;
    }

    private static String checkLength(String value, int max, String message) {
        if (value != null && value.length() > max) {
            throw new BizException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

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

    private static String inClause(Collection<Long> ids) {
        return ids.stream().filter(java.util.Objects::nonNull).map(String::valueOf).collect(Collectors.joining(","));
    }

    private static String str(Object value) {
        return value == null ? null : value.toString();
    }
}
