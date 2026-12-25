package com.hotel.frontdesk.controller;

import com.hotel.common.ApiResult;
import com.hotel.frontdesk.dto.FrontDeskDtos.ChangeRoomRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.CheckInRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.CheckoutRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.ConsumptionRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.ExtendRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.PaymentRequest;
import com.hotel.frontdesk.entity.FrontDeskEntities.Bill;
import com.hotel.frontdesk.entity.FrontDeskEntities.CheckIn;
import com.hotel.frontdesk.entity.FrontDeskEntities.Consumption;
import com.hotel.frontdesk.entity.FrontDeskEntities.Payment;
import com.hotel.frontdesk.service.FrontDeskService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 前台管理接口（邹文豪）。 */
// 这个类是前台模块的接口层 只负责接前端请求和返回结果
// 真正的业务判断不在这里做 全部交给 FrontDeskService 去处理
// RestController 表示方法返回值会直接转成 JSON 发给前端
// RequestMapping 规定本模块接口地址都以 api front desk 开头
// 每个接口最后都用 ApiResult 包一层 这样前端拿到的格式是统一的
@RestController
@RequestMapping("/api/front-desk")
public class FrontDeskController {

    // service 是业务层对象 前台的入住退房等活都靠它干
    // final 表示这个引用赋值以后就不再换了
    private final FrontDeskService service;

    // 构造方法由 Spring 在启动时调用 把业务层对象传进来
    // 这样写不用自己 new 对象 也方便后面替换和测试
    public FrontDeskController(FrontDeskService service) {
        this.service = service;
    }

    // 这个接口是查入住单列表 前台页面一打开先调它
    // status 可以按在住或者已退房来筛 不传就是都查
    // keyword 可以按客人名字搜 也可以按入住单编号搜
    // GetMapping 表示这是查询接口 参数跟在地址后面传
    @GetMapping("/check-ins")
    public ApiResult<List<CheckIn>> list(@RequestParam(required = false) String status,
                                         @RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.list(status, keyword));
    }

    // 这个接口是办理入住 前台给客人开房时调它
    // 请求体里带顾客编号 房间编号列表和预计离店时间等信息
    // Valid 表示先按请求对象上写的规则校验 校验不过就不进业务层
    // 校验通过以后交给业务层去查房分房并生成入住单
    @PostMapping("/check-ins")
    public ApiResult<CheckIn> checkIn(@Valid @RequestBody CheckInRequest req) {
        return ApiResult.ok(service.checkIn(req));
    }

    // 这个接口是给某张入住单登记一笔收款
    // 地址里的 checkInId 是入住单编号 PathVariable 把它从地址里取出来
    // 请求体里带款项类型 金额和支付方式 比如押金或者预收款
    // 这里只负责转交 合不合法能不能收由业务层判断
    @PostMapping("/check-ins/{checkInId}/payments")
    public ApiResult<Payment> addPayment(@PathVariable Long checkInId,
                                         @Valid @RequestBody PaymentRequest req) {
        return ApiResult.ok(service.addPayment(checkInId, req));
    }

    // 这个接口是给某张入住单登记一笔客房消费
    // 地址里的编号说明这笔消费记到哪张入住单上
    // 请求体里带商品编号和数量 价格由业务层去查不能让前端乱填
    // 登记成功以后这笔消费会算进最后的账单里面
    @PostMapping("/check-ins/{checkInId}/consumptions")
    public ApiResult<Consumption> addConsumption(@PathVariable Long checkInId,
                                                 @Valid @RequestBody ConsumptionRequest req) {
        return ApiResult.ok(service.addConsumption(checkInId, req));
    }

    // 这个接口是换房 客人住着住着想换一间房时调它
    // 请求体里带原来住的房间和想换过去的房间
    // 换房没有要返回的数据 所以成功以后返回一个空的成功结果
    // 原房间怎么结算新房间怎么计价都由业务层处理
    @PostMapping("/check-ins/{checkInId}/change-room")
    public ApiResult<Void> changeRoom(@PathVariable Long checkInId,
                                      @Valid @RequestBody ChangeRoomRequest req) {
        service.changeRoom(checkInId, req);
        return ApiResult.ok(null);
    }

    // 这个接口是续住 把预计离店时间往后延
    // 请求体里带新的预计离店时间 这里把它取出来交给业务层
    // 新时间必须比原时间晚 这个判断在业务层做
    @PostMapping("/check-ins/{checkInId}/extend")
    public ApiResult<Void> extend(@PathVariable Long checkInId,
                                  @Valid @RequestBody ExtendRequest req) {
        service.extend(checkInId, req.expectedCheckOut());
        return ApiResult.ok(null);
    }

    // 这个接口是查某张入住单当前账单
    // 账单里有房费合计 消费合计 应收总额和已经付了多少
    // 退房之前先看一眼账单就靠它 住着的时候也能随时查
    @GetMapping("/check-ins/{checkInId}/bill")
    public ApiResult<Bill> bill(@PathVariable Long checkInId) {
        return ApiResult.ok(service.bill(checkInId));
    }

    // 这个接口是退房结算 客人离店时调它
    // 请求体里带结算用的支付方式 比如现金或者微信
    // 业务层会把应收全额记成 SETTLEMENT 这一笔算营收
    // 押金和预收款会全额记成 DEPOSIT_REFUND 退回去不冲减营收
    // 返回的是结算完成以后的最终账单
    @PostMapping("/check-ins/{checkInId}/checkout")
    public ApiResult<Bill> checkout(@PathVariable Long checkInId,
                                    @Valid @RequestBody CheckoutRequest req) {
        return ApiResult.ok(service.checkout(checkInId, req.payMethod()));
    }
}
