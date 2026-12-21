package com.hotel.pricingquery.mapper;

import com.hotel.pricingquery.entity.PricingQueryEntities.PriceRule;
import com.hotel.pricingquery.entity.PricingQueryEntities.StayHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PricingQueryMapper {

    List<PriceRule> listRules(@Param("roomTypeId") Long roomTypeId);
    int insertRule(PriceRule rule);
    int updateRule(PriceRule rule);
    int deleteRule(@Param("ruleId") Long ruleId);

    String findRoomTypeName(@Param("roomTypeId") Long roomTypeId);
    BigDecimal findMemberRulePrice(@Param("roomTypeId") Long roomTypeId,
                                   @Param("memberLevel") String memberLevel,
                                   @Param("date") LocalDate date);
    BigDecimal findGeneralRulePrice(@Param("roomTypeId") Long roomTypeId,
                                    @Param("date") LocalDate date);
    BigDecimal findBasePrice(@Param("roomTypeId") Long roomTypeId);

    List<StayHistory> listStayHistory(@Param("keyword") String keyword,
                                      @Param("customerId") Long customerId,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);

    List<StayHistory> listCurrentGuests(@Param("keyword") String keyword);

    int countEnabledRooms();
    /** 统计期内入住客房夜数：每条用房记录与统计区间重叠的天数之和（按日期截断）。 */
    Long sumOccupiedRoomNights(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
