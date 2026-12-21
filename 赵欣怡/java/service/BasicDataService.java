package com.hotel.basicdata.service;

import com.hotel.basicdata.dto.BasicDataDtos.CustomerRequest;
import com.hotel.basicdata.dto.BasicDataDtos.GoodsRequest;
import com.hotel.basicdata.dto.BasicDataDtos.PermissionRequest;
import com.hotel.basicdata.dto.BasicDataDtos.RoleRequest;
import com.hotel.basicdata.dto.BasicDataDtos.RoomRequest;
import com.hotel.basicdata.dto.BasicDataDtos.RoomTypeRequest;
import com.hotel.basicdata.dto.BasicDataDtos.UserRequest;
import com.hotel.basicdata.entity.Customer;
import com.hotel.basicdata.entity.Goods;
import com.hotel.basicdata.entity.Permission;
import com.hotel.basicdata.entity.Role;
import com.hotel.basicdata.entity.Room;
import com.hotel.basicdata.entity.RoomType;
import com.hotel.basicdata.entity.SysUser;
import com.hotel.basicdata.mapper.BasicDataMapper;
import com.hotel.common.exception.BusinessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Set;

/**
 * 基础数据维护（赵欣怡）：用户与权限、顾客、房型、客房、商品。
 * 删除一律用停用代替，避免破坏被业务记录引用的历史主数据。
 */
@Service
public class BasicDataService {

    private static final Set<String> ENABLED_DISABLED = Set.of("ENABLED", "DISABLED");
    private static final Set<String> MEMBER_LEVELS = Set.of("NORMAL", "SILVER", "GOLD");
    private static final Set<String> CLEAN_STATUSES = Set.of("CLEAN", "DIRTY");

    private final BasicDataMapper mapper;

    public BasicDataService(BasicDataMapper mapper) {
        this.mapper = mapper;
    }

    // ---- 用户与权限 ----

    public List<SysUser> listUsers(String keyword) {
        return mapper.listUsers(keyword);
    }

    public SysUser createUser(UserRequest req) {
        if (req.password() == null || req.password().isBlank()) {
            throw new BusinessException("新建用户必须设置密码");
        }
        SysUser user = new SysUser();
        user.setUsername(req.username());
        user.setPasswordHash(hashPassword(req.password()));
        user.setRealName(req.realName());
        user.setPhone(req.phone());
        insert(() -> mapper.insertUser(user), "账号已存在");
        user.setPasswordHash(null);
        return user;
    }

    public void updateUser(Long userId, UserRequest req) {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUsername(req.username());
        user.setRealName(req.realName());
        user.setPhone(req.phone());
        if (req.password() != null && !req.password().isBlank()) {
            user.setPasswordHash(hashPassword(req.password()));
        }
        update(() -> mapper.updateUser(user), "账号已存在");
    }

