package etu.gzccc.springboot.health.service;

import com.baomidou.mybatisplus.spring.service.IService;
import etu.gzccc.springboot.health.entity.SportGoal;

import java.util.List;

/**
 * 运动目标业务接口
 *
 * <p>继承 IService 后自带 save / getById / updateById / removeById / list / page 等基础 CRUD。</p>
 */
public interface SportGoalService extends IService<SportGoal> {

    /** 新建目标（自动计算当前完成值） */
    SportGoal createGoal(Long userId, SportGoal goal);

    /** 查询某用户全部目标（返回前会按最新打卡记录重算，状态与完成度始终最新） */
    List<SportGoal> listGoals(Long userId);

    /** 运动记录发生增删改后，重算该用户全部目标的完成度与状态 */
    void refreshGoalsForUser(Long userId);

    /** 修改目标（校验归属，并重算完成度与状态） */
    SportGoal updateGoal(Long userId, SportGoal goal);

    /** 重新计算目标完成度与状态 */
    SportGoal refreshGoal(Long userId, Long id);

    /** 删除目标（校验归属，防止越权） */
    void deleteGoal(Long userId, Long id);
}