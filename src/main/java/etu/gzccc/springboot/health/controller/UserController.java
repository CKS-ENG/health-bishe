package etu.gzccc.springboot.health.controller;

import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.common.dto.LoginDTO;
import etu.gzccc.springboot.health.common.dto.PasswordDTO;
import etu.gzccc.springboot.health.common.dto.RegisterDTO;
import etu.gzccc.springboot.health.common.dto.UserUpdateDTO;
import etu.gzccc.springboot.health.common.vo.LoginVO;
import etu.gzccc.springboot.health.common.vo.UserVO;
import etu.gzccc.springboot.health.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户模块接口
 *
 * <p>register / login 为公开接口，其余需要携带 JWT Token。</p>
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 注册 */
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.success("注册成功", userService.register(dto));
    }

    /** 登录，成功返回 JWT Token */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success("登录成功", userService.login(dto));
    }

    /** 查询当前登录用户资料 */
    @GetMapping("/profile")
    public Result<UserVO> profile() {
        return Result.success(userService.getProfile(BaseContext.getUserId()));
    }

    /** 修改当前登录用户资料 */
    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@RequestBody UserUpdateDTO dto) {
        return Result.success("修改成功", userService.updateProfile(BaseContext.getUserId(), dto));
    }

    /** 修改密码 */
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordDTO dto) {
        userService.changePassword(BaseContext.getUserId(), dto);
        return Result.success("密码修改成功", null);
    }
}