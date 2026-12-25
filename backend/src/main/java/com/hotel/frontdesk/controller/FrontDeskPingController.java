package com.hotel.frontdesk.controller;

import com.hotel.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * front-desk 模块骨架占位接口，业务接口在本包 controller 下继续添加。
 */
// 这个类是前台模块最开始留下的探活接口
// 它不查数据库也不处理业务 就是用来确认模块有没有正常启动
// 前端或者测试调一下它 能通就说明前台模块的接口地址是活的
// 真正的入住退房等业务接口在 FrontDeskController 里面
@RestController
@RequestMapping("/api/front-desk")
public class FrontDeskPingController {

    // 这个接口就是探活用的 调通了就返回一句模块就绪
    // 返回值同样用 ApiResult 包一层 和其他接口格式保持一致
    // 它不需要传任何参数 直接访问就能拿到结果
    // 以后排查问题时可以先调它分清是服务没起还是业务出错
    @GetMapping("/ping")
    public ApiResult<String> ping() {
        return ApiResult.ok("front-desk 模块骨架就绪");
    }
}
