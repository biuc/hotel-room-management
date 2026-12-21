package com.hotel.statisticscomplaint.controller;

import com.hotel.common.ApiResult;
import com.hotel.statisticscomplaint.dto.StatisticsComplaintDtos.ComplaintRequest;
import com.hotel.statisticscomplaint.dto.StatisticsComplaintDtos.HandleRequest;
import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.Complaint;
import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.Revenue;
import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.RoomStatus;
import com.hotel.statisticscomplaint.service.StatisticsComplaintService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/** 统计与投诉接口（詹天润）。 */
@RestController
@RequestMapping("/api/statistics-complaint")
public class StatisticsComplaintController {

    private final StatisticsComplaintService service;

    public StatisticsComplaintController(StatisticsComplaintService service) {
        this.service = service;
    }

    @GetMapping("/room-statuses")
    public ApiResult<List<RoomStatus>> roomStatuses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long roomTypeId,
            @RequestParam(required = false) String cleanStatus,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean availableOnly) {
        return ApiResult.ok(service.roomStatuses(keyword, roomTypeId, cleanStatus, status, availableOnly));
    }

    @GetMapping("/available-rooms")
    public ApiResult<List<RoomStatus>> availableRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(required = false) Long roomTypeId) {
        return ApiResult.ok(service.availableRooms(start, end, roomTypeId));
    }

    @GetMapping("/revenue/monthly")
    public ApiResult<Revenue> monthlyRevenue(@RequestParam int year, @RequestParam int month) {
        return ApiResult.ok(service.monthlyRevenue(year, month));
    }

    @GetMapping("/revenue/yearly")
    public ApiResult<Revenue> yearlyRevenue(@RequestParam int year) {
        return ApiResult.ok(service.yearlyRevenue(year));
    }

    @GetMapping("/revenue/months-of-year")
    public ApiResult<List<Revenue>> monthsOfYear(@RequestParam int year) {
        return ApiResult.ok(service.monthlyRevenueOfYear(year));
    }

    @GetMapping("/complaints")
    public ApiResult<List<Complaint>> listComplaints(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listComplaints(status, keyword));
    }

    @PostMapping("/complaints")
    public ApiResult<Complaint> createComplaint(@Valid @RequestBody ComplaintRequest req) {
        return ApiResult.ok(service.createComplaint(req));
    }

    @PostMapping("/complaints/{complaintId}/handle")
    public ApiResult<Complaint> handleComplaint(@PathVariable Long complaintId,
                                                @Valid @RequestBody HandleRequest req) {
        return ApiResult.ok(service.handleComplaint(complaintId, req));
    }
}
