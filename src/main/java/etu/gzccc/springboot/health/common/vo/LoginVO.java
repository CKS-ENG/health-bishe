package etu.gzccc.springboot.health.common.vo;

import lombok.Data;

/**
 * 登录成功响应对象
 */
@Data
public class LoginVO {

    /** JWT Token */
    private String token;

    /** 用户信息 */
    private UserVO user;
}