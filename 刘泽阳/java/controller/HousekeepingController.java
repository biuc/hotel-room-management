package com.hotel.housekeeping.controller;

import com.hotel.common.ApiResult;
import com.hotel.housekeeping.dto.HousekeepingDtos.AssignRequest;
import com.hotel.housekeeping.dto.HousekeepingDtos.CreateRequest;
import com.hotel.housekeeping.entity.HousekeepingTask;
import com.hotel.housekeeping.service.HousekeepingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** 房间处理接口（刘泽阳）。 */
@RestController
@RequestMapping("/api/housekeeping")
public class HousekeepingController {

    private final HousekeepingService service;

    public HousekeepingController(HousekeepingService service) {
        this.service = service;
    }

    @GetMapping("/tasks")
    public ApiResult<List<HousekeepingTask>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate taskDate,
            @RequestParam(required = false) Long assigneeId) {
        return ApiResult.ok(service.list(status, taskType, taskDate, assigneeId));
    }

    @PostMapping("/tasks")
    public ApiResult<HousekeepingTask> create(@Valid @RequestBody CreateRequest req) {
        return ApiResult.ok(service.create(req));
    }

    @PostMapping("/tasks/{taskId}/assign")
    public ApiResult<Void> assign(@PathVariable Long taskId, @Valid @RequestBody AssignRequest req) {
        service.assign(taskId, req.assigneeId());
        return ApiResult.ok(null);
    }

    @PostMapping("/tasks/{taskId}/start")
    public ApiResult<Void> start(@PathVariable Long taskId) {
        service.start(taskId);
        return ApiResult.ok(null);
    }

    @PostMapping("/tasks/{taskId}/complete")
    public ApiResult<Void> complete(@PathVariable Long taskId) {
        service.complete(taskId);
        return ApiResult.ok(null);
    }

    /** 手工触发每日清洁任务生成，便于验收演示；定时任务每日 10:00 自动执行。 */
    @PostMapping("/daily-clean/generate")
    public ApiResult<Integer> generateDailyClean() {
        return ApiResult.ok(service.generateDailyClean());
    }
}
