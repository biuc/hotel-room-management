package com.hotel.reservation.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * reservation 模块骨架占位接口，业务接口在本包 controller 下继续添加。
 */
// 这个类是预定模块的探活接口 不是正式业务接口
// 它和正式接口用同一个地址前缀 api reservation
// 作用就是确认这个模块的接口已经挂上去了 后端能正常响应
// RestController 表示返回值直接转成 JSON 发给调用方
// 真正的预订业务都在 ReservationController 里面 不在这里
@RestController
@RequestMapping("/api/reservation")
public class ReservationPingController {

    // 这个接口不用传任何参数 直接访问就能调
    // 它不查数据库也不做业务判断 就回一句话表示模块就绪
    // 返回结果同样用 ApiResult 包成统一格式
    // 要是连这个接口都调不通 说明后端压根没起来或者模块没加载上
    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("reservation 模块骨架就绪");
    }
}
