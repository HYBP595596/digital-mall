package org.example.biyeshejibackend.generator;

import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.OutputFile;
import com.baomidou.mybatisplus.generator.engine.FreemarkerTemplateEngine;

import java.util.Collections;

/**
 * MyBatis-Plus 代码生成器（一次性工具，不参与应用运行）。
 * <p>
 * 用法：在 IDE 里右键运行 {@link #main(String[])}，即可把 digital_mall 中的表
 * 批量生成 Entity / Mapper / Mapper.xml / Service / ServiceImpl / Controller。
 * <p>
 * 生成规则（与项目现有规范保持一致）：
 * <ul>
 *   <li>包名 {@code org.example.biyeshejibackend}，与启动类上的
 *       {@code @MapperScan}、配置里的 {@code type-aliases-package} 对齐；</li>
 *   <li>保留表前缀，{@code sys_user} -> {@code SysUser}，{@code pms_category} -> {@code PmsCategory}；</li>
 *   <li><b>实体不继承任何父类</b>：各表字段差异较大（部分表没有 create_time / update_time / deleted），
 *       统一继承 BaseEntity 会让 SQL 带上不存在的列，因此每个实体自包含全部字段；</li>
 *   <li><b>不覆盖已存在文件</b>：已手写好的 SysUser、PmsCategory 等不会被冲掉。</li>
 * </ul>
 */
public class CodeGenerator {

    /** 数据库连接（本地开发用；密码支持环境变量 DB_PASSWORD 覆盖） */
    private static final String URL = "jdbc:mysql://localhost:3306/digital_mall"
            + "?serverTimezone=Asia/Shanghai&useUnicode=true&characterEncoding=UTF-8"
            + "&useSSL=false&allowPublicKeyRetrieval=true";
    private static final String USERNAME = "root";
    private static final String PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "ICEY595596");

    /** 项目根目录（IDE 中运行时 user.dir 就是模块目录 biyesheji-backend） */
    private static final String PROJECT_DIR = System.getProperty("user.dir");

    /** 生成后 XML 的输出位置，对应 application.properties 的 mapper-locations */
    private static final String MAPPER_XML_DIR = PROJECT_DIR + "/src/main/resources/mapper";

    /**
     * 生成代码的输出目录。
     * 默认写入本模块的 src/main/java；可用 {@code -Dgen.outputDir=...} 覆盖，
     * 方便先输出到临时目录预览，确认无误再正式生成。
     */
    private static final String OUTPUT_DIR = System.getProperty(
            "gen.outputDir", PROJECT_DIR + "/src/main/java");

    public static void main(String[] args) {
        FastAutoGenerator.create(URL, USERNAME, PASSWORD)
                // 全局配置
                .globalConfig(builder -> builder
                        .author("digital-mall")
                        .outputDir(OUTPUT_DIR)
                        // 生成完不自动弹出文件夹
                        .disableOpenDir())
                // 包配置
                .packageConfig(builder -> builder
                        .parent("org.example.biyeshejibackend")
                        // XML 输出到独立目录（绝对路径必须用 pathInfo 传，不能用 xml()）
                        .pathInfo(Collections.singletonMap(OutputFile.xml, MAPPER_XML_DIR)))
                // 策略配置
                .strategyConfig(builder -> builder
                        .addInclude(
                                "sys_user", "sys_role", "sys_user_role", "sys_menu", "sys_oper_log",
                                "sys_banner", "sys_notice",
                                "ums_shop", "ums_shop_apply", "ums_address",
                                "pms_category", "pms_brand", "pms_param_template", "pms_param_item",
                                "pms_spu", "pms_spu_detail", "pms_sku", "pms_spu_param_value",
                                "oms_cart", "oms_order_main", "oms_order_sub", "oms_order_item",
                                "oms_payment_transaction", "oms_refund_record",
                                "sms_favorite", "sms_comment")

                        // Entity 策略
                        .entityBuilder()
                        // 不继承父类：各表字段结构不同，父类会引入表中不存在的列
                        .enableLombok()
                        .enableTableFieldAnnotation()

                        // Controller 策略
                        .controllerBuilder()
                        .enableRestStyle()

                        // Service 策略
                        .serviceBuilder()
                        .formatServiceFileName("%sService")

                        // Mapper 策略
                        .mapperBuilder()
                        .enableMapperAnnotation())
                // 使用 Freemarker 引擎（默认是 Velocity）
                .templateEngine(new FreemarkerTemplateEngine())
                .execute();

        System.out.println("========= 代码生成完毕 -> " + OUTPUT_DIR + " =========");
    }
}
