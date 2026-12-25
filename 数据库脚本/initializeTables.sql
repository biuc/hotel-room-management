-- 宾馆客房管理系统数据库初始化（总文件）
-- 由六位组员各自的 SQL 片段按功能顺序拼装而成：
-- 基础数据 -> 客房预定 -> 前台管理 -> 房间处理 -> 房价与查询 -> 统计与投诉
-- 执行前先建库：CREATE DATABASE hotel_room_management DEFAULT CHARACTER SET utf8mb4;
-- 然后：mysql -u root -p hotel_room_management < 数据库脚本/initializeTables.sql
-- 初始数据见 数据库脚本/seed.sql，设计说明见 docs/database-design.md。

SET NAMES utf8mb4;

-- ===== 赵欣怡（basic-data）=====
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

-- ===== 程浩然（reservation）=====
-- 程浩然（reservation）：客房预定
-- 预订按房型锁定数量（room_count），不锁定具体房号，到店入住时再分配客房。
-- hold_deadline 为保留截止时间：概念设计中是派生属性，物理设计中落库保存，
-- 便于超时自动取消任务按索引扫描；默认值由程序按计划到店时间计算后写入。

CREATE TABLE reservation (
    reservation_id   BIGINT      NOT NULL AUTO_INCREMENT COMMENT '预订编号',
    customer_id      BIGINT      NOT NULL COMMENT '预订人（顾客）',
    room_type_id     BIGINT      NOT NULL COMMENT '预订房型',
    room_count       INT         NOT NULL DEFAULT 1 COMMENT '预订房间数量',
    planned_check_in DATETIME    NOT NULL COMMENT '计划到店时间',
    planned_check_out DATETIME   NOT NULL COMMENT '计划离店时间',
    hold_deadline    DATETIME    NOT NULL COMMENT '保留截止时间，超时未入住自动取消',
    status           VARCHAR(20) NOT NULL DEFAULT 'BOOKED' COMMENT '状态：BOOKED已预订/CHECKED_IN已入住/CANCELLED已取消/EXPIRED超时取消',
    created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (reservation_id),
    KEY idx_reservation_customer (customer_id),
    KEY idx_reservation_type_time (room_type_id, planned_check_in, planned_check_out),
    KEY idx_reservation_expire (status, hold_deadline),
    CONSTRAINT fk_reservation_customer FOREIGN KEY (customer_id) REFERENCES customer (customer_id),
    CONSTRAINT fk_reservation_room_type FOREIGN KEY (room_type_id) REFERENCES room_type (room_type_id),
    CONSTRAINT ck_reservation_room_count CHECK (room_count > 0),
    CONSTRAINT ck_reservation_time CHECK (planned_check_out > planned_check_in),
    CONSTRAINT ck_reservation_status CHECK (status IN ('BOOKED', 'CHECKED_IN', 'CANCELLED', 'EXPIRED'))
) ENGINE = InnoDB COMMENT = '预订单';

-- ===== 邹文豪（front-desk）=====
-- 邹文豪（front-desk）：前台管理
-- 入住单、用房记录（换房靠结束旧记录+新增新记录实现）、消费明细、收退款流水。
-- 收退款流水可挂入住单，也可只挂预订单（预订押金/取消退款），二者至少挂一个。
-- 金额口径：amount 恒为正数，方向由 payment_type 决定；
-- 营业额只统计 SETTLEMENT（结算收款）减 REFUND（退款），押金/预收款及其退回不计营业额；退房结算按应收全额记 SETTLEMENT。

