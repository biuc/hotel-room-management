package com.hotel.basicdata.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** 基础数据模块请求 DTO 集合，校验规则与数据库约束保持一致。 */
public final class BasicDataDtos {

    private BasicDataDtos() {
    }

    public record UserRequest(
            @NotBlank @Size(max = 50) String username,
            @Pattern(regexp = "^$|^.{6,100}$", message = "密码至少 6 位") String password,
            @NotBlank @Size(max = 50) String realName,
            @Size(max = 20) String phone) {
    }

    public record RoleRequest(
            @NotBlank @Size(max = 50) String roleName,
            @Size(max = 200) String description) {
    }

    public record PermissionRequest(
            @NotBlank @Size(max = 50) String permissionName,
            @NotBlank @Size(max = 100) String permissionCode) {
    }

    public record CustomerRequest(
            @NotBlank @Size(max = 50) String name,
            @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确") String phone,
            @Size(max = 18) String idCardNo,
            @NotBlank String memberLevel) {
    }

    public record RoomTypeRequest(
            @NotBlank @Size(max = 50) String typeName,
            @NotNull @DecimalMin("0") BigDecimal basePrice,
            @NotNull @Positive Integer capacity) {
    }

    public record RoomRequest(
            @NotBlank @Size(max = 20) String roomNo,
            @NotNull Integer floor,
            @NotNull Long roomTypeId) {
    }

    public record GoodsRequest(
            @NotBlank @Size(max = 100) String goodsName,
            @NotNull @DecimalMin("0") BigDecimal salePrice,
            @NotNull @DecimalMin("0") Integer stockQty) {
    }

    public record StatusRequest(@NotBlank String status) {
    }

    public record IdsRequest(@NotNull List<Long> ids) {
    }
}
