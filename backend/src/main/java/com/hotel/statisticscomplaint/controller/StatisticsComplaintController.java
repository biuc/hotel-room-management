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

/**
 * 统计与投诉接口层（詹天润）。
 * Controller 只负责三件事：接收前端请求、把参数交给 Service、把结果包装成统一格式返回。
 * 真正的业务判断不在这里做，在 StatisticsComplaintService 里。
 * RestController 表示这个类的返回值直接转成 JSON 发给前端。
 * RequestMapping 规定本模块所有接口的地址都以 /api/statistics-complaint 开头。
 */
@RestController
@RequestMapping("/api/statistics-complaint")
public class StatisticsComplaintController {

    // Service 是业务层，Controller 拿到请求后都转交给它处理。
    // final 表示这个引用赋值后不再更换，Spring 启动时通过构造方法把它传进来。
    private final StatisticsComplaintService service;

    public StatisticsComplaintController(StatisticsComplaintService service) {
        this.service = service;
    }

    /**
     * 房态查询接口，前端打开统计与投诉页面时先调它。
     * 五个参数都不是必填：keyword 按房号搜，roomTypeId 按房型筛，
     * cleanStatus 按净房脏房筛，status 按启用停用筛，
     * availableOnly 为 true 时只返回当前可入住的空房。
     * GetMapping 表示这是查询接口，参数跟在地址后面传。
     */
    @GetMapping("/room-statuses")
    public ApiResult<List<RoomStatus>> roomStatuses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long roomTypeId,
            @RequestParam(required = false) String cleanStatus,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean availableOnly) {
        return ApiResult.ok(service.roomStatuses(keyword, roomTypeId, cleanStatus, status, availableOnly));
    }

    /**
     * 按时间段查可入住空房接口。
     * start 和 end 是打算入住的起止时间，必填；
     * DateTimeFormat 告诉 Spring 前端传来的时间字符串按什么格式解析。
     * roomTypeId 可选，传了就只看这种房型。
     */
    @GetMapping("/available-rooms")
    public ApiResult<List<RoomStatus>> availableRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(required = false) Long roomTypeId) {
        return ApiResult.ok(service.availableRooms(start, end, roomTypeId));
    }

    /** 查某年某月的营业额，年和月都必填。 */
    @GetMapping("/revenue/monthly")
    public ApiResult<Revenue> monthlyRevenue(@RequestParam int year, @RequestParam int month) {
        return ApiResult.ok(service.monthlyRevenue(year, month));
    }

    /** 查某一整年的营业额。 */
    @GetMapping("/revenue/yearly")
    public ApiResult<Revenue> yearlyRevenue(@RequestParam int year) {
        return ApiResult.ok(service.yearlyRevenue(year));
    }

    /** 查某一年 12 个月各自的营业额，页面上点统计后那张月表就是它返回的。 */
    @GetMapping("/revenue/months-of-year")
    public ApiResult<List<Revenue>> monthsOfYear(@RequestParam int year) {
        return ApiResult.ok(service.monthlyRevenueOfYear(year));
    }

    /**
     * 投诉列表查询接口。
     * status 可按待处理、处理中、已完成筛选，keyword 按投诉内容或客人搜，都可不传。
     */
    @GetMapping("/complaints")
    public ApiResult<List<Complaint>> listComplaints(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listComplaints(status, keyword));
    }

    /**
     * 登记投诉接口。
     * PostMapping 表示这是提交数据的接口，投诉内容放在请求体里传。
     * RequestBody 把请求体里的 JSON 转成 ComplaintRequest 对象，
     * Valid 表示先按 DTO 上写的规则校验，校验不过直接返回中文错误，不进 Service。
     */
    @PostMapping("/complaints")
    public ApiResult<Complaint> createComplaint(@Valid @RequestBody ComplaintRequest req) {
        return ApiResult.ok(service.createComplaint(req));
    }

    /**
     * 处理投诉接口，受理和完成处理都走这一个接口，靠请求体里的状态区分。
     * 地址里的 complaintId 是投诉编号，PathVariable 把它从地址里取出来。
     */
    @PostMapping("/complaints/{complaintId}/handle")
    public ApiResult<Complaint> handleComplaint(@PathVariable Long complaintId,
                                                @Valid @RequestBody HandleRequest req) {
        return ApiResult.ok(service.handleComplaint(complaintId, req));
    }
}
