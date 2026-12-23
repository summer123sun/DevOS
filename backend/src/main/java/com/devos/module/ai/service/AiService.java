package com.devos.module.ai.service;

import java.util.List;

/**
 * 统一 AI 服务接口：模型供应商可替换（当前为 Mock 开发模式）。
 */
public interface AiService {

    String provider();

    String model();

    /** 基于给定资料片段回答问题（资料不足时由调用方处理，不调用本方法） */
    String answer(String question, List<AiContext> contexts);

    /** 对所选资料生成摘要 / 排查总结 / 整理建议；mode: summary / troubleshoot / organize */
    String summarize(String mode, List<AiContext> contexts);
}
