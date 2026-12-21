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

/** 房价与查询接口（王学鑫）。 */
@RestController
@RequestMapping("/api/pricing-query")
public class PricingQueryController {

    private final PricingQueryService service;

    public PricingQueryController(PricingQueryService service) {
        this.service = service;
    }

    @GetMapping("/price-rules")
    public ApiResult<List<PriceRule>> listRules(@RequestParam(required = false) Long roomTypeId) {
        return ApiResult.ok(service.listRules(roomTypeId));
    }

    @PostMapping("/price-rules")
    public ApiResult<PriceRule> createRule(@Valid @RequestBody PriceRuleRequest req) {
        return ApiResult.ok(service.createRule(req));
    }

    @PutMapping("/price-rules/{ruleId}")
    public ApiResult<Void> updateRule(@PathVariable Long ruleId,
                                      @Valid @RequestBody PriceRuleRequest req) {
        service.updateRule(ruleId, req);
        return ApiResult.ok(null);
    }

    @DeleteMapping("/price-rules/{ruleId}")
    public ApiResult<Void> deleteRule(@PathVariable Long ruleId) {
        service.deleteRule(ruleId);
        return ApiResult.ok(null);
    }

    @GetMapping("/quote")
    public ApiResult<Quote> quote(
            @RequestParam Long roomTypeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String memberLevel) {
        return ApiResult.ok(service.quote(roomTypeId, date, memberLevel));
    }

    @GetMapping("/stay-history")
    public ApiResult<List<StayHistory>> stayHistory(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        return ApiResult.ok(service.stayHistory(keyword, customerId, start, end));
    }

    @GetMapping("/current-guests")
    public ApiResult<List<StayHistory>> currentGuests(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.currentGuests(keyword));
    }

    @GetMapping("/occupancy")
    public ApiResult<Occupancy> occupancy(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ApiResult.ok(service.occupancy(start, end));
    }
}
