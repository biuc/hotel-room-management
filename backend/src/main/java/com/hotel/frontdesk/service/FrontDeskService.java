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
// 这个类是前台模块的业务层 入住到退房的规矩都在这里定
// 接口层只负责接请求 真正查什么拦什么算什么都在这个类里
// Service 表示这个类交给 Spring 管理 接口层可以直接拿到它用
// 标了 Transactional 的方法是一个事务 中间任何一步失败就整体回滚
// 这样就不会出现入住单建了房间却没分上的半截数据
// 钱的计算全部用 BigDecimal 因为浮点数算钱会有精度误差
@Service
public class FrontDeskService {

    // 这是允许登记的款项类型清单 不在这个清单里的类型一律不收
    // DEPOSIT 是押金 PREPAY 是预收款 SETTLEMENT 是退房结算收款
    // REFUND 是普通退款 DEPOSIT_REFUND 是退还押金和预收款
    // 这是允许的支付方式清单 现金刷卡微信支付宝之外的一律不认
    private static final Set<String> PAYMENT_TYPES = Set.of("DEPOSIT", "PREPAY", "SETTLEMENT", "REFUND", "DEPOSIT_REFUND");
    private static final Set<String> PAY_METHODS = Set.of("CASH", "CARD", "WECHAT", "ALIPAY");

    // mapper 是数据库操作入口 这个类要查表改表都通过它
    // final 表示这个引用赋值以后就不再换了
    private final FrontDeskMapper mapper;

    // 构造方法由 Spring 在启动时调用 把数据库操作对象传进来
    // 这样写不用自己 new 对象 也方便后面替换和测试
    public FrontDeskService(FrontDeskMapper mapper) {
        this.mapper = mapper;
    }

    // 这个方法查入住单列表 直接把条件交给数据库去筛
    // status 和 keyword 都可以为空 为空就不按那个条件筛
    // 这里不做额外判断 查到什么就原样返回给接口层
    public List<CheckIn> list(String status, String keyword) {
        return mapper.listCheckIns(status, keyword);
    }

    // 这个方法是办理入住 是前台最核心的一步
    // 先把各种情况都校验一遍 全都过关了才真正写数据库
    // 写的时候要建入住单 记同行住客 还要给每间房建用房记录
    // 这些写操作放在一个事务里 任何一步失败前面写的全部撤销
    // 最后把建好的入住单重新查出来返回 这样编号等信息都是全的
    @Transactional
    public CheckIn checkIn(CheckInRequest req) {
        // 先记下当前时间 入住时间和后面分房计价都用这同一个时间
        // 预计离店时间必须比现在晚 不然就是填错了直接拦下来
        LocalDateTime now = LocalDateTime.now();
        if (!req.expectedCheckOut().isAfter(now)) {
            throw new BusinessException("预计离店时间必须晚于当前时间");
        }
        // 按顾客编号查会员等级 查不到说明这个顾客根本不存在
        // 会员等级后面分房时要用 它决定房价按哪一档算
        String memberLevel = mapper.findCustomerMemberLevel(req.customerId());
        if (memberLevel == null) {
            throw new BusinessException(404, "顾客不存在");
        }
        // 如果这次入住是带着预订单来的 就先看预订单状态对不对
        // 只有已预订状态才能转成入住 已取消或者已入住的都不能再办
        // 没带预订单就是直接到店开房 这一段直接跳过
        if (req.reservationId() != null) {
            String status = mapper.findReservationStatus(req.reservationId());
            if (!"BOOKED".equals(status)) {
                throw new BusinessException("预订单状态不是已预订，不能办理入住");
            }
        }
        // 分房之前先把要住的每一间房都检查一遍能不能分配
        // 先全部检查完再动手写 是为了避免分到一半才发现某间房不能住
        for (Long roomId : req.roomIds()) {
            requireAssignable(roomId);
        }
        // 校验都过了就组装一张入住单 状态在数据库里直接写成在住
        // 插入以后数据库生成的入住单编号会回填到这个对象里
        CheckIn checkIn = new CheckIn();
        checkIn.setCustomerId(req.customerId());
        checkIn.setReservationId(req.reservationId());
        checkIn.setCheckInTime(now);
        checkIn.setExpectedCheckOut(req.expectedCheckOut());
        mapper.insertCheckIn(checkIn);
        // 带着预订单入住的要把预订单状态改成已入住
        // 这样同一张预订单就不会被重复拿来开房了
        if (req.reservationId() != null) {
            mapper.markReservationCheckedIn(req.reservationId());
        }
        // 同行住客如果填了就一个一个登记
        // 登记之前先确认这个顾客真的存在 瞎填的编号要拦下来
        // 全部登记完这张入住单上住的都有谁就清楚了
        if (req.guestCustomerIds() != null) {
            for (Long guestId : req.guestCustomerIds()) {
                if (mapper.countCustomer(guestId) == 0) {
                    throw new BusinessException(404, "同行住客不存在，顾客编号 " + guestId);
                }
                mapper.insertGuest(checkIn.getCheckInId(), guestId);
            }
        }
        // 最后给每一间房建用房记录 并把当晚房价定下来存好
        // 房价在入住这一刻就定死 后面价格规则变了也不影响这张单
        for (Long roomId : req.roomIds()) {
            assignRoom(checkIn.getCheckInId(), roomId, memberLevel, now);
        }
        // 重新查一次再返回 保证返回的是数据库里最终的样子
        return mapper.findCheckIn(checkIn.getCheckInId());
    }

