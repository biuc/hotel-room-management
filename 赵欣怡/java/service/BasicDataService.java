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
// 这个类是基础数据模块的业务层
// 接口层接到的请求最后都到这里来做真正的业务判断
// 比如密码不能为空 状态只能是那几个固定值 重复数据要拦下来
// 判断都通过之后才调用 Mapper 去读写数据库
// 这里不直接写 SQL 写 SQL 的事交给 Mapper 的 XML 文件
@Service
public class BasicDataService {

    // 下面三个集合是各种状态字段允许取的值
    // 先把合法值列死 后面校验时只要看传进来的值在不在集合里面
    // 这样前端就算传了乱七八糟的状态也会被拦下来进不了数据库
    private static final Set<String> ENABLED_DISABLED = Set.of("ENABLED", "DISABLED");
    private static final Set<String> MEMBER_LEVELS = Set.of("NORMAL", "SILVER", "GOLD");
    private static final Set<String> CLEAN_STATUSES = Set.of("CLEAN", "DIRTY");

    // mapper 是数据库操作对象 本类所有查和改最后都靠它落到数据库
    // 用 final 是为了让这个引用定下来之后不再被换掉
    private final BasicDataMapper mapper;

    // 构造方法由 Spring 在启动时自动调用
    // Spring 会把准备好的 BasicDataMapper 传进来给这个类用
    public BasicDataService(BasicDataMapper mapper) {
        this.mapper = mapper;
    }

    // ---- 用户与权限 ----

    // 查用户列表 直接转交 Mapper 去查
    // keyword 为空时 Mapper 那边就不加搜索条件 返回全部用户
    // 查出来的结果里面不带密码哈希 避免把敏感信息发给前端
    public List<SysUser> listUsers(String keyword) {
        return mapper.listUsers(keyword);
    }

    // 新建用户 先校验再组装对象最后入库
    // 密码单独处理 因为新建用户没有密码以后就没法登录
    public SysUser createUser(UserRequest req) {
        // 新建用户时密码是必填的 没填或者全是空格都直接拦下来
        if (req.password() == null || req.password().isBlank()) {
            throw new BusinessException("新建用户必须设置密码");
        }
        SysUser user = new SysUser();
        user.setUsername(req.username());
        // 密码先算成哈希再放进对象 数据库里面存的只有哈希
        user.setPasswordHash(hashPassword(req.password()));
        user.setRealName(req.realName());
        user.setPhone(req.phone());
        // 入库时如果账号和已有用户重复 会在这里被翻译成账号已存在的提示
        insert(() -> mapper.insertUser(user), "账号已存在");
        // 返回给前端之前把哈希清掉 哈希也不应该发到前端去
        user.setPasswordHash(null);
        return user;
    }

    // 修改用户资料 把前端传来的新资料组装成用户对象
    // 密码是可选的 填了才改 没填就保留原来的密码
    public void updateUser(Long userId, UserRequest req) {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setUsername(req.username());
        user.setRealName(req.realName());
        user.setPhone(req.phone());
        // 修改时只有真的填了新密码才重新算哈希
        // 没填就让哈希保持空 Mapper 那边看到空就不会动原来的密码
        if (req.password() != null && !req.password().isBlank()) {
            user.setPasswordHash(hashPassword(req.password()));
        }
        update(() -> mapper.updateUser(user), "账号已存在");
    }

