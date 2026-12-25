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
// 这一层是客房预定的业务层 上面那段原有注释已经概括了它管的事
// Controller 只负责接请求 真正的判断都在这里做
// 比如时间合不合法 顾客在不在 房间够不够 取消时状态对不对
// 判断都通过了才让 Mapper 去动数据库
// Service 表示这个类交给 Spring 管理 启动时自动创建好
// 预订是按房型锁定数量的 不提前锁死具体房号
// 这样同一房型下面哪间房空着就到店时再安排 灵活一些
@Service
public class ReservationService {

    // mapper 是数据库操作入口 查房量登记预订取消预订都靠它
    // final 表示这个引用赋值以后就不再换了
    private final ReservationMapper mapper;

    // 构造方法由 Spring 在启动时调用
    // Spring 会把现成的 ReservationMapper 传进来 不用自己创建
    public ReservationService(ReservationMapper mapper) {
        this.mapper = mapper;
    }

    // 这个方法是查某个时间段里每种房型还能预订几间
    // start 是计划到店时间 end 是计划离店时间
    // roomTypeId 可以为空 为空就查所有启用房型
    // 先校验时间范围合不合法 不合法直接报错 不用白跑一趟数据库
    // 时间没问题再让 Mapper 去算每种房型的可用数量
    public List<Availability> listAvailability(LocalDateTime start, LocalDateTime end, Long roomTypeId) {
        requireValidRange(start, end);
        return mapper.listAvailability(start, end, roomTypeId);
    }

    // 这个方法是登记一条新预订 是本模块最核心的一步
    // Transactional 表示这个方法放在一个数据库事务里面执行
    // 中间任何一步失败都会回滚 不会留下登记了一半的脏数据
    // 登记之前要依次过三关 时间合法 顾客存在 房间数量够
    // 哪一关过不去就直接抛业务异常 把原因告诉前端
    @Transactional
    public Reservation create(CreateRequest req) {
        // 第一关先看计划到店和计划离店时间合不合法
        // 离店必须晚于到店 不然这条预订本身就说不通
        requireValidRange(req.plannedCheckIn(), req.plannedCheckOut());
        // 第二关看顾客编号是不是真的存在
        // 数出来是零说明这个编号是瞎填的 直接报顾客不存在
        // 状态码用 404 表示要找的东西没找到
        if (mapper.countCustomer(req.customerId()) == 0) {
            throw new BusinessException(404, "顾客不存在");
        }
        // 第三关先查这种房型在这个时间段的可用情况
        // 查回来的结果里面有总数 已预订数 在住数和还能订的数量
        Availability availability = mapper.findAvailability(
                req.plannedCheckIn(), req.plannedCheckOut(), req.roomTypeId());
        // 查不到可用情况说明房型编号不存在或者这个房型已经停用了
        // 停用的房型不能再接新预订 所以这里直接拦下来
        if (availability == null) {
            throw new BusinessException(404, "房型不存在或已停用");
        }
        // 还能订的数量比客人要订的间数少就说明房间不够了
        // 这时候报 409 表示和当前房量状态冲突
        // 报错信息里带上剩余间数 客人就知道最多还能订几间
        // 剩余数用 Math max 兜底成不小于零 免得出现负数间这种怪话
        if (availability.getAvailableRooms() < req.roomCount()) {
            throw new BusinessException(409, "该时段可预订房间不足，剩余 "
                    + Math.max(availability.getAvailableRooms(), 0) + " 间");
        }
        // 三关都过了就开始组装要存进数据库的预订对象
        // 把顾客 房型 间数和计划到店离店时间从请求里搬过来
        Reservation reservation = new Reservation();
        reservation.setCustomerId(req.customerId());
        reservation.setRoomTypeId(req.roomTypeId());
        reservation.setRoomCount(req.roomCount());
        reservation.setPlannedCheckIn(req.plannedCheckIn());
        reservation.setPlannedCheckOut(req.plannedCheckOut());
        // 保留截止时间定在计划到店时间往后推 2 小时
        // 意思是客人最晚可以迟到 2 小时 超过这个点还没入住就自动过期
        // 这样房间不会被一条没人来的预订一直占着
        reservation.setHoldDeadline(req.plannedCheckIn().plusHours(2));
        // 把组装好的预订插进数据库 状态在 SQL 里直接写成已预订
        // 插入以后数据库自动生成的预订单编号会回填到这个对象上
        mapper.insert(reservation);
        // 登记完再按编号查一次完整的预订信息返回
        // 这样返回结果里连顾客名字和房型名字都有 前端不用再多查一遍
        return mapper.findById(reservation.getReservationId());
    }

