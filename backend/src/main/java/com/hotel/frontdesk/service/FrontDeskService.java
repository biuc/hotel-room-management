package com.hotel.frontdesk.service;

import com.hotel.common.exception.BusinessException;
import com.hotel.frontdesk.dto.FrontDeskDtos.ChangeRoomRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.CheckInRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.ConsumptionRequest;
import com.hotel.frontdesk.dto.FrontDeskDtos.PaymentRequest;
import com.hotel.frontdesk.entity.FrontDeskEntities.Bill;
import com.hotel.frontdesk.entity.FrontDeskEntities.CheckIn;
import com.hotel.frontdesk.entity.FrontDeskEntities.Consumption;
import com.hotel.frontdesk.entity.FrontDeskEntities.Payment;
import com.hotel.frontdesk.entity.FrontDeskEntities.RoomUse;
import com.hotel.frontdesk.mapper.FrontDeskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

/**
 * 前台管理（邹文豪）：入住分房、押金/预收款、客房消费、换房、续住、退房结算。
 * 房费按晚计算：晚数 = 离房日期 - 入房日期，最少 1 晚；成交价入住时快照。
 */
@Service
public class FrontDeskService {

    private static final Set<String> PAYMENT_TYPES = Set.of("DEPOSIT", "PREPAY", "SETTLEMENT", "REFUND", "DEPOSIT_REFUND");
    private static final Set<String> PAY_METHODS = Set.of("CASH", "CARD", "WECHAT", "ALIPAY");

    private final FrontDeskMapper mapper;

    public FrontDeskService(FrontDeskMapper mapper) {
        this.mapper = mapper;
    }

    public List<CheckIn> list(String status, String keyword) {
        return mapper.listCheckIns(status, keyword);
    }

    @Transactional
    public CheckIn checkIn(CheckInRequest req) {
        LocalDateTime now = LocalDateTime.now();
        if (!req.expectedCheckOut().isAfter(now)) {
            throw new BusinessException("预计离店时间必须晚于当前时间");
        }
        String memberLevel = mapper.findCustomerMemberLevel(req.customerId());
        if (memberLevel == null) {
            throw new BusinessException(404, "顾客不存在");
        }
        if (req.reservationId() != null) {
            String status = mapper.findReservationStatus(req.reservationId());
            if (!"BOOKED".equals(status)) {
                throw new BusinessException("预订单状态不是已预订，不能办理入住");
            }
        }
        for (Long roomId : req.roomIds()) {
            requireAssignable(roomId);
        }
        CheckIn checkIn = new CheckIn();
        checkIn.setCustomerId(req.customerId());
        checkIn.setReservationId(req.reservationId());
        checkIn.setCheckInTime(now);
        checkIn.setExpectedCheckOut(req.expectedCheckOut());
        mapper.insertCheckIn(checkIn);
        if (req.reservationId() != null) {
            mapper.markReservationCheckedIn(req.reservationId());
        }
        if (req.guestCustomerIds() != null) {
            for (Long guestId : req.guestCustomerIds()) {
                if (mapper.countCustomer(guestId) == 0) {
                    throw new BusinessException(404, "同行住客不存在，顾客编号 " + guestId);
                }
                mapper.insertGuest(checkIn.getCheckInId(), guestId);
            }
        }
        for (Long roomId : req.roomIds()) {
            assignRoom(checkIn.getCheckInId(), roomId, memberLevel, now);
        }
        return mapper.findCheckIn(checkIn.getCheckInId());
    }

    @Transactional
    public Payment addPayment(Long checkInId, PaymentRequest req) {
        requireStaying(checkInId);
        if (!PAYMENT_TYPES.contains(req.paymentType()) || !PAY_METHODS.contains(req.payMethod())) {
            throw new BusinessException("款项类型或支付方式不合法");
        }
        Payment payment = new Payment();
        payment.setCheckInId(checkInId);
        payment.setPaymentType(req.paymentType());
        payment.setAmount(req.amount());
        payment.setPayMethod(req.payMethod());
        mapper.insertPayment(payment);
        return payment;
    }