CREATE TABLE check_in (
    check_in_id       BIGINT        NOT NULL AUTO_INCREMENT COMMENT '入住单号',
    customer_id       BIGINT        NOT NULL COMMENT '入住顾客（登记人）',
    reservation_id    BIGINT        NULL COMMENT '关联预订单，非预订入住为空',
    check_in_time     DATETIME      NOT NULL COMMENT '实际入住时间',
    expected_check_out DATETIME     NOT NULL COMMENT '预计离店时间',
    actual_check_out  DATETIME      NULL COMMENT '实际退房时间',
    status            VARCHAR(20)   NOT NULL DEFAULT 'STAYING' COMMENT '状态：STAYING在住/CHECKED_OUT已退房',
    settlement_amount DECIMAL(10,2) NULL COMMENT '结算金额，退房结算时由房费+消费汇总后落库（历史快照）',
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (check_in_id),
    KEY idx_check_in_customer (customer_id),
    KEY idx_check_in_reservation (reservation_id),
    KEY idx_check_in_status (status),
    CONSTRAINT fk_check_in_customer FOREIGN KEY (customer_id) REFERENCES customer (customer_id),
    CONSTRAINT fk_check_in_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (reservation_id),
    CONSTRAINT ck_check_in_time CHECK (expected_check_out > check_in_time),
    CONSTRAINT ck_check_in_status CHECK (status IN ('STAYING', 'CHECKED_OUT')),
    CONSTRAINT ck_check_in_settlement CHECK (settlement_amount IS NULL OR settlement_amount >= 0)
) ENGINE = InnoDB COMMENT = '入住单';

CREATE TABLE check_in_guest (
    check_in_id BIGINT NOT NULL COMMENT '入住单号',
    customer_id BIGINT NOT NULL COMMENT '同行住客（顾客）',
    PRIMARY KEY (check_in_id, customer_id),
    CONSTRAINT fk_check_in_guest_check_in FOREIGN KEY (check_in_id) REFERENCES check_in (check_in_id),
    CONSTRAINT fk_check_in_guest_customer FOREIGN KEY (customer_id) REFERENCES customer (customer_id)
) ENGINE = InnoDB COMMENT = '入住单-同行住客关联（多人入住）';

CREATE TABLE room_use (
    room_use_id   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '用房编号',
    check_in_id   BIGINT        NOT NULL COMMENT '归属入住单',
    room_id       BIGINT        NOT NULL COMMENT '使用客房',
    start_time    DATETIME      NOT NULL COMMENT '入房时间',
    end_time      DATETIME      NULL COMMENT '离房时间，在住期间为空',
    nightly_price DECIMAL(10,2) NOT NULL COMMENT '成交每晚房价（入住时快照，规则调价不影响历史）',
    room_fee      DECIMAL(10,2) NULL COMMENT '房费小计，离房时按晚数*成交价汇总落库',
    PRIMARY KEY (room_use_id),
    KEY idx_room_use_check_in (check_in_id),
    KEY idx_room_use_room_time (room_id, start_time, end_time),
    CONSTRAINT fk_room_use_check_in FOREIGN KEY (check_in_id) REFERENCES check_in (check_in_id),
    CONSTRAINT fk_room_use_room FOREIGN KEY (room_id) REFERENCES room (room_id),
    CONSTRAINT ck_room_use_time CHECK (end_time IS NULL OR end_time >= start_time),
    CONSTRAINT ck_room_use_price CHECK (nightly_price >= 0),
    CONSTRAINT ck_room_use_fee CHECK (room_fee IS NULL OR room_fee >= 0)
) ENGINE = InnoDB COMMENT = '用房记录（换房=结束旧记录+新增新记录；用房时长为派生属性不落库）';

CREATE TABLE consumption (
    consumption_id BIGINT        NOT NULL AUTO_INCREMENT COMMENT '消费明细编号',
    check_in_id    BIGINT        NOT NULL COMMENT '计入账单的入住单',
    goods_id       BIGINT        NOT NULL COMMENT '对应商品',
    quantity       INT           NOT NULL COMMENT '消费数量',
    unit_price     DECIMAL(10,2) NOT NULL COMMENT '成交单价（消费时快照）',
    amount         DECIMAL(10,2) GENERATED ALWAYS AS (quantity * unit_price) STORED COMMENT '明细小计（生成列）',
    consumed_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '消费时间',
    PRIMARY KEY (consumption_id),
    KEY idx_consumption_check_in (check_in_id),
    KEY idx_consumption_goods (goods_id),
    CONSTRAINT fk_consumption_check_in FOREIGN KEY (check_in_id) REFERENCES check_in (check_in_id),
    CONSTRAINT fk_consumption_goods FOREIGN KEY (goods_id) REFERENCES goods (goods_id),
    CONSTRAINT ck_consumption_quantity CHECK (quantity > 0),
    CONSTRAINT ck_consumption_unit_price CHECK (unit_price >= 0)
) ENGINE = InnoDB COMMENT = '客房消费明细';

