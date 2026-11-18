package etu.gzccc.springboot.health.service;

import com.baomidou.mybatisplus.spring.service.IService;
import etu.gzccc.springboot.health.entity.BodyInfo;

import java.util.List;

/**
 * 身体信息业务接口
 *
 * <p>继承 IService 后自带 save / getById / updateById / removeById / list / page 等基础 CRUD。</p>
 */
public interface BodyInfoService extends IService<BodyInfo> {

    /** 新增一条身体信息（自动计算 BMI 与分类） */
    BodyInfo saveBodyInfo(Long userId, BodyInfo bodyInfo);

    /** 修改一条身体信息（校验归属，并重新计算 BMI） */
    BodyInfo updateBodyInfo(Long userId, BodyInfo bodyInfo);

    /** 查询某用户全部身体信息（按日期倒序） */
    List<BodyInfo> listByUser(Long userId);

    /** 查询某用户最新一条身体信息 */
    BodyInfo getLatest(Long userId);

    /** 查询详情（校验归属，防止越权） */
    BodyInfo getBodyInfo(Long userId, Long id);

    /** 删除（校验归属，防止越权） */
    void deleteBodyInfo(Long userId, Long id);
}