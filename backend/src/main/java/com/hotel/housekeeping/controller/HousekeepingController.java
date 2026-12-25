package com.hotel.housekeeping.controller;

import com.hotel.common.ApiResult;
import com.hotel.housekeeping.dto.HousekeepingDtos.AssignRequest;
import com.hotel.housekeeping.dto.HousekeepingDtos.CreateRequest;
import com.hotel.housekeeping.entity.HousekeepingTask;
import com.hotel.housekeeping.service.HousekeepingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** 房间处理接口（刘泽阳）。 */
// 这个类是房务模块对前端开放的接口入口
// Controller 只负责接收前端传来的参数 再转交给 Service 处理
// 真正的业务判断放在 Service 里面 这里不直接操作数据库
// 最后把 Service 给的结果包装成统一格式返回给前端
// RestController 表示返回值会直接转成 JSON 发给前端
// RequestMapping 表示本模块所有接口地址前面都带同一段固定前缀
// 这样前端一看地址就知道这是房务模块的接口
@RestController
@RequestMapping("/api/housekeeping")
public class HousekeepingController {

    // Service 是业务层对象 前端请求最后都交给它处理
    // final 表示这个引用赋值以后不再更换
    // Spring 启动时会通过下面的构造方法把 Service 传进来
    private final HousekeepingService service;

    // 构造方法用来接收 Spring 传进来的 Service
    // 这样不用自己手动创建对象 也方便以后替换和测试
    public HousekeepingController(HousekeepingService service) {
        this.service = service;
    }

    // 房务任务列表查询接口 前端打开房务页面时先调它
    // 四个参数都不是必填 传了哪个就按哪个筛
    // status 按任务状态筛 比如待处理 处理中 已完成
    // taskType 按任务类型筛 比如查房 清洁 每日清洁
    // taskDate 按任务日期筛 assigneeId 按负责员工筛
    // GetMapping 表示这是查询接口 参数跟在地址后面传
    // DateTimeFormat 告诉 Spring 日期字符串按年月日格式解析
    @GetMapping("/tasks")
    public ApiResult<List<HousekeepingTask>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate taskDate,
            @RequestParam(required = false) Long assigneeId) {
        return ApiResult.ok(service.list(status, taskType, taskDate, assigneeId));
    }

    // 新建房务任务接口 比如退房后手工建一条清洁任务
    // PostMapping 表示这是提交数据的接口 内容放在请求体里面传
    // RequestBody 把请求体里的 JSON 转成 CreateRequest 对象
    // Valid 表示先按 DTO 上写的规则校验 校验不过直接返回错误不进 Service
    // 校验通过以后交给 Service 做业务判断和落库
    // 建好的任务会完整返回给前端 页面上马上就能看到
    @PostMapping("/tasks")
    public ApiResult<HousekeepingTask> create(@Valid @RequestBody CreateRequest req) {
        return ApiResult.ok(service.create(req));
    }

    // 分派任务接口 把某条任务指定给某个员工负责
    // 地址里的 taskId 是任务编号 PathVariable 把它从地址里取出来
    // 请求体里带的是要分派给谁的员工编号
    // Valid 表示先校验请求体 员工编号没填之类的问题先在这里拦下
    // 这个接口没有要返回的数据 成功时返回空结果就行
    @PostMapping("/tasks/{taskId}/assign")
    public ApiResult<Void> assign(@PathVariable Long taskId, @Valid @RequestBody AssignRequest req) {
        service.assign(taskId, req.assigneeId());
        return ApiResult.ok(null);
    }

    // 开始处理任务接口 员工接手任务时点开始就调它
    // 地址里的 taskId 是任务编号
    // 只有待处理状态的任务才能开始 这个判断在 Service 和 SQL 里面一起把关
    // 成功时没有数据要返回 前端刷新列表就能看到状态变了
    @PostMapping("/tasks/{taskId}/start")
    public ApiResult<Void> start(@PathVariable Long taskId) {
        service.start(taskId);
        return ApiResult.ok(null);
    }

    // 完成任务接口 员工干完活点完成就调它
    // 地址里的 taskId 是任务编号
    // 如果完成的是清洁类任务 Service 还会顺带看看房间能不能恢复净房
    // 成功时没有数据要返回 前端刷新列表就能看到状态变了
    @PostMapping("/tasks/{taskId}/complete")
    public ApiResult<Void> complete(@PathVariable Long taskId) {
        service.complete(taskId);
        return ApiResult.ok(null);
    }

    // 手工生成每日清洁任务接口 验收演示时不用等到点就能触发
    // 平时不用手工点 定时任务每天 10 点会自动跑一遍
    // 返回的数字是这次新生成了多少条任务
    // 已经生成过的不会重复生成 多点几次也不会多出重复任务
    /** 手工触发每日清洁任务生成，便于验收演示；定时任务每日 10:00 自动执行。 */
    @PostMapping("/daily-clean/generate")
    public ApiResult<Integer> generateDailyClean() {
        return ApiResult.ok(service.generateDailyClean());
    }
}
