package etu.gzccc.springboot.health.service;

import com.baomidou.mybatisplus.spring.service.IService;
import etu.gzccc.springboot.health.entity.SportCategory;

import java.util.List;

/**
 * 运动项目业务接口
 *
 * <p>继承 IService 后自带 save / getById / updateById / removeById / list / page 等基础 CRUD。</p>
 */
public interface SportCategoryService extends IService<SportCategory> {

    /** 查询全部运动项目（按 sort_order 升序） */
    List<SportCategory> listAll();

    /** 按 id 查询（不存在时抛 404） */
    SportCategory getCategory(Long id);

    // ==================== 管理员维护 ====================

    /** 新增运动项目（名称唯一，热量不能为负） */
    SportCategory createCategory(SportCategory category);

    /** 修改运动项目（不传的字段沿用原值） */
    SportCategory updateCategory(Long id, SportCategory category);

    /** 删除运动项目（仍被运动记录引用时禁止删除） */
    void deleteCategory(Long id);
}