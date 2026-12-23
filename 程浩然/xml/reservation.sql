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
