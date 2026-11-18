package etu.gzccc.springboot.health.common.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户信息响应对象（不含密码）
 */
@Data
public class UserVO {

    private Long id;

    private String username;

    private String nickname;

    private String gender;

    private LocalDate birthday;

    private String phone;

    private String email;

    private String avatar;

    /** 角色：USER/ADMIN */
    private String role;

    /** 注册时间 */
    private LocalDateTime createdAt;
}