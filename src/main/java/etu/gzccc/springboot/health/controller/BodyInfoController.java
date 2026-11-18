package etu.gzccc.springboot.health.controller;

import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.entity.BodyInfo;
import etu.gzccc.springboot.health.service.BodyInfoService;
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
 * 身体信息模块接口（需登录）
 */
@RestController
@RequestMapping("/api/bodyInfo")
@RequiredArgsConstructor
public class BodyInfoController {

    private final BodyInfoService bodyInfoService;

    /** 新增身体信息，返回自动计算的 BMI */
    @PostMapping
    public Result<BodyInfo> save(@RequestBody BodyInfo bodyInfo) {
        return Result.success("新增成功", bodyInfoService.saveBodyInfo(BaseContext.getUserId(), bodyInfo));
    }

    /** 查询当前用户全部身体信息 */
    @GetMapping
    public Result<List<BodyInfo>> list() {
        return Result.success(bodyInfoService.listByUser(BaseContext.getUserId()));
    }

    /** 查询最新一条身体信息 */
    @GetMapping("/latest")
    public Result<BodyInfo> latest() {
        return Result.success(bodyInfoService.getLatest(BaseContext.getUserId()));
    }

    /** 按 id 查询详情 */
    @GetMapping("/{id}")
    public Result<BodyInfo> getById(@PathVariable Long id) {
        return Result.success(bodyInfoService.getBodyInfo(BaseContext.getUserId(), id));
    }

    /** 修改身体信息，BMI 会重新计算 */
    @PutMapping
    public Result<BodyInfo> update(@RequestBody BodyInfo bodyInfo) {
        return Result.success("修改成功", bodyInfoService.updateBodyInfo(BaseContext.getUserId(), bodyInfo));
    }

    /** 删除身体信息 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bodyInfoService.deleteBodyInfo(BaseContext.getUserId(), id);
        return Result.success("删除成功", null);
    }
}