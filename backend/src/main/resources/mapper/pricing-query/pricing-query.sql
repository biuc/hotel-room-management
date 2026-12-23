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
