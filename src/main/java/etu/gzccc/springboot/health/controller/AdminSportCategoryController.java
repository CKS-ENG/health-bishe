package etu.gzccc.springboot.health.controller;

import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.entity.SportCategory;
import etu.gzccc.springboot.health.service.SportCategoryService;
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
 * 运动项目管理接口（仅管理员）
 *
 * <p>路径以 /api/admin 开头，由 AdminInterceptor 校验 ADMIN 角色。</p>
 */
@RestController
@RequestMapping("/api/admin/sportCategory")
@RequiredArgsConstructor
public class AdminSportCategoryController {

    private final SportCategoryService sportCategoryService;

    /** 查询全部运动项目 */
    @GetMapping
    public Result<List<SportCategory>> list() {
        return Result.success(sportCategoryService.listAll());
    }

    /** 查询运动项目详情 */
    @GetMapping("/{id}")
    public Result<SportCategory> detail(@PathVariable Long id) {
        return Result.success(sportCategoryService.getCategory(id));
    }

    /** 新增运动项目 */
    @PostMapping
    public Result<SportCategory> create(@RequestBody SportCategory category) {
        return Result.success("新增成功", sportCategoryService.createCategory(category));
    }

    /** 修改运动项目 */
    @PutMapping("/{id}")
    public Result<SportCategory> update(@PathVariable Long id, @RequestBody SportCategory category) {
        return Result.success("修改成功", sportCategoryService.updateCategory(id, category));
    }

    /** 删除运动项目 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sportCategoryService.deleteCategory(id);
        return Result.success("删除成功", null);
    }
}