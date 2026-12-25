package com.hotel.housekeeping.service;

import com.hotel.common.exception.BusinessException;
import com.hotel.housekeeping.dto.HousekeepingDtos.CreateRequest;
import com.hotel.housekeeping.entity.HousekeepingTask;
import com.hotel.housekeeping.mapper.HousekeepingMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 房间处理（刘泽阳）：房务任务查询/分派/开始/完成，每日 10 点在住清洁。
 * 清洁类任务完成且该房无其他未完成清洁任务时，房间恢复净房；
 * 在住房间完成每日清洁后仍为占用状态，不会误报为可入住。
 */
// 这个类是房务模块的业务层 核心判断都在这里做
// Controller 只负责接参数 真正干活的是这里
// Service 表示这个类交给 Spring 管理 需要时自动传给 Controller
// 这里主要管四件事 查任务 建任务 分派和推进任务状态 每日清洁
// 查数据和改数据都通过 Mapper 去执行 SQL 自己不拼 SQL
// 判断不通过时统一抛 BusinessException 前端会收到中文提示
@Service
public class HousekeepingService {

    // 这里列的是系统允许的三种任务类型
    // CHECK 是查房 CLEAN 是清洁 DAILY_CLEAN 是每日清洁
    // 新建任务时先拿传进来的类型和这个集合对一下
    // 不在集合里面就说明类型写错了 直接拦下来不让入库
    // 用 Set 是因为只需要判断在不在里面 查起来也方便
    // static final 表示这份名单全类共用一份而且不再修改
    private static final Set<String> TASK_TYPES = Set.of("CHECK", "CLEAN", "DAILY_CLEAN");

    // Mapper 是数据库操作层 所有 SQL 都在对应的 XML 文件里面
    // final 表示这个引用赋值以后不再更换
    // Spring 启动时会通过下面的构造方法把 Mapper 传进来
    private final HousekeepingMapper mapper;

    // 构造方法用来接收 Spring 传进来的 Mapper
    // 这样不用自己手动创建对象 也方便以后替换和测试
    public HousekeepingService(HousekeepingMapper mapper) {
        this.mapper = mapper;
    }

    // 查房务任务列表 四个筛选条件都是可选的
    // status 按状态筛 taskType 按类型筛
    // taskDate 按日期筛 assigneeId 按负责员工筛
    // 这里不做额外判断 直接把条件原样交给 Mapper 去查
    // 哪个条件没传 Mapper 那边就不拼哪个条件
    // 查出来的结果直接返回给 Controller
    public List<HousekeepingTask> list(String status, String taskType,
                                       LocalDate taskDate, Long assigneeId) {
        return mapper.listTasks(status, taskType, taskDate, assigneeId);
    }

