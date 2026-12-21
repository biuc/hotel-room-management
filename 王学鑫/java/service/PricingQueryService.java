package com.hotel.pricingquery.service;

import com.hotel.common.exception.BusinessException;
import com.hotel.pricingquery.dto.PricingQueryDtos.PriceRuleRequest;
import com.hotel.pricingquery.entity.PricingQueryEntities.Occupancy;
import com.hotel.pricingquery.entity.PricingQueryEntities.PriceRule;
import com.hotel.pricingquery.entity.PricingQueryEntities.Quote;
import com.hotel.pricingquery.entity.PricingQueryEntities.StayHistory;
import com.hotel.pricingquery.mapper.PricingQueryMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

/**
 * 房价与查询（王学鑫）：房价规则、报价、入住历史、在店客人、入住率。
 * 报价口径与前台成交价一致：会员专属规则 > 不限等级规则 > 基础房价。
 * 入住率 = 统计期入住客房夜数 /（启用客房数 × 统计天数），区间为 [start, end)。
 */
@Service
public class PricingQueryService {

    private static final Set<String> MEMBER_LEVELS = Set.of("NORMAL", "SILVER", "GOLD");

    private final PricingQueryMapper mapper;

    public PricingQueryService(PricingQueryMapper mapper) {
        this.mapper = mapper;
    }

    public List<PriceRule> listRules(Long roomTypeId) {
        return mapper.listRules(roomTypeId);
    }

    public PriceRule createRule(PriceRuleRequest req) {
        PriceRule rule = toRule(null, req);
        mapper.insertRule(rule);
        return rule;
    }

    public void updateRule(Long ruleId, PriceRuleRequest req) {
        if (mapper.updateRule(toRule(ruleId, req)) == 0) {
            throw new BusinessException(404, "房价规则不存在");
        }
    }

    public void deleteRule(Long ruleId) {
        if (mapper.deleteRule(ruleId) == 0) {
            throw new BusinessException(404, "房价规则不存在");
        }
    }

    private PriceRule toRule(Long ruleId, PriceRuleRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new BusinessException("结束日期不能早于开始日期");
        }
        if (req.memberLevel() != null && !req.memberLevel().isBlank()
                && !MEMBER_LEVELS.contains(req.memberLevel())) {
            throw new BusinessException("会员等级不合法");
        }
        PriceRule rule = new PriceRule();
        rule.setRuleId(ruleId);
        rule.setRoomTypeId(req.roomTypeId());
        rule.setStartDate(req.startDate());
        rule.setEndDate(req.endDate());
        rule.setMemberLevel(req.memberLevel() == null || req.memberLevel().isBlank()
                ? null : req.memberLevel());
        rule.setNightlyPrice(req.nightlyPrice());
        rule.setPriority(req.priority() == null ? 0 : req.priority());
        return rule;
    }

    public Quote quote(Long roomTypeId, LocalDate date, String memberLevel) {
        String typeName = mapper.findRoomTypeName(roomTypeId);
        if (typeName == null) {
            throw new BusinessException(404, "房型不存在");
        }
        String level = memberLevel == null || memberLevel.isBlank() ? "NORMAL" : memberLevel;
        BigDecimal price = mapper.findMemberRulePrice(roomTypeId, level, date);
        String source = "会员专属规则";
        if (price == null) {
            price = mapper.findGeneralRulePrice(roomTypeId, date);
            source = "时段规则";
        }
        if (price == null) {
            price = mapper.findBasePrice(roomTypeId);
            source = "基础房价";
        }
        return new Quote(roomTypeId, typeName, date, level, price, source);
    }

    public List<StayHistory> stayHistory(String keyword, Long customerId,
                                         LocalDateTime start, LocalDateTime end) {
        return mapper.listStayHistory(keyword, customerId, start, end);
    }

    public List<StayHistory> currentGuests(String keyword) {
        return mapper.listCurrentGuests(keyword);
    }

    public Occupancy occupancy(LocalDate start, LocalDate end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BusinessException("统计结束日期必须晚于开始日期");
        }
        long days = ChronoUnit.DAYS.between(start, end);
        int enabledRooms = mapper.countEnabledRooms();
        long occupied = mapper.sumOccupiedRoomNights(start, end);
        long total = enabledRooms * days;
        BigDecimal rate = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(occupied)
                        .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
        return new Occupancy(start, end, days, enabledRooms, occupied, total, rate);
    }
}
