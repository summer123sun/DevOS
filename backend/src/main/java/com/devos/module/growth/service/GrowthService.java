package com.devos.module.growth.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.module.growth.dto.GoalSaveRequest;
import com.devos.module.growth.dto.LearningRecordCreateRequest;
import com.devos.module.growth.entity.LearningGoal;
import com.devos.module.growth.entity.LearningRecord;
import com.devos.module.growth.mapper.LearningGoalMapper;
import com.devos.module.growth.mapper.LearningRecordMapper;
import com.devos.module.growth.vo.GoalVO;
import com.devos.module.growth.vo.GrowthVO;
import com.devos.module.growth.vo.MonthlyStatVO;
import com.devos.module.growth.vo.RecordVO;
import com.devos.module.memory.service.MemoryIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * M8 个人成长：学习目标（API-37）、学习记录（API-47/48）、成长总览（API-36）。
 * 学习记录写入后同步 memory_item（obj_type=5），并推动目标进度（每条 +10%，单调不减，上限 100）。
 */
@Service
public class GrowthService {

    private static final Logger log = LoggerFactory.getLogger(GrowthService.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final LearningGoalMapper goalMapper;
    private final LearningRecordMapper recordMapper;
    private final MemoryIndexService memoryIndexService;
    private final JdbcTemplate jdbcTemplate;

    public GrowthService(LearningGoalMapper goalMapper, LearningRecordMapper recordMapper,
                         MemoryIndexService memoryIndexService, JdbcTemplate jdbcTemplate) {
        this.goalMapper = goalMapper;
        this.recordMapper = recordMapper;
        this.memoryIndexService = memoryIndexService;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** API-36 查询学习目标与学习记录（含近 6 个月月度投入统计） */
    public GrowthVO overview(Long userId) {
        List<LearningGoal> goalEntities = goalMapper.selectList(Wrappers.<LearningGoal>lambdaQuery()
                .eq(LearningGoal::getUserId, userId)
                .orderByAsc(LearningGoal::getStatus)
                .orderByDesc(LearningGoal::getUpdatedAt));
        Map<Long, Integer> counts = recordCounts(userId);
        Map<Long, String> goalTitles = goalEntities.stream()
                .collect(Collectors.toMap(LearningGoal::getId, LearningGoal::getTitle));
        List<GoalVO> goals = goalEntities.stream()
                .map(g -> GoalVO.from(g, counts.getOrDefault(g.getId(), 0)))
                .toList();

        List<LearningRecord> recordEntities = recordMapper.selectList(Wrappers.<LearningRecord>lambdaQuery()
                .eq(LearningRecord::getUserId, userId)
                .orderByDesc(LearningRecord::getRecordDate)
                .orderByDesc(LearningRecord::getCreatedAt));
        List<RecordVO> records = recordEntities.stream()
                .map(r -> RecordVO.from(r, r.getGoalId() == null ? null : goalTitles.get(r.getGoalId())))
                .toList();

        YearMonth current = YearMonth.now(ZONE);
        LinkedHashMap<YearMonth, int[]> buckets = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            buckets.put(current.minusMonths(i), new int[]{0, 0});
        }
        int totalMinutes = 0;
        for (LearningRecord r : recordEntities) {
            int minutes = r.getDurationMin() == null ? 0 : r.getDurationMin();
            totalMinutes += minutes;
            if (r.getRecordDate() != null) {
                int[] bucket = buckets.get(YearMonth.from(r.getRecordDate()));
                if (bucket != null) {
                    bucket[0] += minutes;
                    bucket[1] += 1;
                }
            }
        }
        List<MonthlyStatVO> monthlyStats = buckets.entrySet().stream().map(e -> {
            MonthlyStatVO vo = new MonthlyStatVO();
            vo.setMonth(e.getKey().toString());
            vo.setTotalMinutes(e.getValue()[0]);
            vo.setRecordCount(e.getValue()[1]);
            return vo;
        }).toList();

        GrowthVO vo = new GrowthVO();
        vo.setGoals(goals);
        vo.setRecords(records);
        vo.setMonthlyStats(monthlyStats);
        vo.setTotalMinutes(totalMinutes);
        return vo;
    }

    /** 工作台用：进行中的学习目标（status=0） */
    public List<GoalVO> listActiveGoals(Long userId) {
        List<LearningGoal> goals = goalMapper.selectList(Wrappers.<LearningGoal>lambdaQuery()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, 0)
                .orderByDesc(LearningGoal::getUpdatedAt));
        Map<Long, Integer> counts = recordCounts(userId);
        return goals.stream()
                .map(g -> GoalVO.from(g, counts.getOrDefault(g.getId(), 0)))
                .toList();
    }

