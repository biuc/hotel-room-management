package com.hotel.basicdata.mapper;

import com.hotel.basicdata.entity.Customer;
import com.hotel.basicdata.entity.Goods;
import com.hotel.basicdata.entity.Permission;
import com.hotel.basicdata.entity.Role;
import com.hotel.basicdata.entity.Room;
import com.hotel.basicdata.entity.RoomType;
import com.hotel.basicdata.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BasicDataMapper {

    List<SysUser> listUsers(@Param("keyword") String keyword);
    SysUser findUserById(@Param("userId") Long userId);
    int insertUser(SysUser user);
    int updateUser(SysUser user);
    int updateUserStatus(@Param("userId") Long userId, @Param("status") String status);
    List<Long> listUserRoleIds(@Param("userId") Long userId);
    int deleteUserRoles(@Param("userId") Long userId);
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    List<Role> listRoles();
    int insertRole(Role role);
    int updateRole(Role role);
    List<Long> listRolePermissionIds(@Param("roleId") Long roleId);
    int deleteRolePermissions(@Param("roleId") Long roleId);
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);

    List<Permission> listPermissions();
    int insertPermission(Permission permission);
    int updatePermission(Permission permission);

    List<Customer> listCustomers(@Param("keyword") String keyword);
    int insertCustomer(Customer customer);
    int updateCustomer(Customer customer);

    List<RoomType> listRoomTypes(@Param("keyword") String keyword);
    int insertRoomType(RoomType roomType);
    int updateRoomType(RoomType roomType);
    int updateRoomTypeStatus(@Param("roomTypeId") Long roomTypeId, @Param("status") String status);

    List<Room> listRooms(@Param("keyword") String keyword,
                         @Param("roomTypeId") Long roomTypeId,
                         @Param("cleanStatus") String cleanStatus,
                         @Param("status") String status);
    int insertRoom(Room room);
    int updateRoom(Room room);
    int updateRoomStatus(@Param("roomId") Long roomId, @Param("status") String status);
    int updateRoomCleanStatus(@Param("roomId") Long roomId, @Param("cleanStatus") String cleanStatus);

    List<Goods> listGoods(@Param("keyword") String keyword);
    int insertGoods(Goods goods);
    int updateGoods(Goods goods);
    int updateGoodsStatus(@Param("goodsId") Long goodsId, @Param("status") String status);
}
