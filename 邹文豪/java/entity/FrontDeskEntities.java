package com.hotel.frontdesk.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 前台管理模块实体集合。 */
public final class FrontDeskEntities {

    private FrontDeskEntities() {
    }

    public static class CheckIn {
        private Long checkInId;
        private Long customerId;
        private String customerName;
        private Long reservationId;
        private LocalDateTime checkInTime;
        private LocalDateTime expectedCheckOut;
        private LocalDateTime actualCheckOut;
        private String status;
        private BigDecimal settlementAmount;
        private String roomNos;

        public Long getCheckInId() { return checkInId; }
        public void setCheckInId(Long v) { this.checkInId = v; }
        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long v) { this.customerId = v; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String v) { this.customerName = v; }
        public Long getReservationId() { return reservationId; }
        public void setReservationId(Long v) { this.reservationId = v; }
        public LocalDateTime getCheckInTime() { return checkInTime; }
        public void setCheckInTime(LocalDateTime v) { this.checkInTime = v; }
        public LocalDateTime getExpectedCheckOut() { return expectedCheckOut; }
        public void setExpectedCheckOut(LocalDateTime v) { this.expectedCheckOut = v; }
        public LocalDateTime getActualCheckOut() { return actualCheckOut; }
        public void setActualCheckOut(LocalDateTime v) { this.actualCheckOut = v; }
        public String getStatus() { return status; }
        public void setStatus(String v) { this.status = v; }
        public BigDecimal getSettlementAmount() { return settlementAmount; }
        public void setSettlementAmount(BigDecimal v) { this.settlementAmount = v; }
        public String getRoomNos() { return roomNos; }
        public void setRoomNos(String v) { this.roomNos = v; }
    }

    public static class RoomUse {
        private Long roomUseId;
        private Long checkInId;
        private Long roomId;
        private String roomNo;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private BigDecimal nightlyPrice;
        private BigDecimal roomFee;

        public Long getRoomUseId() { return roomUseId; }
        public void setRoomUseId(Long v) { this.roomUseId = v; }
        public Long getCheckInId() { return checkInId; }
        public void setCheckInId(Long v) { this.checkInId = v; }
        public Long getRoomId() { return roomId; }
        public void setRoomId(Long v) { this.roomId = v; }
        public String getRoomNo() { return roomNo; }
        public void setRoomNo(String v) { this.roomNo = v; }
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime v) { this.startTime = v; }
        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime v) { this.endTime = v; }
        public BigDecimal getNightlyPrice() { return nightlyPrice; }
        public void setNightlyPrice(BigDecimal v) { this.nightlyPrice = v; }
        public BigDecimal getRoomFee() { return roomFee; }
        public void setRoomFee(BigDecimal v) { this.roomFee = v; }
    }

    public static class Consumption {
        private Long consumptionId;
        private Long checkInId;
        private Long goodsId;
        private String goodsName;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal amount;
        private LocalDateTime consumedAt;

        public Long getConsumptionId() { return consumptionId; }
        public void setConsumptionId(Long v) { this.consumptionId = v; }
        public Long getCheckInId() { return checkInId; }
        public void setCheckInId(Long v) { this.checkInId = v; }
        public Long getGoodsId() { return goodsId; }
        public void setGoodsId(Long v) { this.goodsId = v; }
        public String getGoodsName() { return goodsName; }
        public void setGoodsName(String v) { this.goodsName = v; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer v) { this.quantity = v; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal v) { this.unitPrice = v; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal v) { this.amount = v; }
        public LocalDateTime getConsumedAt() { return consumedAt; }
        public void setConsumedAt(LocalDateTime v) { this.consumedAt = v; }
    }

    public static class Payment {
        private Long paymentId;
        private Long checkInId;
        private Long reservationId;
        private String paymentType;
        private BigDecimal amount;
        private String payMethod;
        private LocalDateTime paidAt;

        public Long getPaymentId() { return paymentId; }
        public void setPaymentId(Long v) { this.paymentId = v; }
        public Long getCheckInId() { return checkInId; }
        public void setCheckInId(Long v) { this.checkInId = v; }
        public Long getReservationId() { return reservationId; }
        public void setReservationId(Long v) { this.reservationId = v; }
        public String getPaymentType() { return paymentType; }
        public void setPaymentType(String v) { this.paymentType = v; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal v) { this.amount = v; }
        public String getPayMethod() { return payMethod; }
        public void setPayMethod(String v) { this.payMethod = v; }
        public LocalDateTime getPaidAt() { return paidAt; }
        public void setPaidAt(LocalDateTime v) { this.paidAt = v; }
    }

    /** 账单汇总：房费 + 消费 = 应收；已收 = 押金+预收款+结算收款-退款。 */
    public record Bill(Long checkInId, BigDecimal roomFeeTotal, BigDecimal consumptionTotal,
                       BigDecimal receivable, BigDecimal paidTotal, BigDecimal balance,
                       List<RoomUse> roomUses, List<Consumption> consumptions,
                       List<Payment> payments) {
    }
}
