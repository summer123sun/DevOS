package com.devos.module.ai.controller;

import com.devos.common.PageResult;
import com.devos.common.Result;
import com.devos.module.ai.dto.ConversationRenameRequest;
import com.devos.module.ai.service.AiConversationService;
import com.devos.module.ai.vo.ConversationDetailVO;
import com.devos.module.ai.vo.ConversationVO;
import com.devos.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/conversations")
public class AiConversationController {

    private final AiConversationService conversationService;

    public AiConversationController(AiConversationService conversationService) {
        this.conversationService = conversationService;
    }

    /** API-43 当前用户会话列表（按最近消息时间倒序） */
    @GetMapping
    public Result<PageResult<ConversationVO>> list(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return Result.ok(conversationService.list(UserContext.requireUserId(), page, size));
    }

    /** API-44 会话详情与历史消息 */
    @GetMapping("/{id}")
    public Result<ConversationDetailVO> detail(@PathVariable Long id) {
        return Result.ok(conversationService.detail(UserContext.requireUserId(), id));
    }

    /** API-45 重命名会话 */
    @PatchMapping("/{id}")
    public Result<ConversationVO> rename(@PathVariable Long id, @Valid @RequestBody ConversationRenameRequest request) {
        return Result.ok(conversationService.rename(UserContext.requireUserId(), id, request));
    }

    /** API-46 删除会话（级联删除消息） */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(@PathVariable Long id) {
        return Result.ok(conversationService.delete(UserContext.requireUserId(), id));
    }
}
