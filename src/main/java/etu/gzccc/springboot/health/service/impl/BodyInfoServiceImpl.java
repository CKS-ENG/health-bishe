package etu.gzccc.springboot.health.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.entity.BodyInfo;
import etu.gzccc.springboot.health.mapper.BodyInfoMapper;
import etu.gzccc.springboot.health.service.BodyInfoService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * 身体信息业务实现
 */
@Service
public class BodyInfoServiceImpl extends ServiceImpl<BodyInfoMapper, BodyInfo> implements BodyInfoService {

    @Override
    public BodyInfo saveBodyInfo(Long userId, BodyInfo bodyInfo) {
        bodyInfo.setId(null);
        bodyInfo.setUserId(userId);
        if (bodyInfo.getRecordDate() == null) {
            bodyInfo.setRecordDate(LocalDate.now());
        }
        BigDecimal bmi = calcBmi(bodyInfo.getHeight(), bodyInfo.getWeight());
        bodyInfo.setBmi(bmi);
        bodyInfo.setBmiCategory(bmi == null ? null : categoryOf(bmi));
        save(bodyInfo);
        return bodyInfo;
    }

    @Override
    public BodyInfo updateBodyInfo(Long userId, BodyInfo bodyInfo) {
        if (bodyInfo.getId() == null) {
            throw new BusinessException(400, "记录 id 不能为空");
        }
        BodyInfo exist = getBodyInfo(userId, bodyInfo.getId());
        // 未传身高体重时沿用原值，保证 BMI 能重算
        BigDecimal height = bodyInfo.getHeight() != null ? bodyInfo.getHeight() : exist.getHeight();
        BigDecimal weight = bodyInfo.getWeight() != null ? bodyInfo.getWeight() : exist.getWeight();
        BigDecimal bmi = calcBmi(height, weight);
        bodyInfo.setUserId(userId);
        bodyInfo.setBmi(bmi);
        bodyInfo.setBmiCategory(bmi == null ? null : categoryOf(bmi));
        updateById(bodyInfo);
        return getById(bodyInfo.getId());
    }

    @Override
    public List<BodyInfo> listByUser(Long userId) {
        return list(Wrappers.<BodyInfo>lambdaQuery()
                .eq(BodyInfo::getUserId, userId)
                .orderByDesc(BodyInfo::getRecordDate)
                .orderByDesc(BodyInfo::getId));
    }

    @Override
    public BodyInfo getLatest(Long userId) {
        List<BodyInfo> list = list(Wrappers.<BodyInfo>lambdaQuery()
                .eq(BodyInfo::getUserId, userId)
                .orderByDesc(BodyInfo::getRecordDate)
                .orderByDesc(BodyInfo::getId)
                .last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public BodyInfo getBodyInfo(Long userId, Long id) {
        BodyInfo exist = getById(id);
        if (exist == null) {
            throw new BusinessException(404, "记录不存在");
        }
        if (!userId.equals(exist.getUserId())) {
            throw new BusinessException(403, "无权操作他人数据");
        }
        return exist;
    }

    @Override
    public void deleteBodyInfo(Long userId, Long id) {
        getBodyInfo(userId, id);
        removeById(id);
    }

    /** BMI = 体重(kg) / 身高(m)²，保留 1 位小数 */
    private BigDecimal calcBmi(BigDecimal height, BigDecimal weight) {
        if (height == null || weight == null || height.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        BigDecimal heightM = height.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        return weight.divide(heightM.multiply(heightM), 1, RoundingMode.HALF_UP);
    }

    /** 中国成人 BMI 分类标准 */
    private String categoryOf(BigDecimal bmi) {
        double v = bmi.doubleValue();
        if (v < 18.5) {
            return "偏瘦";
        }
        if (v < 24) {
            return "正常";
        }
        if (v < 28) {
            return "超重";
        }
        return "肥胖";
    }
}