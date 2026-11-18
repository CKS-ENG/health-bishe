package etu.gzccc.springboot.health.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户表 user
 */
@Data
@TableName("user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色：普通用户 */
    public static final String ROLE_USER = "USER";
    /** 角色：管理员 */
    public static final String ROLE_ADMIN = "ADMIN";

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户名 */
    @TableField("username")
    private String username;

    /** 密码（BCrypt 加密存储），响应中忽略 */
    @JsonIgnore
    @TableField("password")
    private String password;

    /** 昵称 */
    @TableField("nickname")
    private String nickname;

    /** 性别：男/女 */
    @TableField("gender")
    private String gender;

    /** 出生日期 */
    @TableField("birthday")
    private LocalDate birthday;

    /** 手机号 */
    @TableField("phone")
    private String phone;

    /** 邮箱 */
    @TableField("email")
    private String email;

    /** 头像地址 */
    @TableField("avatar")
    private String avatar;

    /** 角色：USER/ADMIN */
    @TableField("role")
    private String role;

    /** 创建时间（数据库默认填充） */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 更新时间（数据库默认填充） */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}