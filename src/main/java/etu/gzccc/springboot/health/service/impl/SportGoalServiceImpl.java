package etu.gzccc.springboot.health.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.entity.SportGoal;
import etu.gzccc.springboot.health.entity.SportRecord;
import etu.gzccc.springboot.health.mapper.SportGoalMapper;
import etu.gzccc.springboot.health.mapper.SportRecordMapper;
import etu.gzccc.springboot.health.service.SportGoalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 运动目标业务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SportGoalServiceImpl extends ServiceImpl<SportGoalMapper, SportGoal> implements SportGoalService {

    /** 目标类型常量，与 sport_goal.goal_type 注释保持一致 */
    public static final String TYPE_TIMES = "次数";
    public static final String TYPE_DURATION = "时长MIN";
    public static final String TYPE_CALORIE = "热量KCAL";

    private static final String STATUS_ONGOING = "进行中";
    private static final String STATUS_DONE = "已完成";
    private static final String STATUS_EXPIRED = "已过期";

    private final SportRecordMapper sportRecordMapper;

    @Override
    public SportGoal createGoal(Long userId, SportGoal goal) {
        goal.setId(null);
        goal.setUserId(userId);
        if (!StringUtils.hasText(goal.getGoalType())) {
            goal.setGoalType(TYPE_TIMES);
        }
        if (goal.getTargetValue() == null || goal.getTargetValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(400, "目标值必须大于 0");
        }
        if (goal.getPeriodStart() == null) {
            goal.setPeriodStart(LocalDate.now());
        }
        if (goal.getPeriodEnd() == null) {
            goal.setPeriodEnd(goal.getPeriodStart().plusDays(6));
        }
        if (goal.getPeriodEnd().isBefore(goal.getPeriodStart())) {
            throw new BusinessException(400, "结束日期不能早于开始日期");
        }
        BigDecimal achieved = calcAchieved(userId, goal);
        goal.setAchievedValue(achieved);
        goal.setStatus(resolveStatus(goal, achieved));
        save(goal);
        return goal;
    }

    @Override
    public List<SportGoal> listGoals(Long userId) {
        List<SportGoal> goals = list(Wrappers.<SportGoal>lambdaQuery()
                .eq(SportGoal::getUserId, userId)
                .orderByDesc(SportGoal::getId));
        // 列表返回前重算：即使没有新的打卡动作，周期到点的目标也能正确翻成「已过期」
        for (SportGoal goal : goals) {
            recalcAndSave(goal, userId);
        }
        return goals;
    }

    @Override
    public void refreshGoalsForUser(Long userId) {
        List<SportGoal> goals = list(Wrappers.<SportGoal>lambdaQuery()
                .eq(SportGoal::getUserId, userId));
        for (SportGoal goal : goals) {
            recalcAndSave(goal, userId);
        }
    }

    @Override
    public SportGoal updateGoal(Long userId, SportGoal goal) {
        if (goal.getId() == null) {
            throw new BusinessException(400, "目标 id 不能为空");
        }
        // 以库中记录为基准更新，忽略入参中的 userId / achievedValue / status / createdAt，避免越权与脏数据
        SportGoal exist = requireOwned(userId, goal.getId());

        String goalType = StringUtils.hasText(goal.getGoalType()) ? goal.getGoalType() : exist.getGoalType();
        BigDecimal targetValue = goal.getTargetValue() != null ? goal.getTargetValue() : exist.getTargetValue();
        if (targetValue == null || targetValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(400, "目标值必须大于 0");
        }
        LocalDate periodStart = goal.getPeriodStart() != null ? goal.getPeriodStart() : exist.getPeriodStart();
        LocalDate periodEnd = goal.getPeriodEnd() != null ? goal.getPeriodEnd() : exist.getPeriodEnd();
        if (periodStart == null) {
            periodStart = LocalDate.now();
        }
        if (periodEnd == null) {
            periodEnd = periodStart.plusDays(6);
        }
        if (periodEnd.isBefore(periodStart)) {
            throw new BusinessException(400, "结束日期不能早于开始日期");
        }

        exist.setGoalType(goalType);
        exist.setTargetValue(targetValue);
        exist.setPeriodStart(periodStart);
        exist.setPeriodEnd(periodEnd);

        BigDecimal achieved = calcAchieved(userId, exist);
        exist.setAchievedValue(achieved);
        exist.setStatus(resolveStatus(exist, achieved));
        updateById(exist);
        return exist;
    }

    @Override
    public SportGoal refreshGoal(Long userId, Long id) {
        SportGoal goal = requireOwned(userId, id);
        BigDecimal achieved = calcAchieved(userId, goal);
        goal.setAchievedValue(achieved);
        goal.setStatus(resolveStatus(goal, achieved));
        updateById(goal);
        return goal;
    }

    @Override
    public void deleteGoal(Long userId, Long id) {
        requireOwned(userId, id);
        removeById(id);
    }

    private SportGoal requireOwned(Long userId, Long id) {
        SportGoal goal = getById(id);
        if (goal == null) {
            throw new BusinessException(404, "目标不存在");
        }
        if (!userId.equals(goal.getUserId())) {
            throw new BusinessException(403, "无权操作他人数据");
        }
        return goal;
    }

    /**
     * 按当前打卡记录重算目标的完成值与状态。
     * 只在结果真的变了才写库，避免每次查询都产生 UPDATE。
     */
    private void recalcAndSave(SportGoal goal, Long userId) {
        BigDecimal achieved = calcAchieved(userId, goal);
        String status = resolveStatus(goal, achieved);
        BigDecimal current = goal.getAchievedValue();
        boolean changed = current == null
                || current.compareTo(achieved) != 0
                || !status.equals(goal.getStatus());
        if (!changed) {
            return;
        }
        goal.setAchievedValue(achieved);
        goal.setStatus(status);
        updateById(goal);
    }

    /** 统计目标周期内的运动记录，算出当前完成值 */
    private BigDecimal calcAchieved(Long userId, SportGoal goal) {
        List<SportRecord> records = sportRecordMapper.selectList(Wrappers.<SportRecord>lambdaQuery()
                .eq(SportRecord::getUserId, userId)
                .ge(goal.getPeriodStart() != null, SportRecord::getRecordDate, goal.getPeriodStart())
                .le(goal.getPeriodEnd() != null, SportRecord::getRecordDate, goal.getPeriodEnd()));
        String type = goal.getGoalType() == null ? "" : goal.getGoalType();
        if (type.contains("时长")) {
            int total = records.stream()
                    .mapToInt(r -> r.getDurationMin() == null ? 0 : r.getDurationMin())
                    .sum();
            return BigDecimal.valueOf(total);
        }
        if (type.contains("热量") || type.equalsIgnoreCase("KCAL")) {
            return records.stream()
                    .map(r -> r.getCalories() == null ? BigDecimal.ZERO : r.getCalories())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        // 默认按次数统计
        return BigDecimal.valueOf(records.size());
    }

    private String resolveStatus(SportGoal goal, BigDecimal achieved) {
        if (achieved.compareTo(goal.getTargetValue()) >= 0) {
            return STATUS_DONE;
        }
        if (goal.getPeriodEnd() != null && goal.getPeriodEnd().isBefore(LocalDate.now())) {
            return STATUS_EXPIRED;
        }
        return STATUS_ONGOING;
    }
}