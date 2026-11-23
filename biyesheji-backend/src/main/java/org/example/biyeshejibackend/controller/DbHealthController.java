package org.example.biyeshejibackend.controller;

import lombok.extern.slf4j.Slf4j;
import org.example.biyeshejibackend.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 数据库连通性自检接口。
 * <p>
 * 启动后访问 <a href="http://localhost:8081/db/health">/db/health</a>，
 * 返回当前连接的库名、MySQL 版本、表数量等信息，用于确认 Spring Boot 已成功接入 digital_mall。
 * <p>
 * 该路径已在 WebMvcConfig 中排除登录拦截，方便排查问题。
 */
@Slf4j
@RestController
@RequestMapping("/db")
public class DbHealthController {

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public DbHealthController(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> info = new LinkedHashMap<>();
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            info.put("connected", true);
            info.put("url", metaData.getURL());
            info.put("user", metaData.getUserName());
            info.put("driver", metaData.getDriverName() + " " + metaData.getDriverVersion());
            info.put("database", jdbcTemplate.queryForObject("SELECT DATABASE()", String.class));
            info.put("mysqlVersion", jdbcTemplate.queryForObject("SELECT VERSION()", String.class));
            info.put("tableCount", jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()",
                    Integer.class));
            info.put("userCount", jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE deleted = 0", Integer.class));
            info.put("categoryCount", jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM pms_category WHERE deleted = 0", Integer.class));
            return Result.success(info);
        } catch (Exception e) {
            log.error("数据库连通性检查失败", e);
            info.put("connected", false);
            info.put("error", e.getMessage());
            return Result.error(500, "数据库连接失败：" + e.getMessage());
        }
    }
}
