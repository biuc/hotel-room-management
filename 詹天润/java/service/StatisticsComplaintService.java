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
 * 统计与投诉业务层（詹天润）：房态与可入住空房、月/年营业额、投诉登记与处理。
 * Service 是业务判断所在层：参数合不合法、状态能不能变，都在这里拦；
 * 真正查数据库的是 Mapper 层，SQL 写在 StatisticsComplaintMapper.xml 里。
 * 营业额 = 结算收款 - 退款（按入账时间归期），押金与预收款不计，避免重复。
 * Service 注解告诉 Spring 把这个类做成一个可被注入的组件。
 */
@Service
public class StatisticsComplaintService {

    // 投诉只允许这三种状态：待处理、处理中、已完成。
    // 处理投诉时先拿这个集合核对前端传来的状态，集合外的一律拒绝。
    private static final Set<String> COMPLAINT_STATUSES = Set.of("PENDING", "PROCESSING", "DONE");

    // Mapper 是数据库访问层，本层所有查库都通过它，构造方法注入。
    private final StatisticsComplaintMapper mapper;

    public StatisticsComplaintService(StatisticsComplaintMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 房态查询：本层不做额外判断，筛选条件原样交给 Mapper。
     * 是否有人在住、是否可用，都由 SQL 用用房记录实时推导，不存冗余状态。
     */
    public List<RoomStatus> roomStatuses(String keyword, Long roomTypeId,
                                         String cleanStatus, String status, Boolean availableOnly) {
        return mapper.listRoomStatuses(keyword, roomTypeId, cleanStatus, status, availableOnly);
    }

    /**
     * 按时间段查可入住空房。
     * 先校验时间段本身合理：起止都不能为空，结束必须晚于开始，
     * 不合理直接抛业务异常，前端会收到中文提示。
     * 校验通过后再交给 Mapper 按启用、干净、时段内无占用三条规则筛。
     */
    public List<RoomStatus> availableRooms(LocalDateTime start, LocalDateTime end, Long roomTypeId) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }
        return mapper.listAvailableRooms(start, end, roomTypeId);
    }

    /**
     * 某年某月的营业额。
     * YearMonth 表示一个具体的年月，这里把月份换算成时间范围：
     * 从本月 1 号零点到下月 1 号零点，左闭右开，相邻月份不重不漏。
     */
    public Revenue monthlyRevenue(int year, int month) {
        YearMonth yearMonth = YearMonth.of(year, month);
        return revenue(yearMonth.toString(),
                yearMonth.atDay(1).atStartOfDay(),
                yearMonth.plusMonths(1).atDay(1).atStartOfDay());
    }

    /** 某一整年的营业额，范围是本年 1 月 1 号零点到下年 1 月 1 号零点。 */
    public Revenue yearlyRevenue(int year) {
        return revenue(String.valueOf(year),
                LocalDateTime.of(year, 1, 1, 0, 0),
                LocalDateTime.of(year + 1, 1, 1, 0, 0));
    }

    /**
     * 某年逐月营业额：循环 1 到 12 月逐月算。
     * 每月和全年用的是同一套口径，所以 12 个月加起来正好等于年营业额。
     */
    public List<Revenue> monthlyRevenueOfYear(int year) {
        List<Revenue> result = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            result.add(monthlyRevenue(year, month));
        }
        return result;
    }

    /**
     * 营业额的统一算法，月、年都走这里，保证口径一致。
     * 分别汇总这段时间内的结算收款和退款，相减就是营业额。
     * 押金和预收款不参与汇总，因为那是暂收的钱、还要退，不是收入。
     * 金额用 BigDecimal 算，避免小数精度误差。
     */
    private Revenue revenue(String period, LocalDateTime start, LocalDateTime end) {
        BigDecimal settlement = mapper.sumPayments("SETTLEMENT", start, end);
        BigDecimal refund = mapper.sumPayments("REFUND", start, end);
        return new Revenue(period, settlement, refund, settlement.subtract(refund));
    }

    /** 投诉列表查询，状态和关键词筛选原样交给 Mapper。 */
    public List<Complaint> listComplaints(String status, String keyword) {
        return mapper.listComplaints(status, keyword);
    }

    /**
     * 登记投诉：把前端传来的顾客、入住单、房间、内容填进投诉对象后插入。
     * 状态不用前端传，数据库默认值就是待处理。
     * 插入后按新生成的编号把整条记录查回来返回，前端能立刻看到登记结果。
     */
    public Complaint createComplaint(ComplaintRequest req) {
        Complaint complaint = new Complaint();
        complaint.setCustomerId(req.customerId());
        complaint.setCheckInId(req.checkInId());
        complaint.setRoomId(req.roomId());
        complaint.setContent(req.content());
        mapper.insertComplaint(complaint);
        return mapper.findComplaint(complaint.getComplaintId());
    }

    /**
     * 处理投诉，受理和完成都走这里，校验顺序很重要：
     * 先看状态值本身合不合法，再看处理人存不存在，再看投诉单存不存在，
     * 然后拦住已完成的投诉不许再改状态，最后要求完成时必须写处理结果。
     * 全部通过才更新数据库，并把更新后的整条记录查回来返回。
     * 异常里的 404 表示要找的东西不存在，409 表示和当前状态冲突。
     */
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
