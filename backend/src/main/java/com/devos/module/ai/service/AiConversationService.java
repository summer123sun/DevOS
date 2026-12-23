package com.devos.module.ai.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.PageResult;
import com.devos.module.ai.dto.ConversationRenameRequest;
import com.devos.module.ai.entity.AiConversation;
import com.devos.module.ai.entity.AiMessage;
import com.devos.module.ai.mapper.AiConversationMapper;
import com.devos.module.ai.mapper.AiMessageMapper;
import com.devos.module.ai.vo.ConversationDetailVO;
import com.devos.module.ai.vo.ConversationVO;
import com.devos.module.ai.vo.MessageVO;
import com.devos.module.ai.vo.ReferenceVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * M7 会话管理（API-43～46）：全部按当前用户过滤并校验归属。
 */
@Service
public class AiConversationService {

    private static final Logger log = LoggerFactory.getLogger(AiConversationService.class);

    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final ObjectMapper objectMapper;

    public AiConversationService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper, ObjectMapper objectMapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.objectMapper = objectMapper;
    }

    public PageResult<ConversationVO> list(Long userId, long page, long size) {
        long p = Math.max(1, page);
        long s = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<AiConversation> wrapper = Wrappers.<AiConversation>lambdaQuery()
                .eq(AiConversation::getUserId, userId)
                .orderByDesc(AiConversation::getUpdatedAt)
                .orderByDesc(AiConversation::getId);
        Page<AiConversation> result = conversationMapper.selectPage(new Page<>(p, s), wrapper);
        List<ConversationVO> records = result.getRecords().stream().map(ConversationVO::from).toList();
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    public ConversationDetailVO detail(Long userId, Long id) {
        AiConversation conversation = requireOwned(userId, id);
        List<AiMessage> messages = messageMapper.selectList(Wrappers.<AiMessage>lambdaQuery()
                .eq(AiMessage::getConversationId, id)
                .eq(AiMessage::getUserId, userId)
                .orderByAsc(AiMessage::getCreatedAt)
                .orderByAsc(AiMessage::getId));
        ConversationDetailVO detail = new ConversationDetailVO();
        detail.setId(conversation.getId());
        detail.setTitle(conversation.getTitle());
        detail.setModel(conversation.getModel());
        detail.setCreatedAt(conversation.getCreatedAt());
        detail.setUpdatedAt(conversation.getUpdatedAt());
        detail.setMessages(messages.stream().map(this::toMessageVO).toList());
        return detail;
    }

    @Transactional
    public ConversationVO rename(Long userId, Long id, ConversationRenameRequest request) {
        requireOwned(userId, id);
        conversationMapper.update(null, Wrappers.<AiConversation>lambdaUpdate()
                .eq(AiConversation::getId, id)
                .eq(AiConversation::getUserId, userId)
                .set(AiConversation::getTitle, request.getTitle().trim())
                .set(AiConversation::getUpdatedAt, LocalDateTime.now()));
        return ConversationVO.from(conversationMapper.selectById(id));
    }

    @Transactional
    public Map<String, Object> delete(Long userId, Long id) {
        requireOwned(userId, id);
        // ai_message.conversation_id 外键 ON DELETE CASCADE，删除会话即级联清理消息
        conversationMapper.deleteById(id);
        return Map.of("id", String.valueOf(id));
    }

    private AiConversation requireOwned(Long userId, Long id) {
        AiConversation conversation = conversationMapper.selectOne(Wrappers.<AiConversation>lambdaQuery()
                .eq(AiConversation::getId, id)
                .eq(AiConversation::getUserId, userId));
        if (conversation == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "会话不存在或无权访问");
        }
        return conversation;
    }

    private MessageVO toMessageVO(AiMessage message) {
        MessageVO vo = new MessageVO();
        vo.setId(message.getId());
        vo.setRole(message.getRole());
        vo.setContent(message.getContent());
        vo.setRefs(parseRefs(message.getRefJson()));
        vo.setCreatedAt(message.getCreatedAt());
        return vo;
    }

    private List<ReferenceVO> parseRefs(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<ReferenceVO>>() {
            });
        } catch (Exception e) {
            log.warn("解析引用来源失败", e);
            return List.of();
        }
    }
}
