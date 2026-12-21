package com.hotel.pricingquery.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * pricing-query 模块骨架占位接口，业务接口在本包 controller 下继续添加。
 */
@RestController
@RequestMapping("/api/pricing-query")
public class PricingQueryPingController {

    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("pricing-query 模块骨架就绪");
    }
}