    // 这个方法是取消一条预订
    // 先按编号把这条预订查出来 看看它存不存在 现在是什么状态
    public void cancel(Long reservationId) {
        Reservation reservation = mapper.findById(reservationId);
        // 查不到说明编号不对或者这条预订已经被删了
        // 直接报预订单不存在 状态码用 404
        if (reservation == null) {
            throw new BusinessException(404, "预订单不存在");
        }
        // 只有已预订状态的预订才能取消
        // 已经取消或者已经过期的再点取消没有意义 直接拦下来
        // 报错信息里带上当前状态 方便看出来它现在到底是什么状态
        // 这里把 BOOKED 写在前面调用 equals 是为了防状态为空时报空指针
        if (!"BOOKED".equals(reservation.getStatus())) {
            throw new BusinessException("只有已预订状态可以取消，当前状态：" + reservation.getStatus());
        }
        // 状态没问题就让 Mapper 把状态改成已取消
        // 改完以后这条预订占的房间数就释放出来了
        // 因为算可用房量的时候只统计已预订状态的预订
        mapper.cancel(reservationId);
    }

    // 这个方法是查预订列表 支持好几种筛选条件组合着用
    // keyword 按顾客名字或者预订单编号搜 status 按预订状态筛
    // customerId 按顾客筛 start 和 end 按时间范围筛
    // 这一层不用再做额外判断 参数原样递给 Mapper 拼查询就行
    // 哪个条件没传 Mapper 那边就不拼哪个条件
    public List<Reservation> list(String keyword, String status, Long customerId,
                                  LocalDateTime start, LocalDateTime end) {
        return mapper.listReservations(keyword, status, customerId, start, end);
    }

    /** 每 5 分钟扫描一次，超时未入住的预订自动取消并释放资源；重复执行无副作用。 */
    // 这个方法是定时扫超时预订的 上面那行原有注释已经说了节奏
    // Scheduled 表示交给 Spring 按固定间隔自动调用 不用人工触发
    // fixedRate 写的是 300000 毫秒 换算过来正好是 5 分钟一次
    // 每次把当前时间传给 Mapper 超过保留截止时间的预订会被改成已过期
    // 过期以后占的房间数自动释放 别人就能订了
    // 这个操作重复执行也没有副作用 已经过期的不会被重复处理
    @Scheduled(fixedRate = 300_000)
    public void expireOverdueScheduled() {
        mapper.expireOverdue(LocalDateTime.now());
    }

    // 这个方法是手工立刻扫一次超时预订 给演示用的接口调用
    // 干的活和定时任务一模一样 区别只是这次是人点出来的
    // 返回这次一共过期了多少条 方便演示时看效果
    public int expireOverdueNow() {
        return mapper.expireOverdue(LocalDateTime.now());
    }

    // 这个是内部共用的时间范围校验方法 查房量和登记预订都要用
    // 抽出来单独写一遍就够了 不用在两个地方各写一份
    // private 表示只有本类内部能调 外面不用关心它
    private void requireValidRange(LocalDateTime start, LocalDateTime end) {
        // 到店和离店只要有一个没填就不行
        // 离店时间不晚于到店时间也不行 比如离店比到店还早
        // 两种情况统一报离店时间必须晚于到店时间
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BusinessException("离店时间必须晚于到店时间");
        }
    }
}
