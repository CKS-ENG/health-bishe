package etu.gzccc.springboot.health.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import etu.gzccc.springboot.health.entity.SportRecord;

import java.time.LocalDate;

/**
 * 运动记录业务接口
 *
 * <p>继承 IService 后自带 save / getById / updateById / removeById / list / page 等基础 CRUD。</p>
 */
public interface SportRecordService extends IService<SportRecord> {

    /** 新增运动记录（根据项目自动补齐名称与消耗热量） */
    SportRecord addRecord(Long userId, SportRecord record);

    /** 分页查询某用户的运动记录 */
    IPage<SportRecord> pageRecords(Long userId, LocalDate startDate, LocalDate endDate, long pageNo, long pageSize);

    /** 修改运动记录（校验归属，防止越权） */
    SportRecord updateRecord(Long userId, SportRecord record);

    /** 删除运动记录（校验归属，防止越权） */
    void deleteRecord(Long userId, Long id);
}