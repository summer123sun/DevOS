package com.devos.module.memory.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.module.memory.entity.MemoryItem;
import com.devos.module.memory.mapper.MemoryItemMapper;
import org.springframework.stereotype.Service;

/**
 * M6 统一索引写入服务：供 M2/M3/M4/M5/M8 在业务保存/删除后调用。
 * 索引失败不应阻塞主流程，调用方需自行 try-catch 记录日志（见设计文档 2.3.1）。
 */
@Service
public class MemoryIndexService {

    public static final int OBJ_PROJECT = 1;
    public static final int OBJ_KNOWLEDGE = 2;
    public static final int OBJ_SNIPPET = 3;
    public static final int OBJ_BUG = 4;
    public static final int OBJ_LEARNING_RECORD = 5;

    private final MemoryItemMapper memoryItemMapper;

    public MemoryIndexService(MemoryItemMapper memoryItemMapper) {
        this.memoryItemMapper = memoryItemMapper;
    }

    /**
     * 新增或更新一条索引记录（同一 user_id + obj_type + obj_id 唯一）。
     */
    public void upsert(Long userId, int objType, Long objId, String title, String summary, String keywords, String searchText) {
        MemoryItem existing = memoryItemMapper.selectOne(Wrappers.<MemoryItem>lambdaQuery()
                .eq(MemoryItem::getUserId, userId)
                .eq(MemoryItem::getObjType, objType)
                .eq(MemoryItem::getObjId, objId)
                .last("LIMIT 1"));
        if (existing == null) {
            MemoryItem item = new MemoryItem();
            item.setUserId(userId);
            item.setObjType(objType);
            item.setObjId(objId);
            item.setTitle(title);
            item.setSummary(summary);
            item.setKeywords(keywords);
            item.setSearchText(searchText);
            memoryItemMapper.insert(item);
        } else {
            memoryItemMapper.update(null, Wrappers.<MemoryItem>lambdaUpdate()
                    .eq(MemoryItem::getId, existing.getId())
                    .set(MemoryItem::getTitle, title)
                    .set(MemoryItem::getSummary, summary)
                    .set(MemoryItem::getKeywords, keywords)
                    .set(MemoryItem::getSearchText, searchText));
        }
    }

    /**
     * 删除一条索引记录（业务数据删除/软删后调用）。
     */
    public void delete(Long userId, int objType, Long objId) {
        memoryItemMapper.delete(Wrappers.<MemoryItem>lambdaQuery()
                .eq(MemoryItem::getUserId, userId)
                .eq(MemoryItem::getObjType, objType)
                .eq(MemoryItem::getObjId, objId));
    }
}
