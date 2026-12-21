package com.hotel.statisticscomplaint.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class StatisticsComplaintEntities {

    private StatisticsComplaintEntities() {
    }

    /** 房态：占用由未结束用房记录推导，可入住 = 启用 + 净房 + 未占用。 */
    public static class RoomStatus {
        private Long roomId;
        private String roomNo;
        private Integer floor;
        private String roomTypeName;
        private String cleanStatus;
        private String status;
        private Boolean occupied;
        private String guestName;
        private Boolean available;

        public Long getRoomId() { return roomId; }
        public void setRoomId(Long v) { this.roomId = v; }
        public String getRoomNo() { return roomNo; }
        public void setRoomNo(String v) { this.roomNo = v; }
        public Integer getFloor() { return floor; }
        public void setFloor(Integer v) { this.floor = v; }
        public String getRoomTypeName() { return roomTypeName; }
        public void setRoomTypeName(String v) { this.roomTypeName = v; }
        public String getCleanStatus() { return cleanStatus; }
        public void setCleanStatus(String v) { this.cleanStatus = v; }
        public String getStatus() { return status; }
        public void setStatus(String v) { this.status = v; }
        public Boolean getOccupied() { return occupied; }
        public void setOccupied(Boolean v) { this.occupied = v; }
        public String getGuestName() { return guestName; }
        public void setGuestName(String v) { this.guestName = v; }
        public Boolean getAvailable() { return available; }
        public void setAvailable(Boolean v) { this.available = v; }
    }

    public static class Complaint {
        private Long complaintId;
        private Long customerId;
        private String customerName;
        private Long checkInId;
        private Long roomId;
        private String roomNo;
        private String content;
        private String status;
        private Long handlerId;
        private String handlerName;
        private String result;
        private LocalDateTime createdAt;
        private LocalDateTime handledAt;

        public Long getComplaintId() { return complaintId; }
        public void setComplaintId(Long v) { this.complaintId = v; }
        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long v) { this.customerId = v; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String v) { this.customerName = v; }
        public Long getCheckInId() { return checkInId; }
        public void setCheckInId(Long v) { this.checkInId = v; }
        public Long getRoomId() { return roomId; }
        public void setRoomId(Long v) { this.roomId = v; }
        public String getRoomNo() { return roomNo; }
        public void setRoomNo(String v) { this.roomNo = v; }
        public String getContent() { return content; }
        public void setContent(String v) { this.content = v; }
        public String getStatus() { return status; }
        public void setStatus(String v) { this.status = v; }
        public Long getHandlerId() { return handlerId; }
        public void setHandlerId(Long v) { this.handlerId = v; }
        public String getHandlerName() { return handlerName; }
        public void setHandlerName(String v) { this.handlerName = v; }
        public String getResult() { return result; }
        public void setResult(String v) { this.result = v; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
        public LocalDateTime getHandledAt() { return handledAt; }
        public void setHandledAt(LocalDateTime v) { this.handledAt = v; }
    }

    /** 营业额口径：结算收款 - 退款，按入账时间归期；押金/预收款不计。 */
    public record Revenue(String period, BigDecimal settlementTotal,
                          BigDecimal refundTotal, BigDecimal revenue) {
    }
}
