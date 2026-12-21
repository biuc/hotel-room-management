package com.hotel.statisticscomplaint.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * statistics-complaint 模块骨架占位接口，业务接口在本包 controller 下继续添加。
 */
@RestController
@RequestMapping("/api/statistics-complaint")
public class StatisticsComplaintPingController {

    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("statistics-complaint 模块骨架就绪");
    }
}
