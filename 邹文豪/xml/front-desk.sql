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