    @Transactional
    public Consumption addConsumption(Long checkInId, ConsumptionRequest req) {
        requireStaying(checkInId);
        BigDecimal price = mapper.findGoodsPrice(req.goodsId());
        if (price == null) {
            throw new BusinessException(404, "商品不存在或已停售");
        }
        if (mapper.decreaseGoodsStock(req.goodsId(), req.quantity()) == 0) {
            throw new BusinessException(409, "商品库存不足");
        }
        Consumption consumption = new Consumption();
        consumption.setCheckInId(checkInId);
        consumption.setGoodsId(req.goodsId());
        consumption.setQuantity(req.quantity());
        consumption.setUnitPrice(price);
        consumption.setAmount(price.multiply(BigDecimal.valueOf(req.quantity())));
        mapper.insertConsumption(consumption);
        return consumption;
    }

    @Transactional
    public void changeRoom(Long checkInId, ChangeRoomRequest req) {
        CheckIn checkIn = requireStaying(checkInId);
        RoomUse active = mapper.findActiveRoomUse(checkInId, req.fromRoomId());
        if (active == null) {
            throw new BusinessException("原房间不在该入住单的在住用房中");
        }
        requireAssignable(req.toRoomId());
        LocalDateTime now = LocalDateTime.now();
        endRoomUse(active, now);
        releaseRoom(req.fromRoomId(), checkInId, now);
        String memberLevel = mapper.findCustomerMemberLevel(checkIn.getCustomerId());
        assignRoom(checkInId, req.toRoomId(), memberLevel, now);
    }

    public void extend(Long checkInId, LocalDateTime expectedCheckOut) {
        CheckIn checkIn = requireStaying(checkInId);
        if (!expectedCheckOut.isAfter(checkIn.getExpectedCheckOut())) {
            throw new BusinessException("续住的预计离店时间必须晚于原预计离店时间");
        }
        mapper.extendCheckIn(checkInId, expectedCheckOut);
    }

    public Bill bill(Long checkInId) {
        if (mapper.findCheckIn(checkInId) == null) {
            throw new BusinessException(404, "入住单不存在");
        }
        return buildBill(checkInId, LocalDateTime.now());
    }

    @Transactional
    public Bill checkout(Long checkInId, String payMethod) {
        requireStaying(checkInId);
        if (!PAY_METHODS.contains(payMethod)) {
            throw new BusinessException("支付方式不合法");
        }
        LocalDateTime now = LocalDateTime.now();
        for (RoomUse roomUse : mapper.listRoomUses(checkInId)) {
            if (roomUse.getEndTime() == null) {
                endRoomUse(roomUse, now);
                releaseRoom(roomUse.getRoomId(), checkInId, now);
            }
        }
        Bill bill = buildBill(checkInId, now);
        // 结算按应收全额记一笔 SETTLEMENT，营收统计读到的才是完整房费与消费；
        // 押金与预收款是暂收款，退房时整笔退回并记 DEPOSIT_REFUND，不冲减营收。
        // 两笔相抵后客人实际补交或退回的现金仍等于原差额，账单余额归零。
        BigDecimal held = BigDecimal.ZERO;
        for (Payment payment : bill.payments()) {
            if ("DEPOSIT".equals(payment.getPaymentType())
                    || "PREPAY".equals(payment.getPaymentType())) {
                held = held.add(payment.getAmount());
            } else if ("DEPOSIT_REFUND".equals(payment.getPaymentType())) {
                held = held.subtract(payment.getAmount());
            }
        }
        if (bill.receivable().signum() > 0) {
            insertSettlement(checkInId, "SETTLEMENT", bill.receivable(), payMethod);
        }
        if (held.signum() > 0) {
            insertSettlement(checkInId, "DEPOSIT_REFUND", held, payMethod);
        }
        mapper.checkout(checkInId, now, bill.receivable());
        return buildBill(checkInId, now);
    }

    // ---- 内部 ----