    /** API-37 新增或更新学习目标 */
    @Transactional
    public GoalVO saveGoal(Long userId, GoalSaveRequest request) {
        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        if (title.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "目标名称不能为空");
        }
        if (title.length() > 100) {
            throw new BizException(ErrorCode.BAD_REQUEST, "目标名称不能超过 100 字");
        }
        String description = request.getDescription() == null ? null : request.getDescription().trim();
        if (description != null && description.isEmpty()) {
            description = null;
        }
        if (description != null && description.length() > 500) {
            throw new BizException(ErrorCode.BAD_REQUEST, "目标说明不能超过 500 字");
        }
        int status = request.getStatus() == null ? 0 : request.getStatus();
        if (status < 0 || status > 2) {
            throw new BizException(ErrorCode.BAD_REQUEST, "状态取值范围 0～2");
        }

        if (request.getId() != null) {
            LearningGoal goal = goalMapper.selectOne(Wrappers.<LearningGoal>lambdaQuery()
                    .eq(LearningGoal::getId, request.getId())
                    .eq(LearningGoal::getUserId, userId)
                    .last("LIMIT 1"));
            if (goal == null) {
                throw new BizException(ErrorCode.FORBIDDEN, "学习目标不存在或无权访问");
            }
            int currentProgress = goal.getProgress() == null ? 0 : goal.getProgress();
            int progress;
            if (request.getProgress() != null) {
                progress = request.getProgress();
            } else if (status == 1) {
                progress = 100;
            } else {
                progress = currentProgress;
            }
            if (progress < 0 || progress > 100) {
                throw new BizException(ErrorCode.BAD_REQUEST, "进度取值范围 0～100");
            }
            goalMapper.update(null, Wrappers.<LearningGoal>lambdaUpdate()
                    .eq(LearningGoal::getId, goal.getId())
                    .eq(LearningGoal::getUserId, userId)
                    .set(LearningGoal::getTitle, title)
                    .set(LearningGoal::getDescription, description)
                    .set(LearningGoal::getTargetDate, request.getTargetDate())
                    .set(LearningGoal::getProgress, progress)
                    .set(LearningGoal::getStatus, status)
                    .set(LearningGoal::getUpdatedAt, LocalDateTime.now(ZONE)));
            goal.setTitle(title);
            goal.setDescription(description);
            goal.setTargetDate(request.getTargetDate());
            goal.setProgress(progress);
            goal.setStatus(status);
            return GoalVO.from(goal, recordCounts(userId).getOrDefault(goal.getId(), 0));
        }

