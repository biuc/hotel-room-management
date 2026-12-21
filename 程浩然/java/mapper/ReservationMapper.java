package com.hotel.reservation.mapper;

import com.hotel.reservation.entity.Availability;
import com.hotel.reservation.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ReservationMapper {

    List<Availability> listAvailability(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end,
                                        @Param("roomTypeId") Long roomTypeId);

    Availability findAvailability(@Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end,
                                  @Param("roomTypeId") Long roomTypeId);

    List<Reservation> listReservations(@Param("keyword") String keyword,
                                       @Param("status") String status,
                                       @Param("customerId") Long customerId,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    Reservation findById(@Param("reservationId") Long reservationId);

    int countCustomer(@Param("customerId") Long customerId);

    int insert(Reservation reservation);

    int cancel(@Param("reservationId") Long reservationId);

    int expireOverdue(@Param("now") LocalDateTime now);
}
