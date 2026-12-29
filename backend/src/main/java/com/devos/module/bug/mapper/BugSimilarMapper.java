package com.devos.module.bug.mapper;

import com.devos.module.bug.vo.SimilarBugVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** API-28 相似问题全文检索（SQL 见 resources/mapper/BugSimilarMapper.xml）。 */
public interface BugSimilarMapper {

    List<SimilarBugVO> findSimilar(@Param("userId") Long userId,
                                   @Param("excludeId") Long excludeId,
                                   @Param("booleanExpr") String booleanExpr,
                                   @Param("likePattern") String likePattern,
                                   @Param("limit") int limit);
}
