package etu.gzccc.springboot.health.controller;

import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.entity.SportGoal;
import etu.gzccc.springboot.health.service.SportGoalService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 运动目标接口（需登录）
 */
@RestController
@RequestMapping("/api/sportGoal")
@RequiredArgsConstructor
public class SportGoalController {

    private final SportGoalService sportGoalService;

    /** 新建目标 */
    @PostMapping
    public Result<SportGoal> create(@RequestBody SportGoal goal) {
        return Result.success("创建成功", sportGoalService.createGoal(BaseContext.getUserId(), goal));
    }

    /** 查询全部目标 */
    @GetMapping
    public Result<List<SportGoal>> list() {
        return Result.success(sportGoalService.listGoals(BaseContext.getUserId()));
    }

    /** 修改目标 */
    @PutMapping
    public Result<SportGoal> update(@RequestBody SportGoal goal) {
        return Result.success("修改成功", sportGoalService.updateGoal(BaseContext.getUserId(), goal));
    }

    /** 重新计算目标完成度与状态 */
    @PutMapping("/{id}/refresh")
    public Result<SportGoal> refresh(@PathVariable Long id) {
        return Result.success("刷新成功", sportGoalService.refreshGoal(BaseContext.getUserId(), id));
    }

    /** 删除目标 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sportGoalService.deleteGoal(BaseContext.getUserId(), id);
        return Result.success("删除成功", null);
    }
}