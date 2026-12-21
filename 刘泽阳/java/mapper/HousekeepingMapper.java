package com.hotel.housekeeping.mapper;

import com.hotel.housekeeping.entity.HousekeepingTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface HousekeepingMapper {

    List<HousekeepingTask> listTasks(@Param("status") String status,
                                     @Param("taskType") String taskType,
                                     @Param("taskDate") LocalDate taskDate,
                                     @Param("assigneeId") Long assigneeId);

    HousekeepingTask findById(@Param("taskId") Long taskId);

    int insertTask(HousekeepingTask task);

    int countRoom(@Param("roomId") Long roomId);

    int countUser(@Param("userId") Long userId);

    int assign(@Param("taskId") Long taskId, @Param("assigneeId") Long assigneeId);

    int start(@Param("taskId") Long taskId);

    int complete(@Param("taskId") Long taskId);

    int markRoomClean(@Param("roomId") Long roomId);

    int countPendingCleanTasks(@Param("roomId") Long roomId, @Param("excludeTaskId") Long excludeTaskId);

    /** 每日 10 点：为在住客房生成 DAILY_CLEAN 任务（唯一键防重复），返回生成数。 */
    int generateDailyCleanTasks(@Param("taskDate") LocalDate taskDate);

    /** 每日 10 点：将有在住客房的清洁状态置为脏房。 */
    int markStayingRoomsDirty();
}