CREATE TABLE payment (
    payment_id     BIGINT        NOT NULL AUTO_INCREMENT COMMENT '流水编号',
    check_in_id    BIGINT        NULL COMMENT '关联入住单',
    reservation_id BIGINT        NULL COMMENT '关联预订单（预订押金/取消退款时使用）',
    payment_type   VARCHAR(20)   NOT NULL COMMENT '款项类型：DEPOSIT押金/PREPAY预收款/SETTLEMENT结算收款/REFUND退款/DEPOSIT_REFUND押金预收款退回',
    amount         DECIMAL(10,2) NOT NULL COMMENT '金额，恒为正数，方向由款项类型决定',
    pay_method     VARCHAR(20)   NOT NULL COMMENT '支付方式：CASH现金/CARD刷卡/WECHAT微信/ALIPAY支付宝',
    paid_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入账时间',
    operator_id    BIGINT        NULL COMMENT '经办员工',
    PRIMARY KEY (payment_id),
    KEY idx_payment_check_in (check_in_id),
    KEY idx_payment_reservation (reservation_id),
    KEY idx_payment_time_type (paid_at, payment_type),
    CONSTRAINT fk_payment_check_in FOREIGN KEY (check_in_id) REFERENCES check_in (check_in_id),
    CONSTRAINT fk_payment_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (reservation_id),
    CONSTRAINT fk_payment_operator FOREIGN KEY (operator_id) REFERENCES sys_user (user_id),
    CONSTRAINT ck_payment_target CHECK (check_in_id IS NOT NULL OR reservation_id IS NOT NULL),
    CONSTRAINT ck_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_payment_type CHECK (payment_type IN ('DEPOSIT', 'PREPAY', 'SETTLEMENT', 'REFUND', 'DEPOSIT_REFUND')),
    CONSTRAINT ck_payment_method CHECK (pay_method IN ('CASH', 'CARD', 'WECHAT', 'ALIPAY'))
) ENGINE = InnoDB COMMENT = '收退款流水';

-- ===== 刘泽阳（housekeeping）=====
-- 刘泽阳（housekeeping）：房间处理
-- 房务任务：退房检查、退房清洁、每日10点在住清洁。
-- task_date 为任务所属日期，配合唯一键防止每日定时任务重复生成同一任务。

CREATE TABLE housekeeping_task (
    task_id      BIGINT      NOT NULL AUTO_INCREMENT COMMENT '任务编号',
    room_id      BIGINT      NOT NULL COMMENT '针对客房',
    check_in_id  BIGINT      NULL COMMENT '来源入住单（退房触发时填写）',
    task_type    VARCHAR(20) NOT NULL COMMENT '任务类型：CHECK退房检查/CLEAN退房清洁/DAILY_CLEAN每日在住清洁',
    task_date    DATE        NOT NULL COMMENT '任务所属日期',
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待处理/PROCESSING处理中/DONE已完成',
    assignee_id  BIGINT      NULL COMMENT '分派给（保洁员）',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    completed_at DATETIME    NULL COMMENT '完成时间',
    PRIMARY KEY (task_id),
    UNIQUE KEY uk_housekeeping_room_type_date (room_id, task_type, task_date),
    KEY idx_housekeeping_status (status, task_date),
    KEY idx_housekeeping_assignee (assignee_id),
    CONSTRAINT fk_housekeeping_room FOREIGN KEY (room_id) REFERENCES room (room_id),
    CONSTRAINT fk_housekeeping_check_in FOREIGN KEY (check_in_id) REFERENCES check_in (check_in_id),
    CONSTRAINT fk_housekeeping_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (user_id),
    CONSTRAINT ck_housekeeping_type CHECK (task_type IN ('CHECK', 'CLEAN', 'DAILY_CLEAN')),
    CONSTRAINT ck_housekeeping_status CHECK (status IN ('PENDING', 'PROCESSING', 'DONE'))
) ENGINE = InnoDB COMMENT = '房务任务';