    // 新建一条房务任务 建之前先把该拦的都拦住
    // 房间编号 任务类型 负责员工都在请求对象里面
    // 全部校验通过以后才组装任务对象写进数据库
    // 任何一步不通过都直接抛异常 后面的步骤就不会再执行
    public HousekeepingTask create(CreateRequest req) {
        // 先看任务类型合不合法 不合法多半是前端传错了
        // 这种数据写进库以后后面统计和处理都会乱 所以提前拦
        if (!TASK_TYPES.contains(req.taskType())) {
            throw new BusinessException("任务类型不合法");
        }
        // 再看房间是不是真存在 防止给不存在的房间建任务
        // 查出来是零就说明这个房间编号是瞎填的
        // 返回 404 是告诉前端要找的客房不存在
        if (mapper.countRoom(req.roomId()) == 0) {
            throw new BusinessException(404, "客房不存在");
        }
        // 负责员工可以先不指定 所以只有传了才需要校验
        // 传了就得确认这个员工真存在 不然任务分给了空气
        // 同样返回 404 表示要找的员工不存在
        if (req.assigneeId() != null && mapper.countUser(req.assigneeId()) == 0) {
            throw new BusinessException(404, "分派的员工不存在");
        }
        // 校验都过了 开始组装要入库的任务对象
        // 任务日期直接取今天 因为新建任务默认就是今天要干的活
        // 状态不在这里写 入库时 SQL 会统一写成待处理
        HousekeepingTask task = new HousekeepingTask();
        task.setRoomId(req.roomId());
        task.setTaskType(req.taskType());
        task.setTaskDate(LocalDate.now());
        task.setAssigneeId(req.assigneeId());
        // 真正入库这一步放在 try 里面 是为了接住唯一键冲突
        // 同一房间同一天同类型任务只能有一条 数据库有唯一键拦着
        // 撞上了就说明今天已经建过同类任务了
        // 这时候把数据库异常换成一句人话告诉前端 返回 409 表示冲突
        // 不换的话前端只会看到一堆看不懂的数据库报错
        try {
            mapper.insertTask(task);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, "该房间今日已有同类型任务");
        }
        // 入库成功以后按新生成的任务编号再查一遍完整信息
        // 这样返回给前端的是带房号和员工名字等完整字段的结果
        // 而不是只有刚填进去的那几个字段
        return mapper.findById(task.getTaskId());
    }

    // 把任务分派给某个员工负责
    // 先确认任务存在 再确认员工存在 最后才真正改分派人
    // 已经完成的任务不允许再分派 干完的活换人没有意义
    public void assign(Long taskId, Long assigneeId) {
        // 先查任务存不存在 不存在就直接报错不用往下走
        requireTask(taskId);
        // 再看要分派的员工是不是真存在
        // 员工不存在就返回 404 免得任务挂到不存在的人名下
        if (mapper.countUser(assigneeId) == 0) {
            throw new BusinessException(404, "分派的员工不存在");
        }
        // 真正更新时 SQL 里面带了状态不是已完成的限制
        // 更新行数是零就说明任务已经完成了 已完成任务不能再分派
        // 用更新行数来判断可以避免先查后改之间状态被别人改掉
        if (mapper.assign(taskId, assigneeId) == 0) {
            throw new BusinessException("已完成任务不能再分派");
        }
    }

    // 开始处理一条任务 把状态从待处理变成处理中
    // 只有待处理的任务能开始 已经在处理或者已经完成都不行
    public void start(Long taskId) {
        // 先确认任务存在 不存在直接报错
        requireTask(taskId);
        // 更新时 SQL 只允许待处理状态的任务被改成处理中
        // 更新行数是零说明状态不对 比如已经在处理或者已经完成
        // 这种情况直接告诉前端只有待处理任务可以开始
        if (mapper.start(taskId) == 0) {
            throw new BusinessException("只有待处理任务可以开始");
        }
    }

    // 完成一条任务 清洁类任务完成以后还要处理房间清洁状态
    // Transactional 表示这几步要么全成功要么全回滚
    // 免得任务标成完成了房间状态却没跟上 两边对不上
    @Transactional
    public void complete(Long taskId) {
        // 先把任务查出来 一是确认存在 二是后面要看它的类型和房间
        HousekeepingTask task = requireTask(taskId);
        // 更新时 SQL 只允许还没完成的任务被标成已完成
        // 更新行数是零说明它早就完成了 不能重复完成
        if (mapper.complete(taskId) == 0) {
            throw new BusinessException("任务已完成");
        }
        // 接下来判断这条是不是清洁类任务
        // 清洁和每日清洁都算 查房任务不算
        // 查房只是去看看情况 干完不代表房间变干净了
        boolean cleanTask = "CLEAN".equals(task.getTaskType())
                || "DAILY_CLEAN".equals(task.getTaskType());
        // 是清洁类任务还要再数一下这个房间还有没有别的未完成清洁任务
        // 数的时候要把当前这条排除掉 因为它刚刚已经完成了
        // 如果还有别的清洁任务没干完 房间就先保持脏房不能提前放行
        // 如果一条都不剩了 就把房间改回净房
        // 在住房间就算改回净房也还是有人住着 不会被误报成可入住
        // 因为能不能入住还要看有没有未结束的用房记录
        if (cleanTask && mapper.countPendingCleanTasks(task.getRoomId(), taskId) == 0) {
            mapper.markRoomClean(task.getRoomId());
        }
    }

    // 这是定时任务的入口 每天 10 点自动执行一次
    // Scheduled 后面那串是定时表达式 表示每天 10 点整触发
    // 真正的生成逻辑放在下面那个方法里面 这里只负责到点调用
    // 这样手工触发和定时触发走的是同一套逻辑不会跑偏
    // Transactional 表示生成任务和置脏房要一起成功一起回滚
    /** 每日 10:00 为在住客房生成清洁任务并置脏房，唯一键保证重复执行不重复生成。 */
    @Scheduled(cron = "0 0 10 * * ?")
    @Transactional
    public void dailyCleanScheduled() {
        generateDailyClean();
    }

    // 为所有在住客房生成今天的每日清洁任务 并把这些房间置成脏房
    // 手工点按钮和定时任务最后都走这个方法
    // Transactional 表示两步在一个事务里面完成
    // 哪一步失败就整体回滚 不会只生成任务却没置脏房
    @Transactional
    public int generateDailyClean() {
        // 第一步先批量生成任务 日期传今天
        // SQL 用了忽略冲突的写法 重复执行不会重复生成同一条
        // 返回的数字是这次实际新生成了多少条
        int generated = mapper.generateDailyCleanTasks(LocalDate.now());
        // 第二步把在住房间统一置成脏房 表示今天还没打扫
        // 等清洁任务完成以后房间会再被改回净房
        mapper.markStayingRoomsDirty();
        // 最后把生成条数返回给调用方 演示时能直接看到生成了几条
        return generated;
    }

    // 这是内部共用的小方法 专门用来确认任务存在
    // 分派 开始 完成之前都要先过这一关 抽出来就不用写三遍
    // private 表示只有这个类自己能用 外面调不到
    private HousekeepingTask requireTask(Long taskId) {
        // 按任务编号去数据库查这条任务
        HousekeepingTask task = mapper.findById(taskId);
        // 查不到就抛 404 告诉前端房务任务不存在
        if (task == null) {
            throw new BusinessException(404, "房务任务不存在");
        }
        // 查到了就把任务对象返回给调用方接着用
        return task;
    }
}
