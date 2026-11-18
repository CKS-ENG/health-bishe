package etu.gzccc.springboot.health.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.common.dto.LoginDTO;
import etu.gzccc.springboot.health.common.dto.PasswordDTO;
import etu.gzccc.springboot.health.common.dto.RegisterDTO;
import etu.gzccc.springboot.health.common.dto.UserUpdateDTO;
import etu.gzccc.springboot.health.common.vo.LoginVO;
import etu.gzccc.springboot.health.common.vo.UserVO;
import etu.gzccc.springboot.health.entity.AiAnalysis;
import etu.gzccc.springboot.health.entity.BodyInfo;
import etu.gzccc.springboot.health.entity.SportGoal;
import etu.gzccc.springboot.health.entity.SportRecord;
import etu.gzccc.springboot.health.entity.User;
import etu.gzccc.springboot.health.mapper.AiAnalysisMapper;
import etu.gzccc.springboot.health.mapper.BodyInfoMapper;
import etu.gzccc.springboot.health.mapper.SportGoalMapper;
import etu.gzccc.springboot.health.mapper.SportRecordMapper;
import etu.gzccc.springboot.health.mapper.UserMapper;
import etu.gzccc.springboot.health.service.UserService;
import etu.gzccc.springboot.health.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 用户业务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final JwtUtil jwtUtil;
    /** 删除用户时级联清理其业务数据 */
    private final BodyInfoMapper bodyInfoMapper;
    private final SportGoalMapper sportGoalMapper;
    private final SportRecordMapper sportRecordMapper;
    private final AiAnalysisMapper aiAnalysisMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterDTO dto) {
        if (count(Wrappers.<User>lambdaQuery().eq(User::getUsername, dto.getUsername())) > 0) {
            throw new BusinessException(400, "用户名已存在");
        }
        User user = new User();
        // 密码单独加密，不从 DTO 直接拷贝
        BeanUtil.copyProperties(dto, user, "password");
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        if (!StringUtils.hasText(user.getNickname())) {
            user.setNickname(dto.getUsername());
        }
        // 注册用户默认普通角色
        user.setRole(User.ROLE_USER);
        save(user);
        log.info("用户注册成功: {}", user.getUsername());
        return toVO(user);
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        User user = getOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, dto.getUsername()));
        if (user == null || !matchPassword(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(400, "用户名或密码错误");
        }
        LoginVO vo = new LoginVO();
        String role = StringUtils.hasText(user.getRole()) ? user.getRole() : User.ROLE_USER;
        vo.setToken(jwtUtil.createToken(user.getId(), user.getUsername(), role));
        vo.setUser(toVO(user));
        return vo;
    }

    @Override
    public UserVO getProfile(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    public UserVO updateProfile(Long userId, UserUpdateDTO dto) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        BeanUtil.copyProperties(dto, user, "id", "username", "password");
        updateById(user);
        return toVO(user);
    }

    @Override
    public void changePassword(Long userId, PasswordDTO dto) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!matchPassword(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "原密码错误");
        }
        User update = new User();
        update.setId(userId);
        update.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        updateById(update);
    }

    // ==================== 管理员功能 ====================

    @Override
    public IPage<UserVO> pageUsers(long page, long size, String keyword) {
        LambdaQueryWrapper<User> wrapper = Wrappers.<User>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword).or().like(User::getNickname, keyword));
        }
        wrapper.orderByDesc(User::getId);
        return page(new Page<>(page, size), wrapper).convert(this::toVO);
    }

    @Override
    public UserVO getUserDetail(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long adminId, Long userId) {
        if (userId == null) {
            throw new BusinessException(400, "用户id不能为空");
        }
        if (userId.equals(adminId)) {
            throw new BusinessException(400, "不能删除当前登录的管理员自己");
        }
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        // 级联清理该用户的业务数据，避免留下脏数据
        bodyInfoMapper.delete(Wrappers.<BodyInfo>lambdaQuery().eq(BodyInfo::getUserId, userId));
        sportGoalMapper.delete(Wrappers.<SportGoal>lambdaQuery().eq(SportGoal::getUserId, userId));
        sportRecordMapper.delete(Wrappers.<SportRecord>lambdaQuery().eq(SportRecord::getUserId, userId));
        aiAnalysisMapper.delete(Wrappers.<AiAnalysis>lambdaQuery().eq(AiAnalysis::getUserId, userId));
        removeById(userId);
        log.info("管理员 {} 删除了用户 {}（{}）", adminId, userId, user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateRole(Long userId, String role) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!User.ROLE_USER.equals(role) && !User.ROLE_ADMIN.equals(role)) {
            throw new BusinessException(400, "角色只能是 USER 或 ADMIN");
        }
        // 不允许把最后一个管理员降级，否则系统将无人可管理
        if (User.ROLE_ADMIN.equals(user.getRole()) && User.ROLE_USER.equals(role) && countAdmins() <= 1) {
            throw new BusinessException(400, "系统至少保留一个管理员，无法撤销最后一个管理员");
        }
        User update = new User();
        update.setId(userId);
        update.setRole(role);
        updateById(update);
        user.setRole(role);
        log.info("用户 {} 角色变更为 {}", userId, role);
        return toVO(user);
    }

    @Override
    public void resetPassword(Long userId, String newPassword) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        User update = new User();
        update.setId(userId);
        update.setPassword(BCrypt.hashpw(newPassword));
        updateById(update);
        log.info("用户 {} 密码已被管理员重置", userId);
    }

    /** 统计当前管理员数量 */
    private long countAdmins() {
        return count(Wrappers.<User>lambdaQuery().eq(User::getRole, User.ROLE_ADMIN));
    }

    /** 密码比对，兼容历史脏数据不抛 500 */
    private boolean matchPassword(String rawPassword, String encodedPassword) {
        if (!StringUtils.hasText(encodedPassword)) {
            return false;
        }
        try {
            return BCrypt.checkpw(rawPassword, encodedPassword);
        } catch (IllegalArgumentException e) {
            log.warn("密码格式非法，无法比对（历史数据？）");
            return false;
        }
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        BeanUtil.copyProperties(user, vo);
        return vo;
    }
}