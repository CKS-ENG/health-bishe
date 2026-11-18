package etu.gzccc.springboot.health.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.entity.SportCategory;
import etu.gzccc.springboot.health.entity.SportRecord;
import etu.gzccc.springboot.health.mapper.SportCategoryMapper;
import etu.gzccc.springboot.health.mapper.SportRecordMapper;
import etu.gzccc.springboot.health.service.SportGoalService;
import etu.gzccc.springboot.health.service.SportRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * 运动记录业务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SportRecordServiceImpl extends ServiceImpl<SportRecordMapper, SportRecord> implements SportRecordService {

    private final SportCategoryMapper sportCategoryMapper;
    /** 打卡记录变化后，联动重算该用户的运动目标完成度与状态 */
    private final SportGoalService sportGoalService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SportRecord addRecord(Long userId, SportRecord record) {
        record.setId(null);
        record.setUserId(userId);
        if (record.getRecordDate() == null) {
            record.setRecordDate(LocalDate.now());
        }
        if (!StringUtils.hasText(record.getSportName())) {
            throw new BusinessException(400, "运动名称不能为空");
        }
        fillCaloriesIfAbsent(record, null);
        save(record);
        sportGoalService.refreshGoalsForUser(userId);
        return record;
    }

    @Override
    public IPage<SportRecord> pageRecords(Long userId, LocalDate startDate, LocalDate endDate, long pageNo, long pageSize) {
        Page<SportRecord> pageParam = new Page<>(Math.max(pageNo, 1), Math.min(Math.max(pageSize, 1), 100));
        return page(pageParam, Wrappers.<SportRecord>lambdaQuery()
                .eq(SportRecord::getUserId, userId)
                .ge(startDate != null, SportRecord::getRecordDate, startDate)
                .le(endDate != null, SportRecord::getRecordDate, endDate)
                .orderByDesc(SportRecord::getRecordDate)
                .orderByDesc(SportRecord::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SportRecord updateRecord(Long userId, SportRecord record) {
        if (record.getId() == null) {
            throw new BusinessException(400, "记录 id 不能为空");
        }
        SportRecord exist = requireOwned(userId, record.getId());
        record.setUserId(userId);
        // 未显式传入热量时，按运动项目重新计算
        if (record.getCalories() == null) {
            fillCaloriesIfAbsent(record, exist);
        }
        updateById(record);
        sportGoalService.refreshGoalsForUser(userId);
        return getById(record.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRecord(Long userId, Long id) {
        requireOwned(userId, id);
        removeById(id);
        // 删掉记录后，原已达标的周期目标可能回落，需同步重算
        sportGoalService.refreshGoalsForUser(userId);
    }

    private SportRecord requireOwned(Long userId, Long id) {
        SportRecord exist = getById(id);
        if (exist == null) {
            throw new BusinessException(404, "运动记录不存在");
        }
        if (!userId.equals(exist.getUserId())) {
            throw new BusinessException(403, "无权操作他人数据");
        }
        return exist;
    }

    /**
     * 根据运动项目的参考热量计算消耗：caloriePerHr * 时长(分钟) / 60
     *
     * @param fallback 修改场景下的原记录，用于补全未传的 categoryId / durationMin
     */
    private void fillCaloriesIfAbsent(SportRecord record, SportRecord fallback) {
        Long categoryId = record.getCategoryId() != null ? record.getCategoryId()
                : (fallback == null ? null : fallback.getCategoryId());
        if (categoryId == null) {
            return;
        }
        Integer durationMin = record.getDurationMin() != null ? record.getDurationMin()
                : (fallback == null ? null : fallback.getDurationMin());
        if (durationMin == null || durationMin <= 0) {
            return;
        }
        SportCategory category = sportCategoryMapper.selectById(categoryId);
        if (category == null || category.getCaloriePerHr() == null) {
            return;
        }
        BigDecimal hours = BigDecimal.valueOf(durationMin)
                .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        record.setCalories(BigDecimal.valueOf(category.getCaloriePerHr())
                .multiply(hours)
                .setScale(1, RoundingMode.HALF_UP));
    }
}