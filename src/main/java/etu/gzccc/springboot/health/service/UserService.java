package etu.gzccc.springboot.health.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import etu.gzccc.springboot.health.common.dto.LoginDTO;
import etu.gzccc.springboot.health.common.dto.PasswordDTO;
import etu.gzccc.springboot.health.common.dto.RegisterDTO;
import etu.gzccc.springboot.health.common.dto.UserUpdateDTO;
import etu.gzccc.springboot.health.common.vo.LoginVO;
import etu.gzccc.springboot.health.common.vo.UserVO;
import etu.gzccc.springboot.health.entity.User;

/**
 * 用户业务接口
 *
 * <p>继承 IService 后自带 save / getById / updateById / removeById / list / page 等基础 CRUD。</p>
 */
public interface UserService extends IService<User> {

    /** 注册 */
    UserVO register(RegisterDTO dto);

    /** 登录，返回 Token + 用户信息 */
    LoginVO login(LoginDTO dto);

    /** 查询个人资料 */
    UserVO getProfile(Long userId);

    /** 修改个人资料 */
    UserVO updateProfile(Long userId, UserUpdateDTO dto);

    /** 修改密码 */
    void changePassword(Long userId, PasswordDTO dto);

    // ==================== 管理员功能 ====================

    /** 用户分页列表（keyword 可选，模糊匹配用户名 / 昵称） */
    IPage<UserVO> pageUsers(long page, long size, String keyword);

    /** 查询指定用户详情 */
    UserVO getUserDetail(Long userId);

    /** 删除用户（级联删除其身体信息 / 目标 / 记录 / AI 分析；不允许删除自己或最后一个管理员） */
    void deleteUser(Long adminId, Long userId);

    /** 修改用户角色（不允许撤销最后一个管理员） */
    UserVO updateRole(Long userId, String role);

    /** 重置用户密码 */
    void resetPassword(Long userId, String newPassword);
}