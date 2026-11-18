package etu.gzccc.springboot.health.controller;

import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.entity.SportCategory;
import etu.gzccc.springboot.health.service.SportCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 运动项目接口（公开）
 */
@RestController
@RequestMapping("/api/sportCategory")
@RequiredArgsConstructor
public class SportCategoryController {

    private final SportCategoryService sportCategoryService;

    /** 查询全部运动项目 */
    @GetMapping
    public Result<List<SportCategory>> list() {
        return Result.success(sportCategoryService.listAll());
    }

    /** 按 id 查询运动项目 */
    @GetMapping("/{id}")
    public Result<SportCategory> getById(@PathVariable Long id) {
        return Result.success(sportCategoryService.getCategory(id));
    }
}