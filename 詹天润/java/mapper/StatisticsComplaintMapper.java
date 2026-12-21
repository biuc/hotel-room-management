package com.hotel.statisticscomplaint.mapper;

import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.Complaint;
import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.RoomStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface StatisticsComplaintMapper {

    List<RoomStatus> listRoomStatuses(@Param("keyword") String keyword,
                                      @Param("roomTypeId") Long roomTypeId,
                                      @Param("cleanStatus") String cleanStatus,
                                      @Param("status") String status,
                                      @Param("availableOnly") Boolean availableOnly);

    /** 指定时段可入住空房：启用+净房，且时段内无在住用房、所属房型预订未占满。 */
    List<RoomStatus> listAvailableRooms(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end,
                                        @Param("roomTypeId") Long roomTypeId);

    BigDecimal sumPayments(@Param("paymentType") String paymentType,
                           @Param("start") LocalDateTime start,
                           @Param("end") LocalDateTime end);

    List<Complaint> listComplaints(@Param("status") String status,
                                   @Param("keyword") String keyword);
    Complaint findComplaint(@Param("complaintId") Long complaintId);
    int insertComplaint(Complaint complaint);
    int countUser(@Param("userId") Long userId);

    int handleComplaint(@Param("complaintId") Long complaintId,
                        @Param("handlerId") Long handlerId,
                        @Param("status") String status,
                        @Param("result") String result);
}
