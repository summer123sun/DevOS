package com.devos.module.ai.service;

/**
 * 组装给 AI 的上下文片段（仅来自当前用户可检索的资料）。
 */
public record AiContext(String sourceType, Long sourceId, String title, String content, String route) {
}
