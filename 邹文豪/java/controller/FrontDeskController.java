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
@RestController
@RequestMapping("/api/front-desk")
public class FrontDeskController {

    private final FrontDeskService service;

    public FrontDeskController(FrontDeskService service) {
        this.service = service;
    }

    @GetMapping("/check-ins")
    public ApiResult<List<CheckIn>> list(@RequestParam(required = false) String status,
                                         @RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.list(status, keyword));
    }

    @PostMapping("/check-ins")
    public ApiResult<CheckIn> checkIn(@Valid @RequestBody CheckInRequest req) {
        return ApiResult.ok(service.checkIn(req));
    }

    @PostMapping("/check-ins/{checkInId}/payments")
    public ApiResult<Payment> addPayment(@PathVariable Long checkInId,
                                         @Valid @RequestBody PaymentRequest req) {
        return ApiResult.ok(service.addPayment(checkInId, req));
    }

    @PostMapping("/check-ins/{checkInId}/consumptions")
    public ApiResult<Consumption> addConsumption(@PathVariable Long checkInId,
                                                 @Valid @RequestBody ConsumptionRequest req) {
        return ApiResult.ok(service.addConsumption(checkInId, req));
    }

    @PostMapping("/check-ins/{checkInId}/change-room")
    public ApiResult<Void> changeRoom(@PathVariable Long checkInId,
                                      @Valid @RequestBody ChangeRoomRequest req) {
        service.changeRoom(checkInId, req);
        return ApiResult.ok(null);
    }

    @PostMapping("/check-ins/{checkInId}/extend")
    public ApiResult<Void> extend(@PathVariable Long checkInId,
                                  @Valid @RequestBody ExtendRequest req) {
        service.extend(checkInId, req.expectedCheckOut());
        return ApiResult.ok(null);
    }

    @GetMapping("/check-ins/{checkInId}/bill")
    public ApiResult<Bill> bill(@PathVariable Long checkInId) {
        return ApiResult.ok(service.bill(checkInId));
    }

    @PostMapping("/check-ins/{checkInId}/checkout")
    public ApiResult<Bill> checkout(@PathVariable Long checkInId,
                                    @Valid @RequestBody CheckoutRequest req) {
        return ApiResult.ok(service.checkout(checkInId, req.payMethod()));
    }
}
