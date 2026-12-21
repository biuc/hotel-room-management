package com.hotel.reservation.controller;

import com.hotel.common.ApiResult;
import com.hotel.reservation.dto.ReservationDtos.CreateRequest;
import com.hotel.reservation.entity.Availability;
import com.hotel.reservation.entity.Reservation;
import com.hotel.reservation.service.ReservationService;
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

/** 客房预定接口（程浩然）。 */
@RestController
@RequestMapping("/api/reservation")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @GetMapping("/availability")
    public ApiResult<List<Availability>> availability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(required = false) Long roomTypeId) {
        return ApiResult.ok(service.listAvailability(start, end, roomTypeId));
    }

    @PostMapping("/reservations")
    public ApiResult<Reservation> create(@Valid @RequestBody CreateRequest req) {
        return ApiResult.ok(service.create(req));
    }

    @PostMapping("/reservations/{reservationId}/cancel")
    public ApiResult<Void> cancel(@PathVariable Long reservationId) {
        service.cancel(reservationId);
        return ApiResult.ok(null);
    }

    @GetMapping("/reservations")
    public ApiResult<List<Reservation>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        return ApiResult.ok(service.list(keyword, status, customerId, start, end));
    }

    /** 手工触发一次超时检查，便于验收演示；定时任务每 5 分钟也会自动执行。 */
    @PostMapping("/expire-overdue")
    public ApiResult<Integer> expireOverdue() {
        return ApiResult.ok(service.expireOverdueNow());
    }
}