    // 启用或者停用用户
    // 先校验状态值合不合法 再去改数据库
    // 改完还要确认真的改到了一行 不然说明这个用户根本不存在
    public void updateUserStatus(Long userId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateUserStatus(userId, status), "用户不存在");
    }

    // 查某个用户拥有的全部角色编号
    // 前端打开分配角色的弹窗时靠它回显已经勾上的角色
    public List<Long> listUserRoleIds(Long userId) {
        return mapper.listUserRoleIds(userId);
    }

    // 给用户重新分配角色 用的是先删光再逐个插入的办法
    // 这样不管原来有几个角色 最后剩下的正好是这次传进来的这一组
    // Transactional 表示这几步要么全部成功要么全部回滚
    // 不然删到一半失败的话用户会变成一个角色都没有
    @Transactional
    public void assignUserRoles(Long userId, List<Long> roleIds) {
        // 先把这个用户原来的角色关系全部删掉
        mapper.deleteUserRoles(userId);
        // 再把这次传进来的角色逐个插回去 distinct 是先去掉重复编号
        // 免得同一个角色插两次撞上主键报错
        roleIds.stream().distinct().forEach(roleId -> mapper.insertUserRole(userId, roleId));
    }

    // 查全部角色 直接转交 Mapper
    // 角色数量一般不多 所以不做搜索也不做分页
    public List<Role> listRoles() {
        return mapper.listRoles();
    }

    // 新建角色 把名称和说明组装成对象再入库
    // 角色名称在数据库里面不能重复 重复了会被拦下来
    public Role createRole(RoleRequest req) {
        Role role = new Role();
        role.setRoleName(req.roleName());
        role.setDescription(req.description());
        insert(() -> mapper.insertRole(role), "角色名称已存在");
        return role;
    }

    // 修改角色名称和说明
    // 改完确认真的改到了一行 名称和别的角色撞了也会被拦下来
    public void updateRole(Long roleId, RoleRequest req) {
        Role role = new Role();
        role.setRoleId(roleId);
        role.setRoleName(req.roleName());
        role.setDescription(req.description());
        update(() -> mapper.updateRole(role), "角色名称已存在");
    }

    // 查某个角色拥有的全部权限编号
    // 前端打开分配权限的弹窗时靠它回显已经勾上的权限
    public List<Long> listRolePermissionIds(Long roleId) {
        return mapper.listRolePermissionIds(roleId);
    }

    // 给角色重新分配权限 同样是先删光再逐个插入
    // Transactional 保证删和插要么全部成功要么全部回滚
    // 不然中途失败会让角色的权限变得残缺不全
    @Transactional
    public void assignRolePermissions(Long roleId, List<Long> permissionIds) {
        // 先把这个角色原来的权限关系全部删掉
        mapper.deleteRolePermissions(roleId);
        permissionIds.stream().distinct()
                .forEach(permissionId -> mapper.insertRolePermission(roleId, permissionId));
    }

    // 查全部权限 直接转交 Mapper
    // 前端列出可选权限和权限管理表格都用它
    public List<Permission> listPermissions() {
        return mapper.listPermissions();
    }

    // 新建权限 把名称和标识组装成对象再入库
    // 权限标识是程序判断时认的那个值 所以不能和已有的重复
    public Permission createPermission(PermissionRequest req) {
        Permission permission = new Permission();
        permission.setPermissionName(req.permissionName());
        permission.setPermissionCode(req.permissionCode());
        insert(() -> mapper.insertPermission(permission), "权限标识已存在");
        return permission;
    }

    // 修改权限名称和标识
    // 标识改成和别的权限一样会被拦下来
    public void updatePermission(Long permissionId, PermissionRequest req) {
        Permission permission = new Permission();
        permission.setPermissionId(permissionId);
        permission.setPermissionName(req.permissionName());
        permission.setPermissionCode(req.permissionCode());
        update(() -> mapper.updatePermission(permission), "权限标识已存在");
    }

    // ---- 顾客 ----

    // 查顾客列表 直接转交 Mapper
    // keyword 传了就按姓名或者手机号模糊查
    public List<Customer> listCustomers(String keyword) {
        return mapper.listCustomers(keyword);
    }

    // 新建顾客 先把请求转成顾客对象再入库
    // 手机号和身份证号不能和已有顾客重复
    public Customer createCustomer(CustomerRequest req) {
        Customer customer = toCustomer(null, req);
        insert(() -> mapper.insertCustomer(customer), "手机号或身份证号已存在");
        return customer;
    }

    // 修改顾客档案
    // 转换和校验都复用下面那个组装方法 保证新建和修改口径一致
    public void updateCustomer(Long customerId, CustomerRequest req) {
        update(() -> mapper.updateCustomer(toCustomer(customerId, req)), "手机号或身份证号已存在");
    }

    // 把前端传来的顾客请求组装成顾客对象 新建和修改共用
    // customerId 新建时传空 修改时传要改的那位顾客的编号
    // 组装之前先校验会员等级 只能是普通银卡金卡这三种
    private Customer toCustomer(Long customerId, CustomerRequest req) {
        // 会员等级不在普通银卡金卡里面就直接拦下来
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

    // 查房型列表 直接转交 Mapper
    // keyword 传了就按房型名称模糊查
    public List<RoomType> listRoomTypes(String keyword) {
        return mapper.listRoomTypes(keyword);
    }

    // 新建房型 先组装对象再入库
    // 房型名称不能和已有的重复
    public RoomType createRoomType(RoomTypeRequest req) {
        RoomType roomType = toRoomType(null, req);
        insert(() -> mapper.insertRoomType(roomType), "房型名称已存在");
        return roomType;
    }

    // 修改房型名称价格和可住人数
    // 组装复用下面那个方法 保证新建和修改口径一致
    public void updateRoomType(Long roomTypeId, RoomTypeRequest req) {
        update(() -> mapper.updateRoomType(toRoomType(roomTypeId, req)), "房型名称已存在");
    }

    // 启用或者停用房型
    // 先校验状态值 再改数据库 最后确认真的改到了一行
    public void updateRoomTypeStatus(Long roomTypeId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateRoomTypeStatus(roomTypeId, status), "房型不存在");
    }

    // 把房型请求组装成房型对象 新建和修改共用
    // roomTypeId 新建时传空 修改时传要改的那种房型的编号
    private RoomType toRoomType(Long roomTypeId, RoomTypeRequest req) {
        RoomType roomType = new RoomType();
        roomType.setRoomTypeId(roomTypeId);
        roomType.setTypeName(req.typeName());
        roomType.setBasePrice(req.basePrice());
        roomType.setCapacity(req.capacity());
        return roomType;
    }

    // 查客房列表 四个筛选条件原样转交 Mapper
    // keyword 按房号查 roomTypeId 按房型筛
    // cleanStatus 和 status 分别筛清洁状态和启用状态
    public List<Room> listRooms(String keyword, Long roomTypeId, String cleanStatus, String status) {
        return mapper.listRooms(keyword, roomTypeId, cleanStatus, status);
    }

    // 新建客房 先组装对象再入库
    // 房号不能和已有的房间重复
    public Room createRoom(RoomRequest req) {
        Room room = toRoom(null, req);
        insert(() -> mapper.insertRoom(room), "房号已存在");
        return room;
    }

    // 修改客房房号楼层和所属房型
    // 房号改成和别的房间一样会被拦下来
    public void updateRoom(Long roomId, RoomRequest req) {
        update(() -> mapper.updateRoom(toRoom(roomId, req)), "房号已存在");
    }

    // 启用或者停用客房
    // 先校验状态值 再改数据库 最后确认真的改到了一行
    public void updateRoomStatus(Long roomId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateRoomStatus(roomId, status), "客房不存在");
    }

    // 改客房的清洁状态
    // 清洁状态只能是干净或者脏房 传别的值直接拦下来
    // 改完确认真的改到了一行 不然说明这间房不存在
    public void updateRoomCleanStatus(Long roomId, String cleanStatus) {
        // 清洁状态不是干净也不是脏房就直接拦下来
        if (!CLEAN_STATUSES.contains(cleanStatus)) {
            throw new BusinessException("清洁状态不合法");
        }
        requireUpdated(mapper.updateRoomCleanStatus(roomId, cleanStatus), "客房不存在");
    }

    // 把客房请求组装成客房对象 新建和修改共用
    // roomId 新建时传空 修改时传要改的那间房的编号
    // 清洁状态和启用状态不在这里设置 它们有单独的接口去改
    private Room toRoom(Long roomId, RoomRequest req) {
        Room room = new Room();
        room.setRoomId(roomId);
        room.setRoomNo(req.roomNo());
        room.setFloor(req.floor());
        room.setRoomTypeId(req.roomTypeId());
        return room;
    }

    // ---- 商品 ----

    // 查商品列表 直接转交 Mapper
    // keyword 传了就按商品名称模糊查
    public List<Goods> listGoods(String keyword) {
        return mapper.listGoods(keyword);
    }

    // 新建商品 先组装对象再入库
    // 商品名称不能和已有的重复
    public Goods createGoods(GoodsRequest req) {
        Goods goods = toGoods(null, req);
        insert(() -> mapper.insertGoods(goods), "商品名称已存在");
        return goods;
    }

    // 修改商品名称售价和库存数量
    // 名称改成和别的商品一样会被拦下来
    public void updateGoods(Long goodsId, GoodsRequest req) {
        update(() -> mapper.updateGoods(toGoods(goodsId, req)), "商品名称已存在");
    }

    // 上架或者下架商品
    // 先校验状态值 再改数据库 最后确认真的改到了一行
    public void updateGoodsStatus(Long goodsId, String status) {
        requireStatus(status);
        requireUpdated(mapper.updateGoodsStatus(goodsId, status), "商品不存在");
    }

    // 把商品请求组装成商品对象 新建和修改共用
    // goodsId 新建时传空 修改时传要改的那件商品的编号
    private Goods toGoods(Long goodsId, GoodsRequest req) {
        Goods goods = new Goods();
        goods.setGoodsId(goodsId);
        goods.setGoodsName(req.goodsName());
        goods.setSalePrice(req.salePrice());
        goods.setStockQty(req.stockQty());
        return goods;
    }

    // ---- 工具 ----

    // 校验启用停用这类状态值合不合法
    // 不在允许集合里面的值直接抛业务异常
    // 这样脏数据就进不了数据库 后面判断状态时也不用防各种怪值
    private void requireStatus(String status) {
        // 状态不是启用也不是停用就直接拦下来
        if (!ENABLED_DISABLED.contains(status)) {
            throw new BusinessException("状态不合法");
        }
    }

    // 确认刚才的更新真的改到了数据
    // 影响行数是零说明要改的那条记录根本不存在
    // 这时候抛带 404 的业务异常告诉前端记录不存在
    private void requireUpdated(int rows, String message) {
        // 一行都没改到说明这条记录不存在
        if (rows == 0) {
            throw new BusinessException(404, message);
        }
    }

    // 统一处理新增操作 把重复数据的数据库报错翻译成人话
    // 数据库发现唯一字段重复时会抛 DuplicateKeyException
    // 这里把它换成带 409 的业务异常和具体的重复提示
    // 这样前端看到的是账号已存在这种能看懂的话 而不是一串数据库报错
    private void insert(Runnable action, String duplicateMessage) {
        try {
            action.run();
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, duplicateMessage);
        }
    }

    // 统一处理修改操作 和上面新增的道理一样
    // 先执行更新并确认改到了行 再把重复报错翻译成具体的重复提示
    private void update(java.util.function.IntSupplier action, String duplicateMessage) {
        try {
            requireUpdated(action.getAsInt(), "记录不存在");
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, duplicateMessage);
        }
    }

    /** PBKDF2 密码哈希，格式 pbkdf2$迭代次数$salt$hash，明文不落库。 */
    // 把明文密码算成哈希值再存进数据库 明文永远不落库
    // 就算数据库被人拖走 拿到的也只是哈希 反推不出原密码
    // 下面几行是具体的计算步骤
    static String hashPassword(String password) {
        try {
            // 先生成一段随机盐 每个用户用的盐都不一样
            // 这样就算两个用户密码相同 算出来的哈希也不一样
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            // 迭代次数定得比较高 是为了让暴力破解算起来很慢
            int iterations = 120_000;
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            Base64.Encoder encoder = Base64.getEncoder();
            // 最后把算法名迭代次数盐和哈希拼成一串存进数据库
            // 以后校验密码时把这串拆开就能按同样的参数再算一遍比对
            return "pbkdf2$" + iterations + "$" + encoder.encodeToString(salt)
                    + "$" + encoder.encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("密码哈希失败", e);
        }
    }
}
