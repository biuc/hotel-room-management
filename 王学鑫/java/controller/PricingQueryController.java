package com.hotel.pricingquery.controller;

import com.hotel.common.ApiResult;
import com.hotel.pricingquery.dto.PricingQueryDtos.PriceRuleRequest;
import com.hotel.pricingquery.entity.PricingQueryEntities.Occupancy;
import com.hotel.pricingquery.entity.PricingQueryEntities.PriceRule;
import com.hotel.pricingquery.entity.PricingQueryEntities.Quote;
import com.hotel.pricingquery.entity.PricingQueryEntities.StayHistory;
import com.hotel.pricingquery.service.PricingQueryService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 房价与查询接口层（王学鑫）。
 * Controller 只负责接收前端请求、转交 Service、把结果包装成统一格式返回，
 * 业务判断在 PricingQueryService 里，查数据库在 Mapper 层。
 * 本模块接口地址都以 /api/pricing-query 开头，返回值直接转 JSON。
 */
@RestController
@RequestMapping("/api/pricing-query")
public class PricingQueryController {

    // 业务层引用，Spring 启动时通过构造方法注入，final 表示不再更换。
    private final PricingQueryService service;

    public PricingQueryController(PricingQueryService service) {
        this.service = service;
    }

    /** 房价规则列表接口，roomTypeId 可选，传了只看这种房型的规则。 */
    @GetMapping("/price-rules")
    public ApiResult<List<PriceRule>> listRules(@RequestParam(required = false) Long roomTypeId) {
        return ApiResult.ok(service.listRules(roomTypeId));
    }

    /**
     * 新增房价规则接口，规则内容放在请求体里传。
     * Valid 表示先按 DTO 规则校验，校验不过直接返回中文错误。
     */
    @PostMapping("/price-rules")
    public ApiResult<PriceRule> createRule(@Valid @RequestBody PriceRuleRequest req) {
        return ApiResult.ok(service.createRule(req));
    }

    /**
     * 修改房价规则接口，PutMapping 表示整体更新一条已有记录，
     * 地址里的 ruleId 指明改哪一条，新内容放在请求体里。
     */
    @PutMapping("/price-rules/{ruleId}")
    public ApiResult<Void> updateRule(@PathVariable Long ruleId,
                                      @Valid @RequestBody PriceRuleRequest req) {
        service.updateRule(ruleId, req);
        return ApiResult.ok(null);
    }

    /** 删除房价规则接口，DeleteMapping 表示删除，地址里带要删的规则编号。 */
    @DeleteMapping("/price-rules/{ruleId}")
    public ApiResult<Void> deleteRule(@PathVariable Long ruleId) {
        service.deleteRule(ruleId);
        return ApiResult.ok(null);
    }

    /**
     * 报价接口：给房型、日期和会员等级，返回那天这个等级住一晚多少钱。
     * memberLevel 可不传，不传按普通会员算。
     * 返回里还带价格来源，能看出这个价是专属规则、时段规则还是基础房价。
     */
    @GetMapping("/quote")
    public ApiResult<Quote> quote(
            @RequestParam Long roomTypeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String memberLevel) {
        return ApiResult.ok(service.quote(roomTypeId, date, memberLevel));
    }

    /**
     * 入住历史查询接口，在住和已退房的都查。
     * keyword 按客人名字或手机号搜，customerId 指定某个顾客，
     * start 和 end 限定入住时间范围，四个参数都可不传。
     */
    @GetMapping("/stay-history")
    public ApiResult<List<StayHistory>> stayHistory(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        return ApiResult.ok(service.stayHistory(keyword, customerId, start, end));
    }

    /** 在店客人查询接口，只返回还没退房的客人，keyword 可选。 */
    @GetMapping("/current-guests")
    public ApiResult<List<StayHistory>> currentGuests(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.currentGuests(keyword));
    }

    /** 入住率统计接口，start 和 end 是统计的起止日期，都必填。 */
    @GetMapping("/occupancy")
    public ApiResult<Occupancy> occupancy(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ApiResult.ok(service.occupancy(start, end));
    }
}