        int progress;
        if (request.getProgress() != null) {
            progress = request.getProgress();
        } else {
            progress = status == 1 ? 100 : 0;
        }
        if (progress < 0 || progress > 100) {
            throw new BizException(ErrorCode.BAD_REQUEST, "进度取值范围 0～100");
        }
        LearningGoal goal = new LearningGoal();
        goal.setUserId(userId);
        goal.setTitle(title);
        goal.setDescription(description);
        goal.setTargetDate(request.getTargetDate());
        goal.setProgress(progress);
        goal.setStatus(status);
        LocalDateTime now = LocalDateTime.now(ZONE);
        goal.setCreatedAt(now);
        goal.setUpdatedAt(now);
        goalMapper.insert(goal);
        return GoalVO.from(goal, 0);
    }

    /** API-47 新增学习记录（写入 memory_item，obj_type=5） */
    @Transactional
    public RecordVO addRecord(Long userId, LearningRecordCreateRequest request) {
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "学习内容不能为空");
        }
        if (content.length() > 500) {
            throw new BizException(ErrorCode.BAD_REQUEST, "学习内容不能超过 500 字");
        }
        int duration = request.getDurationMinutes() == null ? 0 : request.getDurationMinutes();
        if (duration < 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "学习时长不能为负数");
        }
        LocalDate studyDate = request.getStudyDate() == null ? LocalDate.now(ZONE) : request.getStudyDate();

        LearningGoal goal = null;
        if (request.getGoalId() != null) {
            goal = goalMapper.selectOne(Wrappers.<LearningGoal>lambdaQuery()
                    .eq(LearningGoal::getId, request.getGoalId())
                    .eq(LearningGoal::getUserId, userId)
                    .last("LIMIT 1"));
            if (goal == null) {
                throw new BizException(ErrorCode.FORBIDDEN, "学习目标不存在或无权访问");
            }
        }

        LearningRecord record = new LearningRecord();
        record.setUserId(userId);
        record.setGoalId(goal == null ? null : goal.getId());
        record.setContent(content);
        record.setDurationMin(duration);
        record.setRecordDate(studyDate);
        LocalDateTime now = LocalDateTime.now(ZONE);
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        recordMapper.insert(record);

        String goalTitle = goal == null ? null : goal.getTitle();
        try {
            String searchText = (goalTitle == null ? "" : goalTitle + " ") + content;
            memoryIndexService.upsert(userId, MemoryIndexService.OBJ_LEARNING_RECORD, record.getId(),
                    truncate(content, 60), truncate(content, 300),
                    goalTitle == null ? null : truncate(goalTitle, 200), truncate(searchText, 4000));
        } catch (Exception e) {
            log.warn("学习记录索引写入失败 id={}", record.getId(), e);
        }

        if (goal != null) {
            Long count = recordMapper.selectCount(Wrappers.<LearningRecord>lambdaQuery()
                    .eq(LearningRecord::getUserId, userId)
                    .eq(LearningRecord::getGoalId, goal.getId()));
            int auto = (int) Math.min(100L, (count == null ? 0L : count) * 10L);
            int current = goal.getProgress() == null ? 0 : goal.getProgress();
            int progress = Math.max(current, auto);
            if (progress != current) {
                goalMapper.update(null, Wrappers.<LearningGoal>lambdaUpdate()
                        .eq(LearningGoal::getId, goal.getId())
                        .eq(LearningGoal::getUserId, userId)
                        .set(LearningGoal::getProgress, progress)
                        .set(LearningGoal::getUpdatedAt, LocalDateTime.now(ZONE)));
            }
        }

        return RecordVO.from(record, goalTitle);
    }

    /** API-48 删除学习记录（仅本人），同步删除索引 */
    @Transactional
    public Map<String, Object> deleteRecord(Long userId, Long id) {
        LearningRecord record = recordMapper.selectOne(Wrappers.<LearningRecord>lambdaQuery()
                .eq(LearningRecord::getId, id)
                .eq(LearningRecord::getUserId, userId)
                .last("LIMIT 1"));
        if (record == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "学习记录不存在或无权访问");
        }
        recordMapper.deleteById(id);
        try {
            memoryIndexService.delete(userId, MemoryIndexService.OBJ_LEARNING_RECORD, id);
        } catch (Exception e) {
            log.warn("学习记录索引删除失败 id={}", id, e);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", String.valueOf(id));
        return data;
    }

    private Map<Long, Integer> recordCounts(Long userId) {
        Map<Long, Integer> map = new HashMap<>();
        RowCallbackHandler handler = rs -> map.put(rs.getLong("goal_id"), rs.getInt("cnt"));
        jdbcTemplate.query("SELECT goal_id, COUNT(*) AS cnt FROM learning_record WHERE user_id = ? AND goal_id IS NOT NULL GROUP BY goal_id",
                handler, userId);
        return map;
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
