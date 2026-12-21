package com.hotel.frontdesk.mapper;

import com.hotel.frontdesk.entity.FrontDeskEntities.CheckIn;
import com.hotel.frontdesk.entity.FrontDeskEntities.Consumption;
import com.hotel.frontdesk.entity.FrontDeskEntities.Payment;
import com.hotel.frontdesk.entity.FrontDeskEntities.RoomUse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface FrontDeskMapper {

    List<CheckIn> listCheckIns(@Param("status") String status, @Param("keyword") String keyword);
    CheckIn findCheckIn(@Param("checkInId") Long checkInId);
    int insertCheckIn(CheckIn checkIn);
    int countCustomer(@Param("customerId") Long customerId);

    int insertGuest(@Param("checkInId") Long checkInId, @Param("customerId") Long customerId);
    int markReservationCheckedIn(@Param("reservationId") Long reservationId);
    String findReservationStatus(@Param("reservationId") Long reservationId);
    String findCustomerMemberLevel(@Param("customerId") Long customerId);

    /** 客房可分配检查：启用 + 净房 + 无未结束用房记录，返回 1 表示可分配。 */
    int countAssignableRoom(@Param("roomId") Long roomId);
    Long findRoomTypeId(@Param("roomId") Long roomId);
    /** 成交价：会员专属规则 > 不限等级规则（同层 priority 大者）> 基础房价。 */
    BigDecimal findNightlyPrice(@Param("roomTypeId") Long roomTypeId,
                                @Param("memberLevel") String memberLevel,
                                @Param("date") LocalDate date);

    int insertRoomUse(RoomUse roomUse);
    List<RoomUse> listRoomUses(@Param("checkInId") Long checkInId);
    RoomUse findActiveRoomUse(@Param("checkInId") Long checkInId, @Param("roomId") Long roomId);
    int endRoomUse(@Param("roomUseId") Long roomUseId,
                   @Param("endTime") LocalDateTime endTime,
                   @Param("roomFee") BigDecimal roomFee);
    int markRoomDirty(@Param("roomId") Long roomId);
    int insertHousekeepingTask(@Param("roomId") Long roomId,
                               @Param("checkInId") Long checkInId,
                               @Param("taskType") String taskType,
                               @Param("taskDate") LocalDate taskDate);

    int insertPayment(Payment payment);
    List<Payment> listPayments(@Param("checkInId") Long checkInId);

    BigDecimal findGoodsPrice(@Param("goodsId") Long goodsId);
    int decreaseGoodsStock(@Param("goodsId") Long goodsId, @Param("quantity") Integer quantity);
    int insertConsumption(Consumption consumption);
    List<Consumption> listConsumptions(@Param("checkInId") Long checkInId);

    int extendCheckIn(@Param("checkInId") Long checkInId,
                      @Param("expectedCheckOut") LocalDateTime expectedCheckOut);
    int checkout(@Param("checkInId") Long checkInId,
                 @Param("actualCheckOut") LocalDateTime actualCheckOut,
                 @Param("settlementAmount") BigDecimal settlementAmount);
}
