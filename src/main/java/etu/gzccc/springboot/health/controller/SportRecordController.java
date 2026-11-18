package etu.gzccc.springboot.health.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.entity.SportRecord;
import etu.gzccc.springboot.health.service.SportRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 运动记录接口（需登录）
 */
@RestController
@RequestMapping("/api/sportRecord")
@RequiredArgsConstructor
public class SportRecordController {

    private final SportRecordService sportRecordService;

    /** 运动打卡 */
    @PostMapping
    public Result<SportRecord> add(@RequestBody SportRecord record) {
        return Result.success("打卡成功", sportRecordService.addRecord(BaseContext.getUserId(), record));
    }

    /** 分页查询运动记录 */
    @GetMapping
    public Result<IPage<SportRecord>> page(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(sportRecordService.pageRecords(BaseContext.getUserId(), startDate, endDate, pageNo, pageSize));
    }

    /** 修改运动记录 */
    @PutMapping
    public Result<SportRecord> update(@RequestBody SportRecord record) {
        return Result.success("修改成功", sportRecordService.updateRecord(BaseContext.getUserId(), record));
    }

    /** 删除运动记录 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sportRecordService.deleteRecord(BaseContext.getUserId(), id);
        return Result.success("删除成功", null);
    }
}