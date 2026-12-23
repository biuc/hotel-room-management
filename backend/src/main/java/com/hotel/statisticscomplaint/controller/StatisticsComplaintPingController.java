package com.hotel.statisticscomplaint.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统计与投诉模块的探活接口，项目骨架阶段留下的。
 * 访问 ping 地址能返回就绪信息，说明后端服务和本模块都正常启动。
 * 正式业务接口在同包的正式 Controller 里，这个只用来确认服务活着。
 */
@RestController
@RequestMapping("/api/statistics-complaint")
public class StatisticsComplaintPingController {

    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("statistics-complaint 模块骨架就绪");
    }
}
