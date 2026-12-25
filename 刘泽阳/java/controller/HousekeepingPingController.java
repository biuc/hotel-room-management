package com.hotel.housekeeping.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * housekeeping 模块骨架占位接口，业务接口在本包 controller 下继续添加。
 */
// 这个类只是一个探活用的小接口 没有真正的房务业务
// 作用是确认房务模块的代码已经加载起来而且能正常响应请求
// 真正的任务查询和处理都在 HousekeepingController 里面
// RestController 表示返回值会直接转成 JSON 发给前端
// 接口地址前缀和房务业务接口保持一致 都归在房务模块下面
@RestController
@RequestMapping("/api/housekeeping")
public class HousekeepingPingController {

    // 探活接口 访问它能拿到一句就绪提示就说明模块通了
    // GetMapping 表示这是查询接口 不需要传任何参数
    // 返回值同样包装成统一格式 和别的接口保持一致
    // 如果这个接口都调不通 说明后端根本没起来或者模块没加载
    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("housekeeping 模块骨架就绪");
    }
}