    private void assignRoom(Long checkInId, Long roomId, String memberLevel, LocalDateTime now) {
        Long roomTypeId = mapper.findRoomTypeId(roomId);
        BigDecimal price = mapper.findNightlyPrice(roomTypeId, memberLevel, now.toLocalDate());
        RoomUse roomUse = new RoomUse();
        roomUse.setCheckInId(checkInId);
        roomUse.setRoomId(roomId);
        roomUse.setStartTime(now);
        roomUse.setNightlyPrice(price);
        mapper.insertRoomUse(roomUse);
    }

    private void requireAssignable(Long roomId) {
        if (mapper.countAssignableRoom(roomId) == 0) {
            throw new BusinessException(409, "客房不可分配（停用、脏房或已被占用），房间编号 " + roomId);
        }
    }

    private CheckIn requireStaying(Long checkInId) {
        CheckIn checkIn = mapper.findCheckIn(checkInId);
        if (checkIn == null) {
            throw new BusinessException(404, "入住单不存在");
        }
        if (!"STAYING".equals(checkIn.getStatus())) {
            throw new BusinessException("入住单不是在住状态");
        }
        return checkIn;
    }

    private void endRoomUse(RoomUse roomUse, LocalDateTime endTime) {
        long nights = Math.max(1,
                ChronoUnit.DAYS.between(roomUse.getStartTime().toLocalDate(), endTime.toLocalDate()));
        BigDecimal fee = roomUse.getNightlyPrice().multiply(BigDecimal.valueOf(nights));
        mapper.endRoomUse(roomUse.getRoomUseId(), endTime, fee);
        roomUse.setEndTime(endTime);
        roomUse.setRoomFee(fee);
    }

    /** 房间释放后置脏房并生成退房检查+清洁任务（房务模块处理）。 */
    private void releaseRoom(Long roomId, Long checkInId, LocalDateTime now) {
        mapper.markRoomDirty(roomId);
        LocalDate today = now.toLocalDate();
        mapper.insertHousekeepingTask(roomId, checkInId, "CHECK", today);
        mapper.insertHousekeepingTask(roomId, checkInId, "CLEAN", today);
    }

    private void insertSettlement(Long checkInId, String type, BigDecimal amount, String payMethod) {
        Payment payment = new Payment();
        payment.setCheckInId(checkInId);
        payment.setPaymentType(type);
        payment.setAmount(amount);
        payment.setPayMethod(payMethod);
        mapper.insertPayment(payment);
    }

    private Bill buildBill(Long checkInId, LocalDateTime now) {
        List<RoomUse> roomUses = mapper.listRoomUses(checkInId);
        BigDecimal roomFeeTotal = BigDecimal.ZERO;
        for (RoomUse roomUse : roomUses) {
            if (roomUse.getRoomFee() != null) {
                roomFeeTotal = roomFeeTotal.add(roomUse.getRoomFee());
            } else {
                long nights = Math.max(1, ChronoUnit.DAYS.between(
                        roomUse.getStartTime().toLocalDate(), now.toLocalDate()));
                roomFeeTotal = roomFeeTotal.add(
                        roomUse.getNightlyPrice().multiply(BigDecimal.valueOf(nights)));
            }
        }
        List<Consumption> consumptions = mapper.listConsumptions(checkInId);
        BigDecimal consumptionTotal = consumptions.stream()
                .map(Consumption::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Payment> payments = mapper.listPayments(checkInId);
        BigDecimal paidTotal = BigDecimal.ZERO;
        for (Payment payment : payments) {
            paidTotal = "REFUND".equals(payment.getPaymentType())
                    || "DEPOSIT_REFUND".equals(payment.getPaymentType())
                    ? paidTotal.subtract(payment.getAmount())
                    : paidTotal.add(payment.getAmount());
        }
        BigDecimal receivable = roomFeeTotal.add(consumptionTotal);
        return new Bill(checkInId, roomFeeTotal, consumptionTotal, receivable,
                paidTotal, receivable.subtract(paidTotal), roomUses, consumptions, payments);
    }
}