    public void updateUserStatus(Long userId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateUserStatus(userId, status), "用户不存在");
    }

    public List<Long> listUserRoleIds(Long userId) {
        return mapper.listUserRoleIds(userId);
    }

    @Transactional
    public void assignUserRoles(Long userId, List<Long> roleIds) {
        mapper.deleteUserRoles(userId);
        roleIds.stream().distinct().forEach(roleId -> mapper.insertUserRole(userId, roleId));
    }

    public List<Role> listRoles() {
        return mapper.listRoles();
    }

    public Role createRole(RoleRequest req) {
        Role role = new Role();
        role.setRoleName(req.roleName());
        role.setDescription(req.description());
        insert(() -> mapper.insertRole(role), "角色名称已存在");
        return role;
    }

    public void updateRole(Long roleId, RoleRequest req) {
        Role role = new Role();
        role.setRoleId(roleId);
        role.setRoleName(req.roleName());
        role.setDescription(req.description());
        update(() -> mapper.updateRole(role), "角色名称已存在");
    }

    public List<Long> listRolePermissionIds(Long roleId) {
        return mapper.listRolePermissionIds(roleId);
    }

    @Transactional
    public void assignRolePermissions(Long roleId, List<Long> permissionIds) {
        mapper.deleteRolePermissions(roleId);
        permissionIds.stream().distinct()
                .forEach(permissionId -> mapper.insertRolePermission(roleId, permissionId));
    }

    public List<Permission> listPermissions() {
        return mapper.listPermissions();
    }

    public Permission createPermission(PermissionRequest req) {
        Permission permission = new Permission();
        permission.setPermissionName(req.permissionName());
        permission.setPermissionCode(req.permissionCode());
        insert(() -> mapper.insertPermission(permission), "权限标识已存在");
        return permission;
    }

    public void updatePermission(Long permissionId, PermissionRequest req) {
        Permission permission = new Permission();
        permission.setPermissionId(permissionId);
        permission.setPermissionName(req.permissionName());
        permission.setPermissionCode(req.permissionCode());
        update(() -> mapper.updatePermission(permission), "权限标识已存在");
    }

    // ---- 顾客 ----

    public List<Customer> listCustomers(String keyword) {
        return mapper.listCustomers(keyword);
    }

    public Customer createCustomer(CustomerRequest req) {
        Customer customer = toCustomer(null, req);
        insert(() -> mapper.insertCustomer(customer), "手机号或身份证号已存在");
        return customer;
    }

    public void updateCustomer(Long customerId, CustomerRequest req) {
        update(() -> mapper.updateCustomer(toCustomer(customerId, req)), "手机号或身份证号已存在");
    }

    private Customer toCustomer(Long customerId, CustomerRequest req) {
        if (!MEMBER_LEVELS.contains(req.memberLevel())) {
            throw new BusinessException("会员等级不合法");
        }
        Customer customer = new Customer();
        customer.setCustomerId(customerId);
        customer.setName(req.name());
        customer.setPhone(req.phone());
        customer.setIdCardNo(req.idCardNo());
        customer.setMemberLevel(req.memberLevel());
        return customer;
    }

    // ---- 房型与客房 ----

    public List<RoomType> listRoomTypes(String keyword) {
        return mapper.listRoomTypes(keyword);
    }

    public RoomType createRoomType(RoomTypeRequest req) {
        RoomType roomType = toRoomType(null, req);
        insert(() -> mapper.insertRoomType(roomType), "房型名称已存在");
        return roomType;
    }

    public void updateRoomType(Long roomTypeId, RoomTypeRequest req) {
        update(() -> mapper.updateRoomType(toRoomType(roomTypeId, req)), "房型名称已存在");
    }

    public void updateRoomTypeStatus(Long roomTypeId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateRoomTypeStatus(roomTypeId, status), "房型不存在");
    }

    private RoomType toRoomType(Long roomTypeId, RoomTypeRequest req) {
        RoomType roomType = new RoomType();
        roomType.setRoomTypeId(roomTypeId);
        roomType.setTypeName(req.typeName());
        roomType.setBasePrice(req.basePrice());
        roomType.setCapacity(req.capacity());
        return roomType;
    }

    public List<Room> listRooms(String keyword, Long roomTypeId, String cleanStatus, String status) {
        return mapper.listRooms(keyword, roomTypeId, cleanStatus, status);
    }

    public Room createRoom(RoomRequest req) {
        Room room = toRoom(null, req);
        insert(() -> mapper.insertRoom(room), "房号已存在");
        return room;
    }

    public void updateRoom(Long roomId, RoomRequest req) {
        update(() -> mapper.updateRoom(toRoom(roomId, req)), "房号已存在");
    }

    public void updateRoomStatus(Long roomId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateRoomStatus(roomId, status), "客房不存在");
    }

    public void updateRoomCleanStatus(Long roomId, String cleanStatus) {
        if (!CLEAN_STATUSES.contains(cleanStatus)) {
            throw new BusinessException("清洁状态不合法");
        }
        requireUpdated(mapper.updateRoomCleanStatus(roomId, cleanStatus), "客房不存在");
    }

    private Room toRoom(Long roomId, RoomRequest req) {
        Room room = new Room();
        room.setRoomId(roomId);
        room.setRoomNo(req.roomNo());
        room.setFloor(req.floor());
        room.setRoomTypeId(req.roomTypeId());
        return room;
    }

    // ---- 商品 ----

    public List<Goods> listGoods(String keyword) {
        return mapper.listGoods(keyword);
    }

    public Goods createGoods(GoodsRequest req) {
        Goods goods = toGoods(null, req);
        insert(() -> mapper.insertGoods(goods), "商品名称已存在");
        return goods;
    }

    public void updateGoods(Long goodsId, GoodsRequest req) {
        update(() -> mapper.updateGoods(toGoods(goodsId, req)), "商品名称已存在");
    }

    public void updateGoodsStatus(Long goodsId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateGoodsStatus(goodsId, status), "商品不存在");
    }

    private Goods toGoods(Long goodsId, GoodsRequest req) {
        Goods goods = new Goods();
        goods.setGoodsId(goodsId);
        goods.setGoodsName(req.goodsName());
        goods.setSalePrice(req.salePrice());
        goods.setStockQty(req.stockQty());
        return goods;
    }

    // ---- 工具 ----

    private void requireStatus(String status) {
        if (!ENABLED_DISABLED.contains(status)) {
            throw new BusinessException("状态不合法");
        }
    }

    private void requireUpdated(int rows, String message) {
        if (rows == 0) {
            throw new BusinessException(404, message);
        }
    }

    private void insert(Runnable action, String duplicateMessage) {
        try {
            action.run();
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, duplicateMessage);
        }
    }

    private void update(java.util.function.IntSupplier action, String duplicateMessage) {
        try {
            requireUpdated(action.getAsInt(), "记录不存在");
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, duplicateMessage);
        }
    }

    /** PBKDF2 密码哈希，格式 pbkdf2$迭代次数$salt$hash，明文不落库。 */
    static String hashPassword(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            int iterations = 120_000;
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            Base64.Encoder encoder = Base64.getEncoder();
            return "pbkdf2$" + iterations + "$" + encoder.encodeToString(salt)
                    + "$" + encoder.encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("密码哈希失败", e);
        }
    }
}
