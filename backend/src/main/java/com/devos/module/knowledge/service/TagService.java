package com.devos.module.knowledge.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.module.knowledge.dto.TagSaveRequest;
import com.devos.module.knowledge.entity.Tag;
import com.devos.module.knowledge.mapper.TagMapper;
import com.devos.module.knowledge.vo.TagVO;
import com.devos.security.UserContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** M3 标签库：G-08 查询/新建/删除（删除只解除关联，不删正文）。 */
@Service
public class TagService {

    private static final String DEFAULT_COLOR = "#2B5797";

    private final TagMapper tagMapper;
    private final JdbcTemplate jdbcTemplate;

    public TagService(TagMapper tagMapper, JdbcTemplate jdbcTemplate) {
        this.tagMapper = tagMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** G-08 标签列表（仅本人）。 */
    public List<TagVO> list() {
        Long userId = UserContext.requireUserId();
        return tagMapper.selectList(Wrappers.<Tag>lambdaQuery()
                        .eq(Tag::getUserId, userId)
                        .orderByDesc(Tag::getCreatedAt)
                        .orderByAsc(Tag::getId))
                .stream().map(TagVO::from).toList();
    }

    /** G-08 新建标签：同名 40901。 */
    @Transactional
    public TagVO create(TagSaveRequest request) {
        Long userId = UserContext.requireUserId();
        String name = request.getName() == null ? "" : request.getName().trim();
        if (name.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "标签名称不能为空");
        }
        if (name.length() > 30) {
            throw new BizException(ErrorCode.BAD_REQUEST, "标签名称不能超过 30 字");
        }
        if (tagMapper.selectCount(Wrappers.<Tag>lambdaQuery()
                .eq(Tag::getUserId, userId).eq(Tag::getName, name)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "标签名称已存在");
        }
        Tag tag = new Tag();
        tag.setUserId(userId);
        tag.setName(name);
        tag.setColor(request.getColor() == null ? DEFAULT_COLOR : request.getColor());
        tagMapper.insert(tag);
        return TagVO.from(tagMapper.selectById(tag.getId()));
    }

    /** G-08 删除标签：显式解除知识/代码片段标签关联，正文与业务记录保留。 */
    @Transactional
    public Map<String, Object> delete(Long id) {
        Long userId = UserContext.requireUserId();
        Tag tag = tagMapper.selectOne(Wrappers.<Tag>lambdaQuery()
                .eq(Tag::getId, id)
                .eq(Tag::getUserId, userId));
        if (tag == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        jdbcTemplate.update("DELETE FROM knowledge_tag WHERE tag_id = ?", id);
        jdbcTemplate.update("DELETE FROM snippet_tag WHERE tag_id = ?", id);
        jdbcTemplate.update("DELETE FROM tag WHERE id = ? AND user_id = ?", id, userId);
        return Map.of("id", String.valueOf(id));
    }
}
