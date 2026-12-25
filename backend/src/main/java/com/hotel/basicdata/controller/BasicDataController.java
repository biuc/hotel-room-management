package com.hotel.basicdata.controller;

import com.hotel.basicdata.dto.BasicDataDtos.CustomerRequest;
import com.hotel.basicdata.dto.BasicDataDtos.GoodsRequest;
import com.hotel.basicdata.dto.BasicDataDtos.IdsRequest;
import com.hotel.basicdata.dto.BasicDataDtos.PermissionRequest;
import com.hotel.basicdata.dto.BasicDataDtos.RoleRequest;
import com.hotel.basicdata.dto.BasicDataDtos.RoomRequest;
import com.hotel.basicdata.dto.BasicDataDtos.RoomTypeRequest;
import com.hotel.basicdata.dto.BasicDataDtos.StatusRequest;
import com.hotel.basicdata.dto.BasicDataDtos.UserRequest;
import com.hotel.basicdata.entity.Customer;
import com.hotel.basicdata.entity.Goods;
import com.hotel.basicdata.entity.Permission;
import com.hotel.basicdata.entity.Role;
import com.hotel.basicdata.entity.Room;
import com.hotel.basicdata.entity.RoomType;
import com.hotel.basicdata.entity.SysUser;
import com.hotel.basicdata.service.BasicDataService;
import com.hotel.common.ApiResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 基础数据维护接口（赵欣怡）：用户权限、顾客、房型、客房、商品。 */
// 这个类是基础数据模块对外的接口层
// 前端页面要查要新增要修改基础数据都先请求到这里
// 这里只负责接参数和转交和包装返回结果
// 账号能不能重复 状态合不合法这类业务判断都放在 Service 里面做
// 这样分工是为了让接口层保持简单 出问题也好定位是哪一层
@RestController
@RequestMapping("/api/basic-data")
public class BasicDataController {

    // service 是业务层对象 后面每个接口都靠它真正干活
    // 用 final 是为了让这个引用定下来之后不再被换掉
    private final BasicDataService service;

    // 构造方法由 Spring 在启动时自动调用
    // Spring 会把准备好的 BasicDataService 传进来给这个类用
    public BasicDataController(BasicDataService service) {
        this.service = service;
    }

