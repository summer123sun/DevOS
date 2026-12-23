package com.devos.module.account.controller;

import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查（设计文档 5.2）：正常返回 code=0。
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", "devos-backend");
        try (Connection connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(2);
            data.put("status", valid ? "UP" : "DOWN");
            data.put("db", valid ? "UP" : "DOWN");
            if (!valid) {
                throw new BizException(ErrorCode.SERVICE_UNAVAILABLE, "数据库连接不可用");
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVICE_UNAVAILABLE, "数据库连接不可用");
        }
        return Result.ok(data);
    }
}
