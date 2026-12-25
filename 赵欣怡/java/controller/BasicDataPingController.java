package com.hotel.basicdata.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * basic-data 模块骨架占位接口，业务接口在本包 controller 下继续添加。
 */
// 这个类是模块刚搭骨架时留下的探活接口
// 它不查数据库也不处理任何业务数据
// 留着它是为了随时能确认基础数据模块的接口是不是通的
@RestController
@RequestMapping("/api/basic-data")
public class BasicDataPingController {

    // 访问这个地址只要能拿到就绪的回复
    // 就说明后端服务起来了而且这个模块的路由是通的
    // 排查前端连不上后端时可以先拿它试一下
    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("basic-data 模块骨架就绪");
    }
}
