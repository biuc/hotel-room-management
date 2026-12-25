-- 宾馆客房管理系统数据库课设演示数据
-- 前提：已经执行 数据库脚本/initializeTables.sql 和 数据库脚本/seed.sql
-- 用法：在 hotel_room_management 库里整段执行一次，不要重复执行

SET NAMES utf8mb4;
START TRANSACTION;

-- 301：张三正在住，房态显示在住和客人姓名
INSERT INTO check_in (customer_id, check_in_time, expected_check_out, status)
SELECT customer_id, NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 1 DAY, 'STAYING'
FROM customer
WHERE name = '张三'
LIMIT 1;
SET @stay_check_in = LAST_INSERT_ID();

INSERT INTO room_use (check_in_id, room_id, start_time, end_time, nightly_price)
SELECT @stay_check_in, room_id, NOW() - INTERVAL 1 DAY, NULL, 298.00
FROM room
WHERE room_no = '301'
LIMIT 1;

-- 张三交了押金，押金不计入营收，正好演示营收口径
INSERT INTO payment (check_in_id, payment_type, amount, pay_method, paid_at, operator_id)
SELECT @stay_check_in, 'DEPOSIT', 500.00, 'WECHAT', NOW() - INTERVAL 1 DAY, user_id
FROM sys_user
WHERE username = 'front01'
LIMIT 1;

-- 302：李四已经退房，房间变脏房，结算 596，退款 100
INSERT INTO check_in (customer_id, check_in_time, expected_check_out, actual_check_out, status, settlement_amount)
SELECT customer_id, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, 'CHECKED_OUT', 596.00
FROM customer
WHERE name = '李四'
LIMIT 1;
SET @out_check_in = LAST_INSERT_ID();

INSERT INTO room_use (check_in_id, room_id, start_time, end_time, nightly_price, room_fee)
SELECT @out_check_in, room_id, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 1 DAY, 298.00, 596.00
FROM room
WHERE room_no = '302'
LIMIT 1;

UPDATE room SET clean_status = 'DIRTY' WHERE room_no = '302';

INSERT INTO payment (check_in_id, payment_type, amount, pay_method, paid_at, operator_id)
SELECT @out_check_in, 'SETTLEMENT', 596.00, 'ALIPAY', NOW() - INTERVAL 1 DAY, user_id
FROM sys_user
WHERE username = 'front01'
LIMIT 1;

INSERT INTO payment (check_in_id, payment_type, amount, pay_method, paid_at, operator_id)
SELECT @out_check_in, 'REFUND', 100.00, 'ALIPAY', NOW() - INTERVAL 1 DAY, user_id
FROM sys_user
WHERE username = 'front01'
LIMIT 1;

-- 303：王五本月早些时候住过并退房，房间已清洁，结算 358
SET @old_check_in_time = DATE_FORMAT(NOW(), '%Y-%m-01 14:00:00');
SET @old_expected_check_out = DATE_FORMAT(NOW(), '%Y-%m-02 12:00:00');
SET @old_actual_check_out = DATE_FORMAT(NOW(), '%Y-%m-02 11:30:00');

INSERT INTO check_in (customer_id, check_in_time, expected_check_out, actual_check_out, status, settlement_amount)
SELECT customer_id, @old_check_in_time, @old_expected_check_out, @old_actual_check_out, 'CHECKED_OUT', 358.00
FROM customer
WHERE name = '王五'
LIMIT 1;
SET @old_check_in = LAST_INSERT_ID();

INSERT INTO room_use (check_in_id, room_id, start_time, end_time, nightly_price, room_fee)
SELECT @old_check_in, room_id, @old_check_in_time, @old_actual_check_out, 358.00, 358.00
FROM room
WHERE room_no = '303'
LIMIT 1;

INSERT INTO payment (check_in_id, payment_type, amount, pay_method, paid_at, operator_id)
SELECT @old_check_in, 'SETTLEMENT', 358.00, 'WECHAT', @old_actual_check_out, user_id
FROM sys_user
WHERE username = 'front01'
LIMIT 1;

-- 502 停用，房态里能看到停用状态
UPDATE room SET status = 'DISABLED' WHERE room_no = '502';

-- 一条待处理投诉，演示时现场处理它
INSERT INTO complaint (customer_id, check_in_id, room_id, content, status, created_at)
SELECT c.customer_id, @stay_check_in, r.room_id, '房间空调制冷效果不好，晚上有点热', 'PENDING', NOW() - INTERVAL 12 HOUR
FROM customer c, room r
WHERE c.name = '张三' AND r.room_no = '301'
LIMIT 1;

-- 一条已处理完的投诉，和待处理形成对比
INSERT INTO complaint (customer_id, check_in_id, room_id, content, status, handler_id, result, created_at, handled_at)
SELECT c.customer_id, @old_check_in, r.room_id, '退房时前台排队时间有点长', 'DONE',
       u.user_id, '已向客人致歉，并优化退房办理流程', @old_actual_check_out,
       DATE_ADD(@old_actual_check_out, INTERVAL 2 HOUR)
FROM customer c, room r, sys_user u
WHERE c.name = '王五' AND r.room_no = '303' AND u.username = 'manager01'
LIMIT 1;

COMMIT;
