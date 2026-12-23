package com.devos.module.ai.service;

import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Mock 开发模式：不依赖外部模型，基于检索到的资料拼装可解释的回答；
 * 问题含 #mock-timeout 时模拟 AI 服务不可用（用于验收降级场景）。
 */
@Service
@ConditionalOnProperty(name = "devos.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockAiService implements AiService {

    private static final Map<String, String> TYPE_NAMES = Map.of(
            "project", "项目", "knowledge", "知识", "snippet", "代码", "bug", "Bug", "event", "项目日志");
    private static final Map<String, String> MODE_NAMES = Map.of(
            "summary", "内容摘要", "troubleshoot", "排查总结", "organize", "知识整理建议");

    @Override
    public String provider() {
        return "mock";
    }

    @Override
    public String model() {
        return "devos-mock";
    }

    @Override
    public String answer(String question, List<AiContext> contexts) {
        if (question != null && question.contains("#mock-timeout")) {
            throw new BizException(ErrorCode.SERVICE_UNAVAILABLE, "AI 服务暂时不可用，请稍后重试");
        }
        StringBuilder sb = new StringBuilder("根据你保存的资料，整理如下：\n\n");
        int cite = 0;
        for (AiContext ctx : contexts.stream().limit(3).toList()) {
            cite++;
            sb.append('[').append(cite).append("] 《").append(ctx.title()).append("》（")
                    .append(typeName(ctx.sourceType())).append("）\n")
                    .append(excerpt(ctx.content(), 80)).append("\n\n");
        }
        sb.append("以上内容仅依据当前账号保存的 ").append(contexts.size())
                .append(" 条资料整理，未使用外部资料，具体请以原文为准。");
        return sb.toString();
    }

    @Override
    public String summarize(String mode, List<AiContext> contexts) {
        if (mode != null && mode.contains("#mock-timeout")) {
            throw new BizException(ErrorCode.SERVICE_UNAVAILABLE, "AI 服务暂时不可用，请稍后重试");
        }
        String modeName = MODE_NAMES.getOrDefault(mode == null ? "summary" : mode, MODE_NAMES.get("summary"));
        StringBuilder sb = new StringBuilder("【").append(modeName).append("】共选择 ")
                .append(contexts.size()).append(" 条资料：\n\n");
        int index = 0;
        for (AiContext ctx : contexts) {
            index++;
            sb.append('[').append(index).append("] 《").append(ctx.title()).append("》（")
                    .append(typeName(ctx.sourceType())).append("）：")
                    .append(excerpt(ctx.content(), 100)).append("\n");
        }
        sb.append("\n");
        if ("troubleshoot".equals(mode)) {
            sb.append("排查建议：先按顺序核对上述资料中的现象、环境与解决方案，优先复用已验证的解决步骤。");
        } else if ("organize".equals(mode)) {
            sb.append("整理建议：可按“现象—原因—解决方案—验证方式”的结构，将以上资料合并为一条知识条目。");
        } else {
            sb.append("以上为所选资料的内容摘要，仅基于所选内容生成，未引用未选资料。");
        }
        return sb.toString();
    }

    private static String typeName(String sourceType) {
        return TYPE_NAMES.getOrDefault(sourceType, "资料");
    }

    private static String excerpt(String content, int max) {
        if (content == null) {
            return "";
        }
        String flat = content.replaceAll("\\s+", " ").trim();
        if (flat.length() <= max) {
            return flat;
        }
        return flat.substring(0, max) + "…";
    }
}
