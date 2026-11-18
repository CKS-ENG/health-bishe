package etu.gzccc.springboot.health.common.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 修改个人资料请求参数
 */
@Data
public class UserUpdateDTO {

    private String nickname;

    private String gender;

    private LocalDate birthday;

    private String phone;

    private String email;

    private String avatar;
}