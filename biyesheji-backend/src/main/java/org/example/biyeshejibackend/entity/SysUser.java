package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统用户表 sys_user。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /** 账号 */
    private String username;

    /** 密码（明文/MD5 视业务而定，实体对外返回时建议置空） */
    private String password;

    /** 手机号 */
    private String phone;

    /** 昵称 */
    private String nickname;

    /** 头像地址 */
    private String avatar;

    /** 0 禁用，1 正常 */
    private Integer status;
}
