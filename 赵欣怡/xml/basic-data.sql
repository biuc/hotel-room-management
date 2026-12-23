-- 赵欣怡（basic-data）：基础数据维护
-- 用户与权限、顾客、房型、客房、客房消费商品。
-- 设计修正：员工账号（sys_user）与顾客（customer）分开，会员等级只属于顾客；
-- 用户-角色、角色-权限均为多对多，分别用 user_role、role_permission 关联表实现。

CREATE TABLE sys_user (
    user_id       BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户编号',
    username      VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希，禁止明文',
    real_name     VARCHAR(50)  NOT NULL COMMENT '姓名',
    phone         VARCHAR(20)  NULL COMMENT '联系电话',
    status        VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '账号状态：ENABLED启用/DISABLED停用',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_sys_user_username (username),
    CONSTRAINT ck_sys_user_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB COMMENT = '系统用户（员工账号）';

CREATE TABLE role (
    role_id     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色编号',
    role_name   VARCHAR(50) NOT NULL COMMENT '角色名称',
    description VARCHAR(200) NULL COMMENT '角色说明',
    PRIMARY KEY (role_id),
    UNIQUE KEY uk_role_name (role_name)
) ENGINE = InnoDB COMMENT = '角色';

CREATE TABLE permission (
    permission_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '权限编号',
    permission_name VARCHAR(50)  NOT NULL COMMENT '权限名称',
    permission_code VARCHAR(100) NOT NULL COMMENT '权限标识，如 basic-data:user:edit',
    PRIMARY KEY (permission_id),
    UNIQUE KEY uk_permission_code (permission_code)
) ENGINE = InnoDB COMMENT = '权限';

CREATE TABLE user_role (
    user_id BIGINT NOT NULL COMMENT '用户编号',
    role_id BIGINT NOT NULL COMMENT '角色编号',
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id),
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES role (role_id)
) ENGINE = InnoDB COMMENT = '用户-角色关联（多对多）';

CREATE TABLE role_permission (
    role_id       BIGINT NOT NULL COMMENT '角色编号',
    permission_id BIGINT NOT NULL COMMENT '权限编号',
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES role (role_id),
    CONSTRAINT fk_role_permission_permission FOREIGN KEY (permission_id) REFERENCES permission (permission_id)
) ENGINE = InnoDB COMMENT = '角色-权限关联（多对多）';

CREATE TABLE customer (
    customer_id  BIGINT      NOT NULL AUTO_INCREMENT COMMENT '顾客编号',
    name         VARCHAR(50) NOT NULL COMMENT '顾客姓名',
    phone        VARCHAR(20) NOT NULL COMMENT '联系电话',
    id_card_no   VARCHAR(18) NULL COMMENT '身份证号，入住登记时填写',
    member_level VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '会员等级：NORMAL普通/SILVER银卡/GOLD金卡',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (customer_id),
    UNIQUE KEY uk_customer_phone (phone),
    UNIQUE KEY uk_customer_id_card_no (id_card_no),
    CONSTRAINT ck_customer_member_level CHECK (member_level IN ('NORMAL', 'SILVER', 'GOLD'))
) ENGINE = InnoDB COMMENT = '顾客';

CREATE TABLE room_type (
    room_type_id   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '房型编号',
    type_name      VARCHAR(50)   NOT NULL COMMENT '房型名称',
    base_price     DECIMAL(10,2) NOT NULL COMMENT '基础房价（每晚）',
    capacity       INT           NOT NULL COMMENT '可住人数',
    status         VARCHAR(20)   NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED启用/DISABLED停用',
    PRIMARY KEY (room_type_id),
    UNIQUE KEY uk_room_type_name (type_name),
    CONSTRAINT ck_room_type_base_price CHECK (base_price >= 0),
    CONSTRAINT ck_room_type_capacity CHECK (capacity > 0),
    CONSTRAINT ck_room_type_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB COMMENT = '房型';

CREATE TABLE room (
    room_id      BIGINT      NOT NULL AUTO_INCREMENT COMMENT '客房编号',
    room_no      VARCHAR(20) NOT NULL COMMENT '房号',
    floor        INT         NOT NULL COMMENT '楼层',
    room_type_id BIGINT      NOT NULL COMMENT '所属房型',
    clean_status VARCHAR(20) NOT NULL DEFAULT 'CLEAN' COMMENT '清洁状态：CLEAN净房/DIRTY脏房',
    status       VARCHAR(20) NOT NULL DEFAULT 'ENABLED' COMMENT '启用状态：ENABLED启用/DISABLED停用',
    PRIMARY KEY (room_id),
    UNIQUE KEY uk_room_no (room_no),
    KEY idx_room_type (room_type_id),
    CONSTRAINT fk_room_room_type FOREIGN KEY (room_type_id) REFERENCES room_type (room_type_id),
    CONSTRAINT ck_room_clean_status CHECK (clean_status IN ('CLEAN', 'DIRTY')),
    CONSTRAINT ck_room_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB COMMENT = '客房（占用状态由用房记录推导，不冗余存储）';

CREATE TABLE goods (
    goods_id   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '商品编号',
    goods_name VARCHAR(100)  NOT NULL COMMENT '商品名称',
    sale_price DECIMAL(10,2) NOT NULL COMMENT '销售单价',
    stock_qty  INT           NOT NULL DEFAULT 0 COMMENT '库存数量',
    status     VARCHAR(20)   NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED在售/DISABLED停售',
    PRIMARY KEY (goods_id),
    UNIQUE KEY uk_goods_name (goods_name),
    CONSTRAINT ck_goods_sale_price CHECK (sale_price >= 0),
    CONSTRAINT ck_goods_stock_qty CHECK (stock_qty >= 0),
    CONSTRAINT ck_goods_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB COMMENT = '客房消费商品';
