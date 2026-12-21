package com.hotel.reservation.entity;

import java.math.BigDecimal;

/** 某房型在查询时段的可预订数量：启用客房数 - 有效预订占用 - 在住占用。 */
public class Availability {
    private Long roomTypeId;
    private String typeName;
    private BigDecimal basePrice;
    private Integer capacity;
    private Integer totalRooms;
    private Integer reservedRooms;
    private Integer occupiedRooms;
    private Integer availableRooms;

    public Long getRoomTypeId() { return roomTypeId; }
    public void setRoomTypeId(Long roomTypeId) { this.roomTypeId = roomTypeId; }
    public String getTypeName() { return typeName; }
    public void setTypeName(String typeName) { this.typeName = typeName; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public Integer getTotalRooms() { return totalRooms; }
    public void setTotalRooms(Integer totalRooms) { this.totalRooms = totalRooms; }
    public Integer getReservedRooms() { return reservedRooms; }
    public void setReservedRooms(Integer reservedRooms) { this.reservedRooms = reservedRooms; }
    public Integer getOccupiedRooms() { return occupiedRooms; }
    public void setOccupiedRooms(Integer occupiedRooms) { this.occupiedRooms = occupiedRooms; }
    public Integer getAvailableRooms() { return availableRooms; }
    public void setAvailableRooms(Integer availableRooms) { this.availableRooms = availableRooms; }
}
