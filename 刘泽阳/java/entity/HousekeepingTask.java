package com.hotel.housekeeping.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class HousekeepingTask {
    private Long taskId;
    private Long roomId;
    private String roomNo;
    private String cleanStatus;
    private Long checkInId;
    private String taskType;
    private LocalDate taskDate;
    private String status;
    private Long assigneeId;
    private String assigneeName;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long v) { this.taskId = v; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long v) { this.roomId = v; }
    public String getRoomNo() { return roomNo; }
    public void setRoomNo(String v) { this.roomNo = v; }
    public String getCleanStatus() { return cleanStatus; }
    public void setCleanStatus(String v) { this.cleanStatus = v; }
    public Long getCheckInId() { return checkInId; }
    public void setCheckInId(Long v) { this.checkInId = v; }
    public String getTaskType() { return taskType; }
    public void setTaskType(String v) { this.taskType = v; }
    public LocalDate getTaskDate() { return taskDate; }
    public void setTaskDate(LocalDate v) { this.taskDate = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long v) { this.assigneeId = v; }
    public String getAssigneeName() { return assigneeName; }
    public void setAssigneeName(String v) { this.assigneeName = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime v) { this.completedAt = v; }
}
