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