    // 这个方法是给入住单登记一笔收款 押金和预收款都走这里
    // 先确认这张单还在住状态 已退房的单不能再往上记钱
    // 款项类型和支付方式都要在允许清单里 不合法就拦下来
    // 校验过了就组装一笔付款记录写进数据库并返回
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

    // 这个方法是给入住单登记一笔客房消费 比如买了饮料
    // 先确认这张单还在住状态 已退房的单不能再加消费
    // 商品价格去数据库里查 查不到说明商品不存在或者已经停售
    // 价格不能让前端传 免得有人把价格改低了占便宜
    @Transactional
    public Consumption addConsumption(Long checkInId, ConsumptionRequest req) {
        requireStaying(checkInId);
        BigDecimal price = mapper.findGoodsPrice(req.goodsId());
        if (price == null) {
            throw new BusinessException(404, "商品不存在或已停售");
        }
        // 扣库存和查库存合成一步做 库存够才扣得动
        // 扣不动说明库存不足 这时候整笔消费都不能登记
        // 这样写能避免两个人同时买最后一件都买成功
        if (mapper.decreaseGoodsStock(req.goodsId(), req.quantity()) == 0) {
            throw new BusinessException(409, "商品库存不足");
        }
        // 库存扣成功以后组装消费记录 单价用刚查到的售价
        // 金额等于单价乘以数量 算好了一起存进去
        Consumption consumption = new Consumption();
        consumption.setCheckInId(checkInId);
        consumption.setGoodsId(req.goodsId());
        consumption.setQuantity(req.quantity());
        consumption.setUnitPrice(price);
        consumption.setAmount(price.multiply(BigDecimal.valueOf(req.quantity())));
        mapper.insertConsumption(consumption);
        return consumption;
    }

