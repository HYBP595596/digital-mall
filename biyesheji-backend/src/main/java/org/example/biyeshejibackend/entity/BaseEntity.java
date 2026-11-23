package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 公共字段基类。
 * <p>
 * digital_mall 库中所有业务表都包含 id / create_time / update_time / deleted 四列，
 * 因此统一抽取到基类，子类只需声明自己的业务字段。
 * <p>
 * 说明：
 * <ul>
 *   <li>id 使用数据库自增（建表语句为 AUTO_INCREMENT）。</li>
 *   <li>create_time / update_time 由数据库默认值维护，插入时字段为 null 会被 MyBatis-Plus
 *       的 not_null 策略忽略，从而走数据库的 CURRENT_TIMESTAMP。</li>
 *   <li>deleted 为逻辑删除标记，配合 application.properties 中的 logic-delete 配置生效。</li>
 * </ul>
 */
@Data
public abstract class BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
