package com.hotel.reservation.entity;

import java.time.LocalDateTime;

public class Reservation {
    private Long reservationId;
    private Long customerId;
    private String customerName;
    private Long roomTypeId;
    private String roomTypeName;
    private Integer roomCount;
    private LocalDateTime plannedCheckIn;
    private LocalDateTime plannedCheckOut;
    private LocalDateTime holdDeadline;
    private String status;
    private LocalDateTime createdAt;

    public Long getReservationId() { return reservationId; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public Long getRoomTypeId() { return roomTypeId; }
    public void setRoomTypeId(Long roomTypeId) { this.roomTypeId = roomTypeId; }
    public String getRoomTypeName() { return roomTypeName; }
    public void setRoomTypeName(String roomTypeName) { this.roomTypeName = roomTypeName; }
    public Integer getRoomCount() { return roomCount; }
    public void setRoomCount(Integer roomCount) { this.roomCount = roomCount; }
    public LocalDateTime getPlannedCheckIn() { return plannedCheckIn; }
    public void setPlannedCheckIn(LocalDateTime plannedCheckIn) { this.plannedCheckIn = plannedCheckIn; }
    public LocalDateTime getPlannedCheckOut() { return plannedCheckOut; }
    public void setPlannedCheckOut(LocalDateTime plannedCheckOut) { this.plannedCheckOut = plannedCheckOut; }
    public LocalDateTime getHoldDeadline() { return holdDeadline; }
    public void setHoldDeadline(LocalDateTime holdDeadline) { this.holdDeadline = holdDeadline; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
