package com.hotel.statisticscomplaint.service;

import com.hotel.common.exception.BusinessException;
import com.hotel.statisticscomplaint.dto.StatisticsComplaintDtos.ComplaintRequest;
import com.hotel.statisticscomplaint.dto.StatisticsComplaintDtos.HandleRequest;
import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.Complaint;
import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.Revenue;
import com.hotel.statisticscomplaint.entity.StatisticsComplaintEntities.RoomStatus;
import com.hotel.statisticscomplaint.mapper.StatisticsComplaintMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 统计与投诉（詹天润）：房态与可入住空房、月/年营业额、投诉登记与处理。
 * 营业额 = 结算收款 - 退款（按入账时间归期），押金与预收款不计，避免重复。
 */
@Service
public class StatisticsComplaintService {

    private static final Set<String> COMPLAINT_STATUSES = Set.of("PENDING", "PROCESSING", "DONE");

    private final StatisticsComplaintMapper mapper;

    public StatisticsComplaintService(StatisticsComplaintMapper mapper) {
        this.mapper = mapper;
    }

    public List<RoomStatus> roomStatuses(String keyword, Long roomTypeId,
                                         String cleanStatus, String status, Boolean availableOnly) {
        return mapper.listRoomStatuses(keyword, roomTypeId, cleanStatus, status, availableOnly);
    }

    public List<RoomStatus> availableRooms(LocalDateTime start, LocalDateTime end, Long roomTypeId) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }
        return mapper.listAvailableRooms(start, end, roomTypeId);
    }

    public Revenue monthlyRevenue(int year, int month) {
        YearMonth yearMonth = YearMonth.of(year, month);
        return revenue(yearMonth.toString(),
                yearMonth.atDay(1).atStartOfDay(),
                yearMonth.plusMonths(1).atDay(1).atStartOfDay());
    }

    public Revenue yearlyRevenue(int year) {
        return revenue(String.valueOf(year),
                LocalDateTime.of(year, 1, 1, 0, 0),
                LocalDateTime.of(year + 1, 1, 1, 0, 0));
    }

    /** 某年逐月营业额，12 个月之和与年营业额勾稽一致。 */
    public List<Revenue> monthlyRevenueOfYear(int year) {
        List<Revenue> result = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            result.add(monthlyRevenue(year, month));
        }
        return result;
    }

    private Revenue revenue(String period, LocalDateTime start, LocalDateTime end) {
        BigDecimal settlement = mapper.sumPayments("SETTLEMENT", start, end);
        BigDecimal refund = mapper.sumPayments("REFUND", start, end);
        return new Revenue(period, settlement, refund, settlement.subtract(refund));
    }

    public List<Complaint> listComplaints(String status, String keyword) {
        return mapper.listComplaints(status, keyword);
    }

    public Complaint createComplaint(ComplaintRequest req) {
        Complaint complaint = new Complaint();
        complaint.setCustomerId(req.customerId());
        complaint.setCheckInId(req.checkInId());
        complaint.setRoomId(req.roomId());
        complaint.setContent(req.content());
        mapper.insertComplaint(complaint);
        return mapper.findComplaint(complaint.getComplaintId());
    }

    public Complaint handleComplaint(Long complaintId, HandleRequest req) {
        if (!COMPLAINT_STATUSES.contains(req.status())) {
            throw new BusinessException("投诉状态不合法");
        }
        if (req.handlerId() != null && mapper.countUser(req.handlerId()) == 0) {
            throw new BusinessException(404, "处理人不存在");
        }
        Complaint existing = mapper.findComplaint(complaintId);
        if (existing == null) {
            throw new BusinessException(404, "投诉单不存在");
        }
        if ("DONE".equals(existing.getStatus())) {
            throw new BusinessException(409, "投诉已处理完成，不能再变更状态");
        }
        if ("DONE".equals(req.status()) && (req.result() == null || req.result().isBlank())) {
            throw new BusinessException("处理完成时必须填写处理结果");
        }
        if (mapper.handleComplaint(complaintId, req.handlerId(), req.status(), req.result()) == 0) {
            throw new BusinessException(404, "投诉单不存在");
        }
        return mapper.findComplaint(complaintId);
    }
}
