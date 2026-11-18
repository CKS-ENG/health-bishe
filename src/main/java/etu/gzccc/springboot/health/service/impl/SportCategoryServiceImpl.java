package etu.gzccc.springboot.health.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.entity.SportCategory;
import etu.gzccc.springboot.health.entity.SportRecord;
import etu.gzccc.springboot.health.mapper.SportCategoryMapper;
import etu.gzccc.springboot.health.mapper.SportRecordMapper;
import etu.gzccc.springboot.health.service.SportCategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 运动项目业务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SportCategoryServiceImpl extends ServiceImpl<SportCategoryMapper, SportCategory> implements SportCategoryService {

    /** 删除前检查是否有运动记录仍在引用 */
    private final SportRecordMapper sportRecordMapper;

    @Override
    public List<SportCategory> listAll() {
        return list(Wrappers.<SportCategory>lambdaQuery()
                .orderByAsc(SportCategory::getSortOrder)
                .orderByAsc(SportCategory::getId));
    }

    @Override
    public SportCategory getCategory(Long id) {
        SportCategory category = getById(id);
        if (category == null) {
            throw new BusinessException(404, "运动项目不存在");
        }
        return category;
    }

    @Override
    public SportCategory createCategory(SportCategory category) {
        category.setId(null);
        category.setCreatedAt(null);
        category.setName(requireName(category.getName()));
        requireUniqueName(category.getName(), null);
        if (category.getCaloriePerHr() == null) {
            category.setCaloriePerHr(0);
        }
        requireCalorieNotNegative(category.getCaloriePerHr());
        if (category.getSortOrder() == null) {
            category.setSortOrder(0);
        }
        save(category);
        log.info("新增运动项目: {}（id={}）", category.getName(), category.getId());
        return category;
    }

    @Override
    public SportCategory updateCategory(Long id, SportCategory category) {
        SportCategory exist = getCategory(id);
        String name = StringUtils.hasText(category.getName()) ? category.getName().trim() : exist.getName();
        requireUniqueName(name, id);

        Integer calorie = category.getCaloriePerHr() != null ? category.getCaloriePerHr() : exist.getCaloriePerHr();
        requireCalorieNotNegative(calorie);

        SportCategory update = new SportCategory();
        update.setId(id);
        update.setName(name);
        update.setUnit(category.getUnit() != null ? category.getUnit() : exist.getUnit());
        update.setCaloriePerHr(calorie);
        update.setIcon(category.getIcon() != null ? category.getIcon() : exist.getIcon());
        update.setSortOrder(category.getSortOrder() != null ? category.getSortOrder() : exist.getSortOrder());
        updateById(update);
        return getById(id);
    }

    @Override
    public void deleteCategory(Long id) {
        getCategory(id);
        long used = sportRecordMapper.selectCount(Wrappers.<SportRecord>lambdaQuery()
                .eq(SportRecord::getCategoryId, id));
        if (used > 0) {
            throw new BusinessException(400, "该运动项目已被 " + used + " 条运动记录使用，无法删除");
        }
        removeById(id);
        log.info("删除运动项目 id={}", id);
    }

    private String requireName(String name) {
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(400, "项目名称不能为空");
        }
        return name.trim();
    }

    private void requireUniqueName(String name, Long excludeId) {
        long count = count(Wrappers.<SportCategory>lambdaQuery()
                .eq(SportCategory::getName, name)
                .ne(excludeId != null, SportCategory::getId, excludeId));
        if (count > 0) {
            throw new BusinessException(400, "项目名称已存在");
        }
    }

    private void requireCalorieNotNegative(Integer calorie) {
        if (calorie != null && calorie < 0) {
            throw new BusinessException(400, "每小时消耗热量不能为负数");
        }
    }
}