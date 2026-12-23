package com.devos.module.ai.controller;

import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.Result;
import com.devos.module.ai.dto.ChatRequest;
import com.devos.module.ai.dto.SaveKnowledgeRequest;
import com.devos.module.ai.dto.SummaryRequest;
import com.devos.module.ai.service.AiChatService;
import com.devos.module.ai.vo.SavedKnowledgeVO;
import com.devos.module.ai.vo.SummaryVO;
import com.devos.security.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    private final AiChatService aiChatService;
    private final ObjectMapper objectMapper;

    public AiController(AiChatService aiChatService, ObjectMapper objectMapper) {
        this.aiChatService = aiChatService;
        this.objectMapper = objectMapper;
    }

    /**
     * API-32 AI 问答（SSE 流式）。
     * 每个 data 行是一个 JSON 事件：{type: meta|delta|done|error, ...}；
     * 首次提问不传 conversationId，由服务端创建会话并在 meta/done 中返回。
     */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void chat(@RequestBody(required = false) ChatRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        PrintWriter writer = response.getWriter();
        Long userId = UserContext.requireUserId();
        try {
            AiChatService.ChatOutcome outcome = aiChatService.chat(userId, request == null ? new ChatRequest() : request);
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("type", "meta");
            meta.put("conversationId", String.valueOf(outcome.conversationId()));
            meta.put("messageId", String.valueOf(outcome.messageId()));
            meta.put("references", outcome.references());
            send(writer, meta);
            for (String chunk : outcome.chunks()) {
                Map<String, Object> delta = new LinkedHashMap<>();
                delta.put("type", "delta");
                delta.put("content", chunk);
                send(writer, delta);
            }
            Map<String, Object> done = new LinkedHashMap<>(meta);
            done.put("type", "done");
            send(writer, done);
        } catch (BizException e) {
            sendError(writer, e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("AI 问答异常", e);
            sendError(writer, ErrorCode.INTERNAL_ERROR.getCode(), "服务内部错误，请稍后重试");
        }
    }

    private void send(PrintWriter writer, Map<String, Object> payload) throws IOException {
        writer.write("data: " + objectMapper.writeValueAsString(payload) + "\n\n");
        writer.flush();
    }

    private void sendError(PrintWriter writer, int code, String message) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("type", "error");
            payload.put("code", code);
            payload.put("message", message);
            send(writer, payload);
        } catch (Exception ignored) {
            // 连接已断开时忽略
        }
    }

    /** API-33 资料总结（仅使用所选资料） */
    @PostMapping("/summary")
    public Result<SummaryVO> summary(@Valid @RequestBody SummaryRequest request) {
        return Result.ok(aiChatService.summary(UserContext.requireUserId(), request));
    }

    /** API-34 用户确认后保存为知识草稿（source_type=2） */
    @PostMapping("/save")
    public Result<SavedKnowledgeVO> save(@Valid @RequestBody SaveKnowledgeRequest request) {
        return Result.ok(aiChatService.saveAsKnowledge(UserContext.requireUserId(), request));
    }
}
