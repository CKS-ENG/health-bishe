package etu.gzccc.springboot.health.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.common.dto.AdminResetPasswordDTO;
import etu.gzccc.springboot.health.common.dto.RoleUpdateDTO;
import etu.gzccc.springboot.health.common.vo.UserVO;
import etu.gzccc.springboot.health.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员模块接口
 *
 * <p>整个 /api/admin/** 由 AdminInterceptor 校验 ADMIN 角色。</p>
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    /** 用户分页列表（keyword 可选，模糊匹配用户名 / 昵称） */
    @GetMapping
    public Result<IPage<UserVO>> page(@RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "10") long size,
                                      @RequestParam(required = false) String keyword) {
        return Result.success(userService.pageUsers(page, size, keyword));
    }

    /** 用户详情 */
    @GetMapping("/{id}")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.success(userService.getUserDetail(id));
    }

    /** 删除用户（级联删除其业务数据） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.deleteUser(BaseContext.getUserId(), id);
        return Result.success("删除成功", null);
    }

    /** 修改用户角色 */
    @PutMapping("/{id}/role")
    public Result<UserVO> updateRole(@PathVariable Long id, @Valid @RequestBody RoleUpdateDTO dto) {
        return Result.success("角色修改成功", userService.updateRole(id, dto.getRole()));
    }

    /** 重置用户密码 */
    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody AdminResetPasswordDTO dto) {
        userService.resetPassword(id, dto.getNewPassword());
        return Result.success("密码重置成功", null);
    }
}