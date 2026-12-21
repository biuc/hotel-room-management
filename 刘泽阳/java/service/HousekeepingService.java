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
@Service
public class HousekeepingService {

    private static final Set<String> TASK_TYPES = Set.of("CHECK", "CLEAN", "DAILY_CLEAN");

    private final HousekeepingMapper mapper;

    public HousekeepingService(HousekeepingMapper mapper) {
        this.mapper = mapper;
    }

    public List<HousekeepingTask> list(String status, String taskType,
                                       LocalDate taskDate, Long assigneeId) {
        return mapper.listTasks(status, taskType, taskDate, assigneeId);
    }

    public HousekeepingTask create(CreateRequest req) {
        if (!TASK_TYPES.contains(req.taskType())) {
            throw new BusinessException("任务类型不合法");
        }
        if (mapper.countRoom(req.roomId()) == 0) {
            throw new BusinessException(404, "客房不存在");
        }
        if (req.assigneeId() != null && mapper.countUser(req.assigneeId()) == 0) {
            throw new BusinessException(404, "分派的员工不存在");
        }
        HousekeepingTask task = new HousekeepingTask();
        task.setRoomId(req.roomId());
        task.setTaskType(req.taskType());
        task.setTaskDate(LocalDate.now());
        task.setAssigneeId(req.assigneeId());
        try {
            mapper.insertTask(task);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, "该房间今日已有同类型任务");
        }
        return mapper.findById(task.getTaskId());
    }

    public void assign(Long taskId, Long assigneeId) {
        requireTask(taskId);
        if (mapper.countUser(assigneeId) == 0) {
            throw new BusinessException(404, "分派的员工不存在");
        }
        if (mapper.assign(taskId, assigneeId) == 0) {
            throw new BusinessException("已完成任务不能再分派");
        }
    }

    public void start(Long taskId) {
        requireTask(taskId);
        if (mapper.start(taskId) == 0) {
            throw new BusinessException("只有待处理任务可以开始");
        }
    }

    @Transactional
    public void complete(Long taskId) {
        HousekeepingTask task = requireTask(taskId);
        if (mapper.complete(taskId) == 0) {
            throw new BusinessException("任务已完成");
        }
        boolean cleanTask = "CLEAN".equals(task.getTaskType())
                || "DAILY_CLEAN".equals(task.getTaskType());
        if (cleanTask && mapper.countPendingCleanTasks(task.getRoomId(), taskId) == 0) {
            mapper.markRoomClean(task.getRoomId());
        }
    }

    /** 每日 10:00 为在住客房生成清洁任务并置脏房，唯一键保证重复执行不重复生成。 */
    @Scheduled(cron = "0 0 10 * * ?")
    @Transactional
    public void dailyCleanScheduled() {
        generateDailyClean();
    }

    @Transactional
    public int generateDailyClean() {
        int generated = mapper.generateDailyCleanTasks(LocalDate.now());
        mapper.markStayingRoomsDirty();
        return generated;
    }

    private HousekeepingTask requireTask(Long taskId) {
        HousekeepingTask task = mapper.findById(taskId);
        if (task == null) {
            throw new BusinessException(404, "房务任务不存在");
        }
        return task;
    }
}
