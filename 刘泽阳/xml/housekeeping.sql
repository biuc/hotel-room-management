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