    // 查系统用户列表的接口
    // keyword 是可选的搜索词 传了就按账号或者姓名模糊查
    // 没传就把全部用户都返回给前端表格显示
    @GetMapping("/users")
    public ApiResult<List<SysUser>> listUsers(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listUsers(keyword));
    }

    // 新建系统用户的接口
    // 前端把账号姓名电话和密码放在请求体里面传过来
    // Valid 会先按规则校验参数 校验不过就不进业务层
    // 新建成功后把刚建好的用户返回给前端
    @PostMapping("/users")
    public ApiResult<SysUser> createUser(@Valid @RequestBody UserRequest req) {
        return ApiResult.ok(service.createUser(req));
    }

    // 修改系统用户资料的接口
    // 地址里面的 userId 说明改的是哪一个用户
    // 请求体里面是改完之后的新资料
    // 这里没有返回具体数据 前端收到成功后自己刷新列表
    @PutMapping("/users/{userId}")
    public ApiResult<Void> updateUser(@PathVariable Long userId, @Valid @RequestBody UserRequest req) {
        service.updateUser(userId, req);
        return ApiResult.ok(null);
    }

    // 启用或者停用某个系统用户的接口
    // 只改状态这一个字段 不动账号姓名这些资料
    // 用停用代替删除是为了保留历史记录里面对这个用户的引用
    @PatchMapping("/users/{userId}/status")
    public ApiResult<Void> updateUserStatus(@PathVariable Long userId,
                                            @Valid @RequestBody StatusRequest req) {
        service.updateUserStatus(userId, req.status());
        return ApiResult.ok(null);
    }

    // 查某个用户现在拥有哪些角色的接口
    // 返回的是角色编号列表 前端拿它去把对应的勾选框勾上
    @GetMapping("/users/{userId}/roles")
    public ApiResult<List<Long>> listUserRoles(@PathVariable Long userId) {
        return ApiResult.ok(service.listUserRoleIds(userId));
    }

    // 给某个用户重新分配角色的接口
    // 请求体里面是一组角色编号 代表分配完之后他应该有的全部角色
    // 具体怎么替换旧角色在业务层处理
    @PutMapping("/users/{userId}/roles")
    public ApiResult<Void> assignUserRoles(@PathVariable Long userId,
                                           @Valid @RequestBody IdsRequest req) {
        service.assignUserRoles(userId, req.ids());
        return ApiResult.ok(null);
    }

    // 查全部角色列表的接口
    // 角色就是前台经理管理员这种身份分组
    // 前端下拉框和角色管理表格都靠它拿数据
    @GetMapping("/roles")
    public ApiResult<List<Role>> listRoles() {
        return ApiResult.ok(service.listRoles());
    }

    // 新建角色的接口
    // 前端传角色名称和说明过来
    // 建好之后把带编号的角色返回给前端
    @PostMapping("/roles")
    public ApiResult<Role> createRole(@Valid @RequestBody RoleRequest req) {
        return ApiResult.ok(service.createRole(req));
    }

    // 修改角色名称和说明的接口
    // 地址里面的 roleId 说明改的是哪一个角色
    @PutMapping("/roles/{roleId}")
    public ApiResult<Void> updateRole(@PathVariable Long roleId, @Valid @RequestBody RoleRequest req) {
        service.updateRole(roleId, req);
        return ApiResult.ok(null);
    }

    // 查某个角色现在拥有哪些权限的接口
    // 返回权限编号列表 前端拿它回显勾选状态
    @GetMapping("/roles/{roleId}/permissions")
    public ApiResult<List<Long>> listRolePermissions(@PathVariable Long roleId) {
        return ApiResult.ok(service.listRolePermissionIds(roleId));
    }

    // 给某个角色重新分配权限的接口
    // 请求体里面是一组权限编号 代表分配完之后这个角色应该有的全部权限
    @PutMapping("/roles/{roleId}/permissions")
    public ApiResult<Void> assignRolePermissions(@PathVariable Long roleId,
                                                 @Valid @RequestBody IdsRequest req) {
        service.assignRolePermissions(roleId, req.ids());
        return ApiResult.ok(null);
    }

    // 查全部权限列表的接口
    // 权限是能做某件事的最小单位 比如查看房态或者处理投诉
    // 给角色分配权限时前端先调它把可选权限都列出来
    @GetMapping("/permissions")
    public ApiResult<List<Permission>> listPermissions() {
        return ApiResult.ok(service.listPermissions());
    }

    // 新建权限的接口
    // 权限名称是给人看的 权限标识是给程序判断用的
    // 建好之后把带编号的权限返回给前端
    @PostMapping("/permissions")
    public ApiResult<Permission> createPermission(@Valid @RequestBody PermissionRequest req) {
        return ApiResult.ok(service.createPermission(req));
    }

    // 修改权限名称和权限标识的接口
    // 地址里面的 permissionId 说明改的是哪一条权限
    @PutMapping("/permissions/{permissionId}")
    public ApiResult<Void> updatePermission(@PathVariable Long permissionId,
                                            @Valid @RequestBody PermissionRequest req) {
        service.updatePermission(permissionId, req);
        return ApiResult.ok(null);
    }

    // 查顾客列表的接口
    // keyword 可选 传了就按姓名或者手机号模糊查
    // 没传就返回全部顾客
    @GetMapping("/customers")
    public ApiResult<List<Customer>> listCustomers(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listCustomers(keyword));
    }

    // 新建顾客档案的接口
    // 前端传姓名手机号身份证号和会员等级过来
    // 建好之后把带编号的顾客返回给前端
    @PostMapping("/customers")
    public ApiResult<Customer> createCustomer(@Valid @RequestBody CustomerRequest req) {
        return ApiResult.ok(service.createCustomer(req));
    }

    // 修改顾客档案的接口
    // 地址里面的 customerId 说明改的是哪一位顾客
    @PutMapping("/customers/{customerId}")
    public ApiResult<Void> updateCustomer(@PathVariable Long customerId,
                                          @Valid @RequestBody CustomerRequest req) {
        service.updateCustomer(customerId, req);
        return ApiResult.ok(null);
    }

    // 查房型列表的接口
    // keyword 可选 传了就按房型名称模糊查
    // 房型就是大床房双床房这种房间类别 带基础价格和可住人数
    @GetMapping("/room-types")
    public ApiResult<List<RoomType>> listRoomTypes(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listRoomTypes(keyword));
    }

    // 新建房型的接口
    // 前端传房型名称基础价格和可住人数过来
    // 建好之后把带编号的房型返回给前端
    @PostMapping("/room-types")
    public ApiResult<RoomType> createRoomType(@Valid @RequestBody RoomTypeRequest req) {
        return ApiResult.ok(service.createRoomType(req));
    }

    // 修改房型名称价格和可住人数的接口
    // 地址里面的 roomTypeId 说明改的是哪一种房型
    @PutMapping("/room-types/{roomTypeId}")
    public ApiResult<Void> updateRoomType(@PathVariable Long roomTypeId,
                                          @Valid @RequestBody RoomTypeRequest req) {
        service.updateRoomType(roomTypeId, req);
        return ApiResult.ok(null);
    }

    // 启用或者停用某种房型的接口
    // 停用之后这种房型就不应该再被拿去安排新入住
    // 不直接删除是为了不影响已经引用它的房间和历史订单
    @PatchMapping("/room-types/{roomTypeId}/status")
    public ApiResult<Void> updateRoomTypeStatus(@PathVariable Long roomTypeId,
                                                @Valid @RequestBody StatusRequest req) {
        service.updateRoomTypeStatus(roomTypeId, req.status());
        return ApiResult.ok(null);
    }

    // 查客房列表的接口
    // keyword 按房号模糊查 roomTypeId 按房型筛
    // cleanStatus 按干净还是脏筛 status 按启用还是停用筛
    // 四个条件都可以不传 传了哪个就按哪个筛
    @GetMapping("/rooms")
    public ApiResult<List<Room>> listRooms(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Long roomTypeId,
                                           @RequestParam(required = false) String cleanStatus,
                                           @RequestParam(required = false) String status) {
        return ApiResult.ok(service.listRooms(keyword, roomTypeId, cleanStatus, status));
    }

    // 新建客房的接口
    // 前端传房号楼层和所属房型过来
    // 建好之后把带编号的客房返回给前端
    @PostMapping("/rooms")
    public ApiResult<Room> createRoom(@Valid @RequestBody RoomRequest req) {
        return ApiResult.ok(service.createRoom(req));
    }

    // 修改客房房号楼层和所属房型的接口
    // 地址里面的 roomId 说明改的是哪一间房
    @PutMapping("/rooms/{roomId}")
    public ApiResult<Void> updateRoom(@PathVariable Long roomId, @Valid @RequestBody RoomRequest req) {
        service.updateRoom(roomId, req);
        return ApiResult.ok(null);
    }

    // 启用或者停用某间客房的接口
    // 停用的房间不能再安排客人入住
    // 只改状态不动房号这些基本信息
    @PatchMapping("/rooms/{roomId}/status")
    public ApiResult<Void> updateRoomStatus(@PathVariable Long roomId,
                                            @Valid @RequestBody StatusRequest req) {
        service.updateRoomStatus(roomId, req.status());
        return ApiResult.ok(null);
    }

    // 改某间客房清洁状态的接口
    // 打扫完改成干净 退房后改成脏房待打扫
    // 这个状态会影响这间房能不能直接安排入住
    @PatchMapping("/rooms/{roomId}/clean-status")
    public ApiResult<Void> updateRoomCleanStatus(@PathVariable Long roomId,
                                                 @Valid @RequestBody StatusRequest req) {
        service.updateRoomCleanStatus(roomId, req.status());
        return ApiResult.ok(null);
    }

    // 查商品列表的接口
    // keyword 可选 传了就按商品名称模糊查
    // 商品是酒店里面卖的东西 比如矿泉水和方便面
    @GetMapping("/goods")
    public ApiResult<List<Goods>> listGoods(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listGoods(keyword));
    }

    // 新建商品的接口
    // 前端传商品名称售价和库存数量过来
    // 建好之后把带编号的商品返回给前端
    @PostMapping("/goods")
    public ApiResult<Goods> createGoods(@Valid @RequestBody GoodsRequest req) {
        return ApiResult.ok(service.createGoods(req));
    }

    // 修改商品名称售价和库存数量的接口
    // 地址里面的 goodsId 说明改的是哪一件商品
    @PutMapping("/goods/{goodsId}")
    public ApiResult<Void> updateGoods(@PathVariable Long goodsId, @Valid @RequestBody GoodsRequest req) {
        service.updateGoods(goodsId, req);
        return ApiResult.ok(null);
    }

    // 上架或者下架某件商品的接口
    // 下架之后就不应该再卖这件商品了
    // 不直接删除是为了保留以前的消费记录
    @PatchMapping("/goods/{goodsId}/status")
    public ApiResult<Void> updateGoodsStatus(@PathVariable Long goodsId,
                                             @Valid @RequestBody StatusRequest req) {
        service.updateGoodsStatus(goodsId, req.status());
        return ApiResult.ok(null);
    }
}
