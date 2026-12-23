package com.devos.module.ai.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.RateLimitService;
import com.devos.module.ai.dto.ChatRequest;
import com.devos.module.ai.dto.SaveKnowledgeRequest;
import com.devos.module.ai.dto.SummaryRequest;
import com.devos.module.ai.entity.AiConversation;
import com.devos.module.ai.entity.AiMessage;
import com.devos.module.ai.mapper.AiConversationMapper;
import com.devos.module.ai.mapper.AiMessageMapper;
import com.devos.module.ai.vo.ReferenceVO;
import com.devos.module.ai.vo.SavedKnowledgeVO;
import com.devos.module.ai.vo.SummaryVO;
import com.devos.module.memory.service.MemoryIndexService;
import com.devos.module.memory.service.MemorySearchService;
import com.devos.module.memory.vo.SearchHitVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * M7 AI 助手：个人资料问答（检索 8 条 → 上下文 → AiService）、资料总结、用户确认后保存为知识草稿。
 * 问答流程不用整体事务包裹：先落会话与用户消息，再调用模型，模型失败时保留用户问题可重试。
 */
@Service
public class AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatService.class);
    private static final int MAX_CONTEXTS = 8;
    private static final String INSUFFICIENT_ANSWER = "现有资料不足以回答这个问题。你可以先补充相关的知识条目、代码片段或 Bug 记录后再提问。";

    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final MemorySearchService memorySearchService;
    private final MemoryIndexService memoryIndexService;
    private final AiService aiService;
    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    public AiChatService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper,
                         MemorySearchService memorySearchService, MemoryIndexService memoryIndexService,
                         AiService aiService, RateLimitService rateLimitService,
                         ObjectMapper objectMapper, JdbcTemplate jdbcTemplate) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.memorySearchService = memorySearchService;
        this.memoryIndexService = memoryIndexService;
        this.aiService = aiService;
        this.rateLimitService = rateLimitService;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    public record ChatOutcome(Long conversationId, Long messageId, List<ReferenceVO> references, List<String> chunks) {
    }

    public ChatOutcome chat(Long userId, ChatRequest request) {
        rateLimitService.check(userId, "ai", 20, 60_000L);
        String question = request.getQuestion() == null ? "" : request.getQuestion().trim();
        if (question.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请输入问题");
        }
        if (question.length() > 1000) {
            throw new BizException(ErrorCode.BAD_REQUEST, "问题长度不能超过 1000 字");
        }

        AiConversation conversation;
        if (request.getConversationId() != null) {
            conversation = conversationMapper.selectOne(Wrappers.<AiConversation>lambdaQuery()
                    .eq(AiConversation::getId, request.getConversationId())
                    .eq(AiConversation::getUserId, userId));
            if (conversation == null) {
                throw new BizException(ErrorCode.FORBIDDEN, "会话不存在或无权访问");
            }
        } else {
            conversation = new AiConversation();
            conversation.setUserId(userId);
            conversation.setTitle(truncate(question.replaceAll("\\s+", " "), 30));
            conversation.setModel(aiService.model());
            conversation.setMessageCount(0);
            conversationMapper.insert(conversation);
        }

        AiMessage userMessage = new AiMessage();
        userMessage.setConversationId(conversation.getId());
        userMessage.setUserId(userId);
        userMessage.setRole(0);
        userMessage.setContent(question);
        messageMapper.insert(userMessage);
        bumpConversation(conversation.getId());

        List<SearchHitVO> hits = memorySearchService.topHits(userId, question, MAX_CONTEXTS);
        List<ReferenceVO> references = hits.stream()
                .map(hit -> new ReferenceVO(hit.getSourceType(), hit.getSourceId(), hit.getTitle(),
                        truncate(hit.getSummary() != null ? hit.getSummary() : hit.getPlainContent(), 120), hit.getRoute()))
                .toList();

        String answer;
        if (hits.isEmpty()) {
            answer = INSUFFICIENT_ANSWER;
        } else {
            List<AiContext> contexts = hits.stream()
                    .map(hit -> new AiContext(hit.getSourceType(), hit.getSourceId(), hit.getTitle(), hit.getPlainContent(), hit.getRoute()))
                    .toList();
            answer = aiService.answer(question, contexts);
        }

        AiMessage assistantMessage = new AiMessage();
        assistantMessage.setConversationId(conversation.getId());
        assistantMessage.setUserId(userId);
        assistantMessage.setRole(1);
        assistantMessage.setContent(answer);
        if (!references.isEmpty()) {
            try {
                assistantMessage.setRefJson(objectMapper.writeValueAsString(references));
            } catch (Exception e) {
                log.warn("引用来源序列化失败", e);
            }
        }
        assistantMessage.setTokenUsed(question.length() + answer.length());
        messageMapper.insert(assistantMessage);
        bumpConversation(conversation.getId());

        return new ChatOutcome(conversation.getId(), assistantMessage.getId(), references, splitChunks(answer, 28));
    }

    private void bumpConversation(Long conversationId) {
        conversationMapper.update(null, Wrappers.<AiConversation>lambdaUpdate()
                .eq(AiConversation::getId, conversationId)
                .setSql("message_count = COALESCE(message_count, 0) + 1")
                .set(AiConversation::getUpdatedAt, LocalDateTime.now()));
    }

    public SummaryVO summary(Long userId, SummaryRequest request) {
        rateLimitService.check(userId, "ai", 20, 60_000L);
        String sourceType = request.getSourceType() == null ? "" : request.getSourceType().trim().toLowerCase(Locale.ROOT);
        if (!Set.of("knowledge", "event", "bug").contains(sourceType)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "sourceType 仅支持 knowledge、event、bug");
        }
        String mode = request.getMode() == null || request.getMode().isBlank() ? "summary" : request.getMode().trim();
        if (!Set.of("summary", "troubleshoot", "organize").contains(mode)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "mode 仅支持 summary、troubleshoot、organize");
        }
        List<Long> ids = request.getSourceIds();
        if (ids == null || ids.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "至少选择一条内容");
        }
        if (ids.size() > 20) {
            throw new BizException(ErrorCode.BAD_REQUEST, "一次最多选择 20 条内容");
        }
        List<AiContext> contexts = new ArrayList<>();
        List<ReferenceVO> references = new ArrayList<>();
        for (Long id : ids) {
            AiContext context = loadContext(userId, sourceType, id);
            if (context == null) {
                throw new BizException(ErrorCode.FORBIDDEN, "所选资料不存在或无权访问");
            }
            contexts.add(context);
            references.add(new ReferenceVO(context.sourceType(), context.sourceId(), context.title(),
                    truncate(context.content(), 120), context.route()));
        }
        String content = aiService.summarize(mode, contexts);
        SummaryVO vo = new SummaryVO();
        vo.setContent(content);
        vo.setModel(aiService.model());
        vo.setSourceCount(contexts.size());
        vo.setReferences(references);
        return vo;
    }

    private AiContext loadContext(Long userId, String sourceType, Long id) {
        List<Map<String, Object>> rows = switch (sourceType) {
            case "knowledge" -> jdbcTemplate.queryForList(
                    "SELECT title, content FROM knowledge_item WHERE id = ? AND user_id = ? AND deleted = 0", id, userId);
            case "bug" -> jdbcTemplate.queryForList(
                    "SELECT b.title, CONCAT_WS(' / ', b.environment, b.error_message, b.reproduce_step, s.cause, s.solution) AS content " +
                            "FROM bug_record b LEFT JOIN bug_solution s ON s.bug_id = b.id WHERE b.id = ? AND b.user_id = ? AND b.deleted = 0", id, userId);
            case "event" -> jdbcTemplate.queryForList(
                    "SELECT e.title, e.content, e.project_id FROM project_event e " +
                            "JOIN project p ON p.id = e.project_id AND p.deleted = 0 WHERE e.id = ? AND e.user_id = ?", id, userId);
            default -> List.of();
        };
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        String title = str(row.get("title"));
        String content = truncate(str(row.get("content")), 800);
        String route = switch (sourceType) {
            case "knowledge" -> "/knowledge/" + id;
            case "bug" -> "/bugs/" + id;
            default -> "/projects/" + row.get("project_id");
        };
        return new AiContext(sourceType, id, title, content, route);
    }

    /** API-34：将 AI 回答或总结保存为知识条目草稿（source_type=2，status=0），仅用户确认后调用 */
    @Transactional
    public SavedKnowledgeVO saveAsKnowledge(Long userId, SaveKnowledgeRequest request) {
        String title = request.getTitle().trim();
        String content = request.getContent();
        if (content == null || content.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请输入正文");
        }
        if (request.getCategoryId() != null) {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM knowledge_category WHERE id = ? AND user_id = ?", Long.class, request.getCategoryId(), userId);
            if (count == null || count == 0) {
                throw new BizException(ErrorCode.FORBIDDEN, "分类不存在或无权访问");
            }
        }
        if (request.getSourceMessageId() != null) {
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ai_message WHERE id = ? AND user_id = ?", Long.class, request.getSourceMessageId(), userId);
            if (count == null || count == 0) {
                throw new BizException(ErrorCode.FORBIDDEN, "来源消息不存在或无权访问");
            }
        }
        long knowledgeId = IdWorker.getId();
        String summary = truncate(content, 300);
        jdbcTemplate.update("INSERT INTO knowledge_item (id, user_id, category_id, project_id, title, content, summary, keywords, status, source_type, source_id, view_count, version, deleted) " +
                        "VALUES (?, ?, ?, NULL, ?, ?, ?, NULL, 0, 2, ?, 0, 0, 0)",
                knowledgeId, userId, request.getCategoryId(), title, content, summary, request.getSourceMessageId());
        try {
            memoryIndexService.upsert(userId, MemoryIndexService.OBJ_KNOWLEDGE, knowledgeId, title, summary, null,
                    truncate(title + " " + content, 4000));
        } catch (Exception e) {
            log.warn("保存 AI 知识索引失败 id={}", knowledgeId, e);
        }
        SavedKnowledgeVO vo = new SavedKnowledgeVO();
        vo.setId(knowledgeId);
        vo.setTitle(title);
        vo.setStatus(0);
        vo.setSourceType(2);
        return vo;
    }

    private static List<String> splitChunks(String text, int size) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return chunks;
        }
        int index = 0;
        while (index < text.length()) {
            int end = Math.min(text.length(), index + size);
            if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) {
                end--;
            }
            chunks.add(text.substring(index, end));
            index = end;
        }
        return chunks;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