-- ===== 王学鑫（pricing-query）=====
-- 王学鑫（pricing-query）：房价规则与查询
-- 房价规则：按房型+日期区间+会员等级定价，member_level 为空表示不限会员等级。
-- 适用价格选取口径（程序实现）：先匹配会员等级专属规则，再匹配不限等级规则，
-- 同层多条重叠时取 priority 大者；都无规则时用房型基础房价。

CREATE TABLE price_rule (
    rule_id      BIGINT        NOT NULL AUTO_INCREMENT COMMENT '规则编号',
    room_type_id BIGINT        NOT NULL COMMENT '适用房型',
    start_date   DATE          NOT NULL COMMENT '开始日期',
    end_date     DATE          NOT NULL COMMENT '结束日期',
    member_level VARCHAR(20)   NULL COMMENT '会员等级：NORMAL/SILVER/GOLD，为空不限等级',
    nightly_price DECIMAL(10,2) NOT NULL COMMENT '每晚房价',
    priority     INT           NOT NULL DEFAULT 0 COMMENT '优先级，数值越大越优先',
    PRIMARY KEY (rule_id),
    KEY idx_price_rule_type_date (room_type_id, start_date, end_date),
    CONSTRAINT fk_price_rule_room_type FOREIGN KEY (room_type_id) REFERENCES room_type (room_type_id),
    CONSTRAINT ck_price_rule_date CHECK (end_date >= start_date),
    CONSTRAINT ck_price_rule_member_level CHECK (member_level IS NULL OR member_level IN ('NORMAL', 'SILVER', 'GOLD')),
    CONSTRAINT ck_price_rule_price CHECK (nightly_price >= 0)
) ENGINE = InnoDB COMMENT = '房价规则';

-- ===== 詹天润（statistics-complaint）=====
-- 詹天润（statistics-complaint）：统计与投诉
-- 投诉单：提交人为顾客，可关联入住单与客房，处理人是员工账号。
-- 房态/空房/营业额均为查询推导，不另建统计结果表，避免与流水脱节。

CREATE TABLE complaint (
    complaint_id BIGINT       NOT NULL AUTO_INCREMENT COMMENT '投诉编号',
    customer_id  BIGINT       NOT NULL COMMENT '提交投诉的顾客',
    check_in_id  BIGINT       NULL COMMENT '关联入住单',
    room_id      BIGINT       NULL COMMENT '关联客房',
    content      VARCHAR(1000) NOT NULL COMMENT '投诉内容',
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '处理状态：PENDING待处理/PROCESSING处理中/DONE已处理',
    handler_id   BIGINT       NULL COMMENT '处理投诉的员工',
    result       VARCHAR(1000) NULL COMMENT '处理结果',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
    handled_at   DATETIME     NULL COMMENT '处理完成时间',
    PRIMARY KEY (complaint_id),
    KEY idx_complaint_customer (customer_id),
    KEY idx_complaint_status (status),
    CONSTRAINT fk_complaint_customer FOREIGN KEY (customer_id) REFERENCES customer (customer_id),
    CONSTRAINT fk_complaint_check_in FOREIGN KEY (check_in_id) REFERENCES check_in (check_in_id),
    CONSTRAINT fk_complaint_room FOREIGN KEY (room_id) REFERENCES room (room_id),
    CONSTRAINT fk_complaint_handler FOREIGN KEY (handler_id) REFERENCES sys_user (user_id),
    CONSTRAINT ck_complaint_status CHECK (status IN ('PENDING', 'PROCESSING', 'DONE'))
) ENGINE = InnoDB COMMENT = '投诉单';

