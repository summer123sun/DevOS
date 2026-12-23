package com.devos.module.memory.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.module.memory.mapper.MemorySearchMapper;
import com.devos.module.memory.mapper.MemorySearchRow;
import com.devos.module.memory.vo.SearchGroupVO;
import com.devos.module.memory.vo.SearchHitVO;
import com.devos.module.memory.vo.SearchResultVO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * M6 全局检索：MySQL 全文索引（ngram）+ 权重排序 + 高亮；单字召回降级为 LIKE；全量索引重建。
 */
@Service
public class MemorySearchService {

    private static final int[] ALL_TYPES = {1, 2, 3, 4};
    private static final Map<Integer, String[]> TYPE_META = Map.of(
            1, new String[]{"project", "项目", "/projects/"},
            2, new String[]{"knowledge", "知识", "/knowledge/"},
            3, new String[]{"snippet", "代码", "/snippets/"},
            4, new String[]{"bug", "Bug", "/bugs/"});

    private final MemorySearchMapper searchMapper;
    private final JdbcTemplate jdbcTemplate;

    public MemorySearchService(MemorySearchMapper searchMapper, JdbcTemplate jdbcTemplate) {
        this.searchMapper = searchMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    public SearchResultVO search(Long userId, String q, String typeParam, long page, long size, boolean includeArchived) {
        long begin = System.currentTimeMillis();
        QueryParts parts = parseQuery(q);
        List<Integer> types = parseTypes(typeParam);
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        long offset = (p - 1) * s;

        List<SearchGroupVO> groups = new ArrayList<>();
        long total = 0;
        for (Integer objType : types) {
            long count = searchMapper.countByType(userId, objType, parts.booleanExpr, parts.likePattern, includeArchived);
            if (count == 0) {
                continue;
            }
            List<MemorySearchRow> rows = searchMapper.searchByType(userId, objType, parts.booleanExpr, parts.likePattern, includeArchived, offset, s);
            String[] meta = TYPE_META.get(objType);
            SearchGroupVO group = new SearchGroupVO();
            group.setType(meta[0]);
            group.setTypeName(meta[1]);
            group.setTotal(count);
            group.setPage(p);
            group.setSize(s);
            group.setRecords(rows.stream().map(row -> toHit(row, parts.positiveTerms)).toList());
            groups.add(group);
            total += count;
        }

        SearchResultVO result = new SearchResultVO();
        result.setTotal(total);
        result.setTook(System.currentTimeMillis() - begin);
        result.setQuery(parts.rawQuery);
        result.setGroups(groups);
        return result;
    }

    /**
     * 供 AI 助手取上下文：跨类型按加权得分排序取前 N 条。
     * 先用关键词布尔检索；自然语言问句（如“缓存穿透怎么处理？”）召回为空时，
     * 降级为字二元组 OR 召回 + 字面重合度过滤排序，避免整句作为一个布尔词导致零命中。
     */
    public List<SearchHitVO> topHits(Long userId, String q, int limit) {
        QueryParts parts = parseQuery(q);
        List<SearchHitVO> hits = collectTopHits(userId, parts.booleanExpr, parts.likePattern, parts.positiveTerms, limit);
        if (!hits.isEmpty()) {
            return hits;
        }
        return naturalLanguageHits(userId, q, limit);
    }

    private List<SearchHitVO> collectTopHits(Long userId, String booleanExpr, String likePattern, List<String> terms, int limit) {
        int fetch = Math.max(limit, 8);
        List<SearchHitVO> all = new ArrayList<>();
        for (int objType : ALL_TYPES) {
            List<MemorySearchRow> rows = searchMapper.searchByType(userId, objType, booleanExpr, likePattern, false, 0, fetch);
            for (MemorySearchRow row : rows) {
                all.add(toHit(row, terms));
            }
        }
        all.sort(Comparator.comparingDouble((SearchHitVO h) -> h.getScore() == null ? 0.0 : h.getScore())
                .reversed()
                .thenComparing(SearchHitVO::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return all.stream().limit(limit).toList();
    }

    /** 自然语言问句降级召回：CJK 按二元组（与 ngram_token_size=2 对齐）、英文数字按词切分，OR 召回避噪排序 */
    private List<SearchHitVO> naturalLanguageHits(Long userId, String q, int limit) {
        String cleaned = q == null ? "" : q.replaceAll("[^\\p{IsHan}A-Za-z0-9]+", " ").toLowerCase(Locale.ROOT).trim();
        if (cleaned.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> termSet = new LinkedHashSet<>();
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
        if (termSet.isEmpty()) {
            return List.of();
        }
        List<String> terms = new ArrayList<>(termSet);
        String expr = String.join(" ", terms);
        String likePattern = "%" + escapeLike(terms.get(0)) + "%";
        int fetch = Math.max(limit, 12);
        int minOverlap = Math.min(2, terms.size());

        record Scored(SearchHitVO hit, int overlap) {
        }
        List<Scored> candidates = new ArrayList<>();
        for (int objType : ALL_TYPES) {
            List<MemorySearchRow> rows = searchMapper.searchByType(userId, objType, expr, likePattern, false, 0, fetch);
            for (MemorySearchRow row : rows) {
                StringBuilder sb = new StringBuilder();
                if (row.getTitle() != null) {
                    sb.append(row.getTitle()).append(' ');
                }
                if (row.getSummary() != null) {
                    sb.append(row.getSummary()).append(' ');
                }
                if (row.getSearchText() != null) {
                    sb.append(row.getSearchText());
                }
                String haystack = sb.toString().toLowerCase(Locale.ROOT);
                int overlap = 0;
                for (String term : terms) {
                    if (haystack.contains(term)) {
                        overlap++;
                    }
                }
                if (overlap >= minOverlap) {
                    candidates.add(new Scored(toHit(row, terms), overlap));
                }
            }
        }
        candidates.sort(Comparator.comparingInt(Scored::overlap).reversed()
                .thenComparing((Scored s) -> s.hit().getScore() == null ? 0.0 : s.hit().getScore(), Comparator.<Double>reverseOrder())
                .thenComparing((Scored s) -> s.hit().getUpdatedAt(), Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())));
        return candidates.stream().limit(limit).map(Scored::hit).toList();
    }

    private QueryParts parseQuery(String q) {
        String raw = q == null ? "" : q.trim();
        if (raw.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请输入搜索关键词");
        }
        List<String> positive = new ArrayList<>();
        List<String> negative = new ArrayList<>();
        for (String token : raw.split("\\s+")) {
            if (token.isEmpty()) {
                continue;
            }
            boolean neg = token.startsWith("-");
            String body = (neg || token.startsWith("+")) ? token.substring(1) : token;
            String term = sanitize(body);
            if (term.isEmpty()) {
                continue;
            }
            if (neg) {
                negative.add(term);
            } else {
                positive.add(term);
            }
        }
        if (positive.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请输入搜索关键词");
        }
        StringBuilder expr = new StringBuilder();
        for (String term : positive) {
            if (term.length() >= 2) {
                expr.append('+').append(term).append(' ');
            }
        }
        for (String term : negative) {
            if (term.length() >= 2) {
                expr.append('-').append(term).append(' ');
            }
        }
        String booleanExpr = expr.toString().trim().isEmpty() ? null : expr.toString().trim();
        String likePattern = "%" + escapeLike(positive.get(0)) + "%";
        return new QueryParts(raw, positive, negative, booleanExpr, likePattern);
    }

    private List<Integer> parseTypes(String typeParam) {
        Set<Integer> types = new LinkedHashSet<>();
        if (typeParam == null || typeParam.isBlank() || "all".equalsIgnoreCase(typeParam.trim())) {
            for (int t : ALL_TYPES) {
                types.add(t);
            }
            return new ArrayList<>(types);
        }
        for (String piece : typeParam.split(",")) {
            String value = piece.trim().toLowerCase(Locale.ROOT);
            if (value.isEmpty() || "all".equals(value)) {
                continue;
            }
            switch (value) {
                case "project", "1" -> types.add(1);
                case "knowledge", "2" -> types.add(2);
                case "snippet", "3" -> types.add(3);
                case "bug", "4" -> types.add(4);
                default -> throw new BizException(ErrorCode.BAD_REQUEST, "不支持的内容类型：" + value);
            }
        }
        if (types.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择要检索的内容类型");
        }
        return new ArrayList<>(types);
    }

    private SearchHitVO toHit(MemorySearchRow row, List<String> terms) {
        String[] meta = TYPE_META.get(row.getObjType());
        SearchHitVO vo = new SearchHitVO();
        vo.setSourceType(meta[0]);
        vo.setSourceId(row.getObjId());
        vo.setTitle(row.getTitle());
        vo.setSummary(row.getSummary());
        String text = row.getSearchText();
        if (text == null || text.isBlank()) {
            text = row.getSummary() == null ? row.getTitle() : row.getSummary();
        }
        vo.setSnippet(buildSnippet(text, terms));
        vo.setHitField(hitField(row, terms));
        vo.setRoute(meta[2] + row.getObjId());
        vo.setScore(row.getScore() == null ? 0.0 : Math.round(row.getScore() * 10000.0) / 10000.0);
        vo.setUpdatedAt(row.getUpdatedAt());
        vo.setPlainContent(truncate(text, 800));
        return vo;
    }

    private String hitField(MemorySearchRow row, List<String> terms) {
        String title = row.getTitle() == null ? "" : row.getTitle().toLowerCase(Locale.ROOT);
        String keywords = row.getKeywords() == null ? "" : row.getKeywords().toLowerCase(Locale.ROOT);
        for (String term : terms) {
            if (title.contains(term.toLowerCase(Locale.ROOT))) {
                return "title";
            }
        }
        for (String term : terms) {
            if (keywords.contains(term.toLowerCase(Locale.ROOT))) {
                return "keywords";
            }
        }
        return "content";
    }

    private String buildSnippet(String text, List<String> terms) {
        String lower = text.toLowerCase(Locale.ROOT);
        int hitIndex = -1;
        String hitTerm = null;
        for (String term : terms) {
            int idx = lower.indexOf(term.toLowerCase(Locale.ROOT));
            if (idx >= 0 && (hitIndex < 0 || idx < hitIndex)) {
                hitIndex = idx;
                hitTerm = term;
            }
        }
        int start;
        int end;
        if (hitIndex < 0) {
            start = 0;
            end = Math.min(text.length(), 100);
        } else {
            start = Math.max(0, hitIndex - 40);
            end = Math.min(text.length(), hitIndex + hitTerm.length() + 80);
        }
        String window = text.substring(start, end);
        String escaped = escapeHtml(window);
        List<String> ordered = new ArrayList<>(terms);
        ordered.sort(Comparator.comparingInt(String::length).reversed());
        for (String term : ordered) {
            String escapedTerm = escapeHtml(term);
            Pattern pattern = Pattern.compile(Pattern.quote(escapedTerm), Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(escaped);
            if (matcher.find()) {
                escaped = matcher.replaceAll("<mark>" + Matcher.quoteReplacement(escapedTerm) + "</mark>");
            }
        }
        return (start > 0 ? "…" : "") + escaped + (end < text.length() ? "…" : "");
    }

    /**
     * 全量重建 memory_item：先清空再按业务表重建（事务内原子替换，M6 FR-6.4）。
     */
    @Transactional
    public Map<String, Object> rebuildAll() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        jdbcTemplate.update("DELETE FROM memory_item");
        counts.put("project", rebuildProjects());
        counts.put("knowledge", rebuildKnowledge());
        counts.put("snippet", rebuildSnippets());
        counts.put("bug", rebuildBugs());
        counts.put("learningRecord", rebuildLearningRecords());
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        counts.put("total", total);
        Map<String, Object> result = new LinkedHashMap<>(counts);
        return result;
    }

    private int rebuildProjects() {
        List<Map<String, Object>> projects = jdbcTemplate.queryForList(
                "SELECT id, user_id, name, description, tech_stack FROM project WHERE deleted = 0");
        int count = 0;
        for (Map<String, Object> row : projects) {
            long id = num(row.get("id"));
            long userId = num(row.get("user_id"));
            String name = str(row.get("name"));
            String description = str(row.get("description"));
            String techStack = str(row.get("tech_stack"));
            StringBuilder text = new StringBuilder(name == null ? "" : name).append(' ');
            if (techStack != null) {
                text.append(techStack).append(' ');
            }
            if (description != null) {
                text.append(truncate(description, 300)).append(' ');
            }
            List<Map<String, Object>> events = jdbcTemplate.queryForList(
                    "SELECT title, content FROM project_event WHERE project_id = ? ORDER BY created_at DESC, id DESC LIMIT 10", id);
            for (Map<String, Object> event : events) {
                String title = str(event.get("title"));
                String content = str(event.get("content"));
                if (title != null) {
                    text.append(title).append(' ');
                }
                if (content != null) {
                    text.append(truncate(content, 200)).append(' ');
                }
            }
            insertItem(userId, 1, id, truncate(name, 200), description == null ? null : truncate(description, 300), techStack, truncate(text.toString().trim(), 4000));
            count++;
        }
        return count;
    }

    private int rebuildKnowledge() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, user_id, title, summary, keywords, content FROM knowledge_item WHERE deleted = 0");
        int count = 0;
        for (Map<String, Object> row : rows) {
            long id = num(row.get("id"));
            long userId = num(row.get("user_id"));
            String title = str(row.get("title"));
            String summary = str(row.get("summary"));
            String keywords = str(row.get("keywords"));
            String content = str(row.get("content"));
            if (summary == null && content != null) {
                summary = truncate(content, 300);
            }
            StringBuilder text = new StringBuilder();
            append(text, title);
            append(text, keywords);
            append(text, summary);
            if (content != null) {
                text.append(truncate(content, 2000));
            }
            insertItem(userId, 2, id, truncate(title, 200), truncate(summary, 300), truncate(keywords, 255), truncate(text.toString().trim(), 8000));
            count++;
        }
        return count;
    }

    private int rebuildSnippets() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, user_id, title, language, description, code FROM code_snippet WHERE deleted = 0");
        int count = 0;
        for (Map<String, Object> row : rows) {
            long id = num(row.get("id"));
            long userId = num(row.get("user_id"));
            String title = str(row.get("title"));
            String language = str(row.get("language"));
            String description = str(row.get("description"));
            String code = str(row.get("code"));
            StringBuilder text = new StringBuilder();
            append(text, title);
            append(text, language);
            append(text, description);
            if (code != null) {
                text.append(truncate(code, 2000));
            }
            insertItem(userId, 3, id, truncate(title, 200), truncate(description, 300), truncate(language, 255), truncate(text.toString().trim(), 6000));
            count++;
        }
        return count;
    }

    private int rebuildBugs() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT b.id, b.user_id, b.title, b.environment, b.error_message, b.reproduce_step, s.cause, s.solution " +
                        "FROM bug_record b LEFT JOIN bug_solution s ON s.bug_id = b.id WHERE b.deleted = 0");
        int count = 0;
        for (Map<String, Object> row : rows) {
            long id = num(row.get("id"));
            long userId = num(row.get("user_id"));
            String title = str(row.get("title"));
            String environment = str(row.get("environment"));
            String errorMessage = str(row.get("error_message"));
            String reproduceStep = str(row.get("reproduce_step"));
            String cause = str(row.get("cause"));
            String solution = str(row.get("solution"));
            String summary = truncate(errorMessage != null ? errorMessage : title, 300);
            StringBuilder text = new StringBuilder();
            append(text, title);
            append(text, environment);
            if (errorMessage != null) {
                text.append(truncate(errorMessage, 1500)).append(' ');
            }
            if (reproduceStep != null) {
                text.append(truncate(reproduceStep, 800)).append(' ');
            }
            if (cause != null) {
                text.append(truncate(cause, 800)).append(' ');
            }
            if (solution != null) {
                text.append(truncate(solution, 800)).append(' ');
            }
            insertItem(userId, 4, id, truncate(title, 200), summary, truncate(environment, 255), truncate(text.toString().trim(), 8000));
            count++;
        }
        return count;
    }

    private int rebuildLearningRecords() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, user_id, content FROM learning_record");
        int count = 0;
        for (Map<String, Object> row : rows) {
            long id = num(row.get("id"));
            long userId = num(row.get("user_id"));
            String content = str(row.get("content"));
            insertItem(userId, 5, id, truncate(content == null ? "学习记录" : content, 60), truncate(content, 300), "学习记录", truncate(content, 3000));
            count++;
        }
        return count;
    }

    private void insertItem(long userId, int objType, long objId, String title, String summary, String keywords, String searchText) {
        jdbcTemplate.update(
                "INSERT INTO memory_item (id, user_id, obj_type, obj_id, title, summary, keywords, search_text) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                IdWorker.getId(), userId, objType, objId, title == null ? "" : title, summary, keywords, searchText);
    }

    private static void append(StringBuilder sb, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(value).append(' ');
        }
    }

    private static long num(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String sanitize(String term) {
        return term.replaceAll("[+\\-><()~*\"@]", "").trim();
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }

    private record QueryParts(String rawQuery, List<String> positiveTerms, List<String> negativeTerms,
                              String booleanExpr, String likePattern) {
    }
}
