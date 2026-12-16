package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志表 sys_oper_log。
 * <p>
 * 审计用，时间字段是 {@code oper_time} 而不是 create_time，
 * 且没有 update_time / deleted，因此<b>不继承 BaseEntity</b>。
 */
@Getter
@Setter
@TableName("sys_oper_log")
public class SysOperLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 模块标题 */
    @TableField("title")
    private String title;

    /** 业务类型：0其它 1新增 2修改 3删除 */
    @TableField("business_type")
    private Integer businessType;

    /** 方法名称 */
    @TableField("method")
    private String method;

    /** 请求方式 GET/POST... */
    @TableField("request_method")
    private String requestMethod;

    /** 操作人员 */
    @TableField("oper_name")
    private String operName;

    @TableField("oper_url")
    private String operUrl;

    @TableField("oper_ip")
    private String operIp;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("oper_time")
    private LocalDateTime operTime;
}
