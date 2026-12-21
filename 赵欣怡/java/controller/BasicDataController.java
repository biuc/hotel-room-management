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
@RestController
@RequestMapping("/api/basic-data")
public class BasicDataController {

    private final BasicDataService service;

    public BasicDataController(BasicDataService service) {
        this.service = service;
    }

    @GetMapping("/users")
    public ApiResult<List<SysUser>> listUsers(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listUsers(keyword));
    }

    @PostMapping("/users")
    public ApiResult<SysUser> createUser(@Valid @RequestBody UserRequest req) {
        return ApiResult.ok(service.createUser(req));
    }

    @PutMapping("/users/{userId}")
    public ApiResult<Void> updateUser(@PathVariable Long userId, @Valid @RequestBody UserRequest req) {
        service.updateUser(userId, req);
        return ApiResult.ok(null);
    }

    @PatchMapping("/users/{userId}/status")
    public ApiResult<Void> updateUserStatus(@PathVariable Long userId,
                                            @Valid @RequestBody StatusRequest req) {
        service.updateUserStatus(userId, req.status());
        return ApiResult.ok(null);
    }

    @GetMapping("/users/{userId}/roles")
    public ApiResult<List<Long>> listUserRoles(@PathVariable Long userId) {
        return ApiResult.ok(service.listUserRoleIds(userId));
    }

    @PutMapping("/users/{userId}/roles")
    public ApiResult<Void> assignUserRoles(@PathVariable Long userId,
                                           @Valid @RequestBody IdsRequest req) {
        service.assignUserRoles(userId, req.ids());
        return ApiResult.ok(null);
    }

    @GetMapping("/roles")
    public ApiResult<List<Role>> listRoles() {
        return ApiResult.ok(service.listRoles());
    }

    @PostMapping("/roles")
    public ApiResult<Role> createRole(@Valid @RequestBody RoleRequest req) {
        return ApiResult.ok(service.createRole(req));
    }

    @PutMapping("/roles/{roleId}")
    public ApiResult<Void> updateRole(@PathVariable Long roleId, @Valid @RequestBody RoleRequest req) {
        service.updateRole(roleId, req);
        return ApiResult.ok(null);
    }

    @GetMapping("/roles/{roleId}/permissions")
    public ApiResult<List<Long>> listRolePermissions(@PathVariable Long roleId) {
        return ApiResult.ok(service.listRolePermissionIds(roleId));
    }

    @PutMapping("/roles/{roleId}/permissions")
    public ApiResult<Void> assignRolePermissions(@PathVariable Long roleId,
                                                 @Valid @RequestBody IdsRequest req) {
        service.assignRolePermissions(roleId, req.ids());
        return ApiResult.ok(null);
    }

    @GetMapping("/permissions")
    public ApiResult<List<Permission>> listPermissions() {
        return ApiResult.ok(service.listPermissions());
    }

    @PostMapping("/permissions")
    public ApiResult<Permission> createPermission(@Valid @RequestBody PermissionRequest req) {
        return ApiResult.ok(service.createPermission(req));
    }

    @PutMapping("/permissions/{permissionId}")
    public ApiResult<Void> updatePermission(@PathVariable Long permissionId,
                                            @Valid @RequestBody PermissionRequest req) {
        service.updatePermission(permissionId, req);
        return ApiResult.ok(null);
    }

    @GetMapping("/customers")
    public ApiResult<List<Customer>> listCustomers(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listCustomers(keyword));
    }

    @PostMapping("/customers")
    public ApiResult<Customer> createCustomer(@Valid @RequestBody CustomerRequest req) {
        return ApiResult.ok(service.createCustomer(req));
    }

    @PutMapping("/customers/{customerId}")
    public ApiResult<Void> updateCustomer(@PathVariable Long customerId,
                                          @Valid @RequestBody CustomerRequest req) {
        service.updateCustomer(customerId, req);
        return ApiResult.ok(null);
    }

    @GetMapping("/room-types")
    public ApiResult<List<RoomType>> listRoomTypes(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listRoomTypes(keyword));
    }

    @PostMapping("/room-types")
    public ApiResult<RoomType> createRoomType(@Valid @RequestBody RoomTypeRequest req) {
        return ApiResult.ok(service.createRoomType(req));
    }

    @PutMapping("/room-types/{roomTypeId}")
    public ApiResult<Void> updateRoomType(@PathVariable Long roomTypeId,
                                          @Valid @RequestBody RoomTypeRequest req) {
        service.updateRoomType(roomTypeId, req);
        return ApiResult.ok(null);
    }

    @PatchMapping("/room-types/{roomTypeId}/status")
    public ApiResult<Void> updateRoomTypeStatus(@PathVariable Long roomTypeId,
                                                @Valid @RequestBody StatusRequest req) {
        service.updateRoomTypeStatus(roomTypeId, req.status());
        return ApiResult.ok(null);
    }

    @GetMapping("/rooms")
    public ApiResult<List<Room>> listRooms(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Long roomTypeId,
                                           @RequestParam(required = false) String cleanStatus,
                                           @RequestParam(required = false) String status) {
        return ApiResult.ok(service.listRooms(keyword, roomTypeId, cleanStatus, status));
    }

    @PostMapping("/rooms")
    public ApiResult<Room> createRoom(@Valid @RequestBody RoomRequest req) {
        return ApiResult.ok(service.createRoom(req));
    }

    @PutMapping("/rooms/{roomId}")
    public ApiResult<Void> updateRoom(@PathVariable Long roomId, @Valid @RequestBody RoomRequest req) {
        service.updateRoom(roomId, req);
        return ApiResult.ok(null);
    }

    @PatchMapping("/rooms/{roomId}/status")
    public ApiResult<Void> updateRoomStatus(@PathVariable Long roomId,
                                            @Valid @RequestBody StatusRequest req) {
        service.updateRoomStatus(roomId, req.status());
        return ApiResult.ok(null);
    }

    @PatchMapping("/rooms/{roomId}/clean-status")
    public ApiResult<Void> updateRoomCleanStatus(@PathVariable Long roomId,
                                                 @Valid @RequestBody StatusRequest req) {
        service.updateRoomCleanStatus(roomId, req.status());
        return ApiResult.ok(null);
    }

    @GetMapping("/goods")
    public ApiResult<List<Goods>> listGoods(@RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.listGoods(keyword));
    }

    @PostMapping("/goods")
    public ApiResult<Goods> createGoods(@Valid @RequestBody GoodsRequest req) {
        return ApiResult.ok(service.createGoods(req));
    }

    @PutMapping("/goods/{goodsId}")
    public ApiResult<Void> updateGoods(@PathVariable Long goodsId, @Valid @RequestBody GoodsRequest req) {
        service.updateGoods(goodsId, req);
        return ApiResult.ok(null);
    }

    @PatchMapping("/goods/{goodsId}/status")
    public ApiResult<Void> updateGoodsStatus(@PathVariable Long goodsId,
                                             @Valid @RequestBody StatusRequest req) {
        service.updateGoodsStatus(goodsId, req.status());
        return ApiResult.ok(null);
    }
}
