package com.devos.module.growth.controller;

import com.devos.module.growth.service.ExportService;
import com.devos.security.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * API-38 导出个人资料包。
 * 响应为附件下载的原始 JSON（不包 Result），文件名 devos-{username}-{yyyyMMdd-HHmmss}.json。
 */
@RestController
@RequestMapping("/api/export")
public class ExportController {

    private final ExportService exportService;
    private final ObjectMapper objectMapper;

    public ExportController(ExportService exportService, ObjectMapper objectMapper) {
        this.exportService = exportService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public void export(HttpServletResponse response) throws IOException {
        Long userId = UserContext.requireUserId();
        ExportService.ExportFile file = exportService.build(userId);
        byte[] body = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(file.payload());
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + file.filename() + "\"");
        response.setHeader("Cache-Control", "no-store");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.flushBuffer();
    }
}
