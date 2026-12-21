package com.hotel.reservation.service;

import com.hotel.common.exception.BusinessException;
import com.hotel.reservation.dto.ReservationDtos.CreateRequest;
import com.hotel.reservation.entity.Availability;
import com.hotel.reservation.entity.Reservation;
import com.hotel.reservation.mapper.ReservationMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 客房预定（程浩然）：可预订查询、登记、取消、超时自动取消、预订查询。
 * 预订按房型锁定数量不锁房号；保留截止时间为计划到店后 2 小时。
 */
@Service
public class ReservationService {

    private final ReservationMapper mapper;

    public ReservationService(ReservationMapper mapper) {
        this.mapper = mapper;
    }

    public List<Availability> listAvailability(LocalDateTime start, LocalDateTime end, Long roomTypeId) {
        requireValidRange(start, end);
        return mapper.listAvailability(start, end, roomTypeId);
    }

    @Transactional
    public Reservation create(CreateRequest req) {
        requireValidRange(req.plannedCheckIn(), req.plannedCheckOut());
        if (mapper.countCustomer(req.customerId()) == 0) {
            throw new BusinessException(404, "顾客不存在");
        }
        Availability availability = mapper.findAvailability(
                req.plannedCheckIn(), req.plannedCheckOut(), req.roomTypeId());
        if (availability == null) {
            throw new BusinessException(404, "房型不存在或已停用");
        }
        if (availability.getAvailableRooms() < req.roomCount()) {
            throw new BusinessException(409, "该时段可预订房间不足，剩余 "
                    + Math.max(availability.getAvailableRooms(), 0) + " 间");
        }
        Reservation reservation = new Reservation();
        reservation.setCustomerId(req.customerId());
        reservation.setRoomTypeId(req.roomTypeId());
        reservation.setRoomCount(req.roomCount());
        reservation.setPlannedCheckIn(req.plannedCheckIn());
        reservation.setPlannedCheckOut(req.plannedCheckOut());
        reservation.setHoldDeadline(req.plannedCheckIn().plusHours(2));
        mapper.insert(reservation);
        return mapper.findById(reservation.getReservationId());
    }

    public void cancel(Long reservationId) {
        Reservation reservation = mapper.findById(reservationId);
        if (reservation == null) {
            throw new BusinessException(404, "预订单不存在");
        }
        if (!"BOOKED".equals(reservation.getStatus())) {
            throw new BusinessException("只有已预订状态可以取消，当前状态：" + reservation.getStatus());
        }
        mapper.cancel(reservationId);
    }

    public List<Reservation> list(String keyword, String status, Long customerId,
                                  LocalDateTime start, LocalDateTime end) {
        return mapper.listReservations(keyword, status, customerId, start, end);
    }

    /** 每 5 分钟扫描一次，超时未入住的预订自动取消并释放资源；重复执行无副作用。 */
    @Scheduled(fixedRate = 300_000)
    public void expireOverdueScheduled() {
        mapper.expireOverdue(LocalDateTime.now());
    }

    public int expireOverdueNow() {
        return mapper.expireOverdue(LocalDateTime.now());
    }

    private void requireValidRange(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BusinessException("离店时间必须晚于到店时间");
        }
    }
}