    // 这个方法是换房 客人从原来那间换到另一间去
    // 先确认入住单还在住 再确认原房间确实是这张单正在住的
    // 新房间也要能分配才行 不能把客人换到脏房或者有人住的房
    // 原房间的用房记录就此结束并按晚数结算房费
    // 原房间随即置成脏房并生成检查和清洁任务交给房务处理
    // 新房间重新建一条用房记录 房价按换房这一刻重新定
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
        // 换房后房价还要按这位客人的会员等级算 所以再查一次等级
        String memberLevel = mapper.findCustomerMemberLevel(checkIn.getCustomerId());
        assignRoom(checkInId, req.toRoomId(), memberLevel, now);
    }

    // 这个方法是续住 把预计离店时间往后延
    // 先确认入住单还在住状态 已退房的单不能续住
    // 新的离店时间必须比原来的晚 不然就不叫续住直接拦下来
    // 校验过了就把新时间写回入住单 房费还是退房时按实际晚数算
    public void extend(Long checkInId, LocalDateTime expectedCheckOut) {
        CheckIn checkIn = requireStaying(checkInId);
        if (!expectedCheckOut.isAfter(checkIn.getExpectedCheckOut())) {
            throw new BusinessException("续住的预计离店时间必须晚于原预计离店时间");
        }
        mapper.extendCheckIn(checkInId, expectedCheckOut);
    }

    // 这个方法是查账单 住着的时候和退房之前都能调
    // 先确认入住单存在 不存在的单号直接报找不到
    // 账单按当前时间试算 还没结束的用房先按住到今天算
    // 这里只是算给人看 不写数据库也不改变任何状态
    public Bill bill(Long checkInId) {
        if (mapper.findCheckIn(checkInId) == null) {
            throw new BusinessException(404, "入住单不存在");
        }
        return buildBill(checkInId, LocalDateTime.now());
    }

    // 这个方法是退房结算 是整张入住单的收尾
    // 先确认入住单还在住 支付方式也要在允许清单里面
    // 然后把所有还没结束的用房记录逐条结束并结算房费
    // 每间腾出来的房都置成脏房并生成检查和清洁任务
    // 房间都处理完再算总账单 这时候房费就都是定死的了
    @Transactional
    public Bill checkout(Long checkInId, String payMethod) {
        requireStaying(checkInId);
        if (!PAY_METHODS.contains(payMethod)) {
            throw new BusinessException("支付方式不合法");
        }
        LocalDateTime now = LocalDateTime.now();
        // 只处理结束时间还是空的用房记录 那才是现在还住着的房
        // 换房时已经结束掉的旧记录不用再动 它的房费早就定好了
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
        // 下面先把手里还押着客人的钱算出来
        // 押金和预收款是收进来的要退回去 所以加起来
        // 之前已经退过的押金要减掉 免得同一笔钱退两次
        // 算出来的 held 就是退房时要全额退回给客人的暂收款
        BigDecimal held = BigDecimal.ZERO;
        for (Payment payment : bill.payments()) {
            if ("DEPOSIT".equals(payment.getPaymentType())
                    || "PREPAY".equals(payment.getPaymentType())) {
                held = held.add(payment.getAmount());
            } else if ("DEPOSIT_REFUND".equals(payment.getPaymentType())) {
                held = held.subtract(payment.getAmount());
            }
        }
        // 应收大于零就按应收全额记一笔 SETTLEMENT
        // 注意这里记的是全部房费加消费 不是扣掉押金以后的差额
        // 这样营收统计读到的才是完整的营业收入
        if (bill.receivable().signum() > 0) {
            insertSettlement(checkInId, "SETTLEMENT", bill.receivable(), payMethod);
        }
        // 手里还押着钱就全额记一笔 DEPOSIT_REFUND 把暂收款退回去
        // 这笔是退押金不是退款冲营收 营收统计不会拿它去减收入
        // 两笔一收一退相抵以后 客人实际补交或拿回的现金正好是差额
        if (held.signum() > 0) {
            insertSettlement(checkInId, "DEPOSIT_REFUND", held, payMethod);
        }
        // 最后把入住单状态改成已退房 并把应收总额存成结算金额
        // 再重新算一次账单返回 这时候余额应该已经归零了
        mapper.checkout(checkInId, now, bill.receivable());
        return buildBill(checkInId, now);
    }

    // ---- 内部 ----

    // 这个方法是给入住单分配一间房 入住和换房时都会用到
    // 先查这间房属于哪个房型 再按房型和会员等级查今晚房价
    // 查到的房价直接存进用房记录 这就是入住时把成交价定死
    // 以后价格规则怎么变 这条用房记录的房费都不受影响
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

    // 这个方法是检查一间房现在能不能分配给客人住
    // 能分配要同时满足启用状态 干净状态 还没有人住着
    // 数据库里数出来是零就说明至少有一条不满足 直接报错拦下来
    // 错误里带上房间编号 方便前台知道是哪一间房有问题
    private void requireAssignable(Long roomId) {
        if (mapper.countAssignableRoom(roomId) == 0) {
            throw new BusinessException(409, "客房不可分配（停用、脏房或已被占用），房间编号 " + roomId);
        }
    }

    // 这个方法是确认入住单存在而且还在住状态
    // 收款消费换房续住退房之前都要先过这一关
    // 单号查不到就报不存在 查到了但已退房也不能再操作
    // 校验通过就把入住单返回 后面要用它的信息不用再查一遍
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

    // 这个方法是结束一条用房记录 换房和退房时都会用到
    // 晚数等于结束日期减开始日期 同一天进出也至少按一晚算
    // 房费等于每晚房价乘以晚数 算好以后和结束时间一起存回去
    // 同时把内存里这个对象也更新好 后面算账单时能直接用
    private void endRoomUse(RoomUse roomUse, LocalDateTime endTime) {
        long nights = Math.max(1,
                ChronoUnit.DAYS.between(roomUse.getStartTime().toLocalDate(), endTime.toLocalDate()));
        BigDecimal fee = roomUse.getNightlyPrice().multiply(BigDecimal.valueOf(nights));
        mapper.endRoomUse(roomUse.getRoomUseId(), endTime, fee);
        roomUse.setEndTime(endTime);
        roomUse.setRoomFee(fee);
    }

    /** 房间释放后置脏房并生成退房检查+清洁任务（房务模块处理）。 */
    // 这个方法是客人离开一间房以后的收尾动作
    // 先把房间置成脏房 这样它就不会马上被分给下一位客人
    // 再生成一条退房检查任务和一条清洁任务 日期都记今天
    // 房务那边把任务做完把房打扫干净以后 房间才能重新分配
    private void releaseRoom(Long roomId, Long checkInId, LocalDateTime now) {
        mapper.markRoomDirty(roomId);
        LocalDate today = now.toLocalDate();
        mapper.insertHousekeepingTask(roomId, checkInId, "CHECK", today);
        mapper.insertHousekeepingTask(roomId, checkInId, "CLEAN", today);
    }

    // 这个方法是退房时往付款表里记一笔结算类的钱
    // 记 SETTLEMENT 和记 DEPOSIT_REFUND 都走这一个方法
    // 类型 金额和支付方式由退房方法算好以后传进来
    // 单独抽出来是为了两处记账写法保持一致不用抄两遍
    private void insertSettlement(Long checkInId, String type, BigDecimal amount, String payMethod) {
        Payment payment = new Payment();
        payment.setCheckInId(checkInId);
        payment.setPaymentType(type);
        payment.setAmount(amount);
        payment.setPayMethod(payMethod);
        mapper.insertPayment(payment);
    }

    // 这个方法是把一张入住单的账单算出来 查账单和退房都靠它
    // 先把所有用房记录查出来逐条累加房费
    // 已经结束的用房直接用存好的房费 还住着的按住到现在试算
    // 试算同样是晚数至少一晚 乘以入住时定死的那晚房价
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
        // 消费部分把每笔消费金额加起来就是消费合计
        List<Consumption> consumptions = mapper.listConsumptions(checkInId);
        BigDecimal consumptionTotal = consumptions.stream()
                .map(Consumption::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        // 已付合计要把付款记录逐笔算清楚方向
        // 收进来的钱往上加 退回去的钱要往下减
        // 退押金也算退回去的钱 所以在这里同样做减法
        List<Payment> payments = mapper.listPayments(checkInId);
        BigDecimal paidTotal = BigDecimal.ZERO;
        for (Payment payment : payments) {
            paidTotal = "REFUND".equals(payment.getPaymentType())
                    || "DEPOSIT_REFUND".equals(payment.getPaymentType())
                    ? paidTotal.subtract(payment.getAmount())
                    : paidTotal.add(payment.getAmount());
        }
        // 应收等于房费合计加消费合计 这是客人总共该付的钱
        // 余额等于应收减已付 正数是还欠的 负数是该退的
        // 最后把明细列表一起装进账单返回 页面上能展开看每一笔
        BigDecimal receivable = roomFeeTotal.add(consumptionTotal);
        return new Bill(checkInId, roomFeeTotal, consumptionTotal, receivable,
                paidTotal, receivable.subtract(paidTotal), roomUses, consumptions, payments);
    }
}
