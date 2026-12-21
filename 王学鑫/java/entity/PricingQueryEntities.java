package com.hotel.pricingquery.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class PricingQueryEntities {

    private PricingQueryEntities() {
    }

    public static class PriceRule {
        private Long ruleId;
        private Long roomTypeId;
        private String roomTypeName;
        private LocalDate startDate;
        private LocalDate endDate;
        private String memberLevel;
        private BigDecimal nightlyPrice;
        private Integer priority;

        public Long getRuleId() { return ruleId; }
        public void setRuleId(Long v) { this.ruleId = v; }
        public Long getRoomTypeId() { return roomTypeId; }
        public void setRoomTypeId(Long v) { this.roomTypeId = v; }
        public String getRoomTypeName() { return roomTypeName; }
        public void setRoomTypeName(String v) { this.roomTypeName = v; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate v) { this.startDate = v; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate v) { this.endDate = v; }
        public String getMemberLevel() { return memberLevel; }
        public void setMemberLevel(String v) { this.memberLevel = v; }
        public BigDecimal getNightlyPrice() { return nightlyPrice; }
        public void setNightlyPrice(BigDecimal v) { this.nightlyPrice = v; }
        public Integer getPriority() { return priority; }
        public void setPriority(Integer v) { this.priority = v; }
    }

    public static class StayHistory {
        private Long checkInId;
        private Long customerId;
        private String customerName;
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

    public record Quote(Long roomTypeId, String roomTypeName, LocalDate date,
                        String memberLevel, BigDecimal nightlyPrice, String source) {
    }

    public record Occupancy(LocalDate startDate, LocalDate endDate, long days,
                            int enabledRooms, long occupiedRoomNights,
                            long totalRoomNights, BigDecimal occupancyRate) {
    }
}
