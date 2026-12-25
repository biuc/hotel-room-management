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
// 这一层是客房预定模块的接口层 负责接前端发来的请求
// 它自己不做业务判断 收到参数就转交给 ReservationService 处理
// 处理完再用 ApiResult 包成统一格式返回给前端
// RestController 表示方法返回值会直接转成 JSON 发出去
// RequestMapping 规定本模块所有接口地址都以 api reservation 开头
// 这样前端一看地址就知道这是预定模块的接口 不会和其他模块混
@RestController
@RequestMapping("/api/reservation")
public class ReservationController {

    // service 是业务层对象 后面每个接口都要靠它干活
    // final 表示这个引用赋值以后就不再换了
    private final ReservationService service;

    // 构造方法由 Spring 在启动时调用
    // Spring 会把现成的 ReservationService 传进来 不用自己 new
    public ReservationController(ReservationService service) {
        this.service = service;
    }

    // 这个接口是查某个时间段里每种房型还能预订几间
    // 前端选好到店和离店时间以后先调它 看看还有没有房
    // start 是计划到店时间 end 是计划离店时间 这两个都必填
    // DateTimeFormat 告诉 Spring 前端传来的时间字符串按标准日期时间格式解析
    // roomTypeId 是房型编号 可以不传 不传就把所有启用房型都查出来
    // 传了就只看这一种房型 方便前端按房型筛选
    // GetMapping 表示这是查询接口 参数跟在地址后面传
    // 返回的是每种房型的总数 已预订数 在住数和还能订的数量
    @GetMapping("/availability")
    public ApiResult<List<Availability>> availability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(required = false) Long roomTypeId) {
        return ApiResult.ok(service.listAvailability(start, end, roomTypeId));
    }

    // 这个接口是登记一条新预订 客人选好房型和时间以后点提交就走这里
    // PostMapping 表示这是提交数据的接口 数据放在请求体里面传
    // RequestBody 把请求体里的 JSON 转成 CreateRequest 对象
    // Valid 表示先按 DTO 上写的规则校验一遍
    // 比如顾客编号房型编号房间数和两个时间都不能为空 房间数还得是正数
    // 校验不过就直接返回中文错误 根本不会进到 Service 里面
    // 校验过了才交给 Service 去查顾客在不在 房间够不够
    // 登记成功返回这条预订的完整信息 前端可以直接拿去展示
    @PostMapping("/reservations")
    public ApiResult<Reservation> create(@Valid @RequestBody CreateRequest req) {
        return ApiResult.ok(service.create(req));
    }

    // 这个接口是取消一条已经登记的预订
    // 地址里的 reservationId 是预订单编号
    // PathVariable 把这个编号从地址里面取出来传给方法
    // 这里不用前端再传请求体 因为光靠编号就知道要取消哪一条
    // 能不能取消由 Service 判断 只有已预订状态才能取消
    // 取消成功没有具体数据要返回 所以返回空结果表示成功就行
    @PostMapping("/reservations/{reservationId}/cancel")
    public ApiResult<Void> cancel(@PathVariable Long reservationId) {
        service.cancel(reservationId);
        return ApiResult.ok(null);
    }

    // 这个接口是查预订列表 前端打开预订管理页面时调它
    // 下面五个参数全都可以不传 不传就是把预订都查出来
    // keyword 是关键词 可以按顾客名字搜 也可以按预订单编号搜
    // status 是预订状态 可以只看已预订或者已取消或者已过期的
    // customerId 是顾客编号 传了就只看这个顾客的预订
    // start 和 end 是查询的时间范围 用来筛和这段时间有重叠的预订
    // 这两个时间同样按标准日期时间格式解析
    // 具体怎么拼查询条件在 Mapper 的 SQL 里面 这里只负责把参数递过去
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
    // 这个接口是手工触发一次超时检查 上面那行原有注释已经说了用途
    // 正常情况不用人点 定时任务每 5 分钟会自动扫一次
    // 留这个接口主要是验收演示的时候方便
    // 不用干等定时任务 点一下就能立刻把超时未入住的预订清掉
    // 返回的数字是这一次一共过期了多少条预订
    @PostMapping("/expire-overdue")
    public ApiResult<Integer> expireOverdue() {
        return ApiResult.ok(service.expireOverdueNow());
    }
}
