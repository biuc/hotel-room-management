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
 * 房价与查询业务层（王学鑫）：房价规则、报价、入住历史、在店客人、入住率。
 * Service 负责业务判断：日期合不合法、会员等级合不合法、报价按哪层规则取价；
 * 查数据库交给 Mapper，SQL 在 PricingQueryMapper.xml 里。
 * 报价口径与前台成交价一致：会员专属规则 > 不限等级规则 > 基础房价。
 * 入住率 = 统计期入住客房夜数 /（启用客房数 × 统计天数），区间为 [start, end)。
 */
@Service
public class PricingQueryService {

    // 会员只有这三个等级：普通、银卡、金卡，规则里的等级必须在这集合内。
    private static final Set<String> MEMBER_LEVELS = Set.of("NORMAL", "SILVER", "GOLD");

    // 数据库访问层，构造方法注入。
    private final PricingQueryMapper mapper;

    public PricingQueryService(PricingQueryMapper mapper) {
        this.mapper = mapper;
    }

    /** 房价规则列表，房型筛选原样交给 Mapper。 */
    public List<PriceRule> listRules(Long roomTypeId) {
        return mapper.listRules(roomTypeId);
    }

    /**
     * 新增房价规则：先把请求转成规则对象并做业务校验，再插入数据库。
     * 插入后对象里带上了自动生成的规则编号，直接返回给前端。
     */
    public PriceRule createRule(PriceRuleRequest req) {
        PriceRule rule = toRule(null, req);
        mapper.insertRule(rule);
        return rule;
    }

    /**
     * 修改房价规则。Mapper 返回实际改动的行数，
     * 改动 0 行说明这个编号的规则根本不存在，抛 404 业务异常。
     */
    public void updateRule(Long ruleId, PriceRuleRequest req) {
        if (mapper.updateRule(toRule(ruleId, req)) == 0) {
            throw new BusinessException(404, "房价规则不存在");
        }
    }

    /** 删除房价规则，删掉 0 行同样说明规则不存在，抛 404。 */
    public void deleteRule(Long ruleId) {
        if (mapper.deleteRule(ruleId) == 0) {
            throw new BusinessException(404, "房价规则不存在");
        }
    }

    /**
     * 把前端请求转成规则对象，新增和修改共用这一处转换和校验：
     * 结束日期不能早于开始日期；会员等级填了就必须是三个合法等级之一；
     * 等级没填或填空字符串，统一存成空值，表示不限等级；
     * 优先级没填默认 0。校验不过抛业务异常，前端收到中文提示。
     */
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

    /**
     * 报价：先确认房型存在，再按三层顺序找价。
     * 第一层查这个会员等级的专属规则价，第二层查不限等级的时段规则价，
     * 都没有就用房型基础价兜底。每一层查到就停，不再往下找。
     * 会员等级没传按普通会员算。返回里带价格来源，方便验收时说明这个价哪来的。
     */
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

    /** 入住历史查询，筛选条件原样交给 Mapper。 */
    public List<StayHistory> stayHistory(String keyword, Long customerId,
                                         LocalDateTime start, LocalDateTime end) {
        return mapper.listStayHistory(keyword, customerId, start, end);
    }

    /** 在店客人查询，只查状态为在住的记录，关键词原样交给 Mapper。 */
    public List<StayHistory> currentGuests(String keyword) {
        return mapper.listCurrentGuests(keyword);
    }

    /**
     * 入住率统计：先校验结束日期晚于开始日期，再算三样东西。
     * 天数是起止日期相减；总间夜是启用房间数乘天数，停用的房不算；
     * 已住间夜由 Mapper 按用房记录和统计时段的重叠天数汇总。
     * 入住率等于已住间夜除以总间夜，保留四位小数、四舍五入；
     * 总间夜为零时直接给零，避免除以零报错。
     * 当天入住当天退房按零晚计，这是已知口径。
     */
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
