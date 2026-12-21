package com.hotel.basicdata.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * basic-data 模块骨架占位接口，业务接口在本包 controller 下继续添加。
 */
@RestController
@RequestMapping("/api/basic-data")
public class BasicDataPingController {

    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("basic-data 模块骨架就绪");
    }
}
