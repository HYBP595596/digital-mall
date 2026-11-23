package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 角色表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("sys_role")
public class SysRole extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 角色名
     */
    @TableField("role_name")
    private String roleName;

    /**
     * 角色编码(ADMIN/MERCHANT/USER)
     */
    @TableField("role_code")
    private String roleCode;
}
