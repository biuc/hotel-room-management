-- 宾馆客房管理系统初始数据
-- 在 数据库脚本/initializeTables.sql 执行后运行：mysql -u root -p hotel_room_management < 数据库脚本/seed.sql
-- 注意：sys_user 的 password_hash 为占位值，首次部署必须由程序按 BCrypt 重新生成并替换。

SET NAMES utf8mb4;

INSERT INTO role (role_name, description) VALUES
    ('系统管理员', '维护账号、角色、权限及系统基础配置'),
    ('前台服务员', '处理预订、入住、消费、换房、续住、退房和收退款'),
    ('客房保洁员', '查看并完成房务清洁任务'),
    ('客房经理', '查看经营统计与房态，处理投诉');

INSERT INTO permission (permission_name, permission_code) VALUES
    ('用户维护', 'basic-data:user:edit'),
    ('房型客房维护', 'basic-data:room:edit'),
    ('商品维护', 'basic-data:goods:edit'),
    ('预订办理', 'reservation:book'),
    ('入住退房办理', 'front-desk:checkin'),
    ('房务任务处理', 'housekeeping:task'),
    ('房价规则维护', 'pricing-query:rule:edit'),
    ('统计查询', 'statistics-complaint:report'),
    ('投诉处理', 'statistics-complaint:complaint:handle');

INSERT INTO sys_user (username, password_hash, real_name, phone) VALUES
    ('admin', 'CHANGE_ME_BCRYPT_HASH', '系统管理员', '13800000000'),
    ('front01', 'CHANGE_ME_BCRYPT_HASH', '前台服务员一', '13800000001'),
    ('clean01', 'CHANGE_ME_BCRYPT_HASH', '保洁员一', '13800000002'),
    ('manager01', 'CHANGE_ME_BCRYPT_HASH', '客房经理一', '13800000003');

INSERT INTO user_role (user_id, role_id)
SELECT u.user_id, r.role_id FROM sys_user u JOIN role r
  ON (u.username = 'admin' AND r.role_name = '系统管理员')
  OR (u.username = 'front01' AND r.role_name = '前台服务员')
  OR (u.username = 'clean01' AND r.role_name = '客房保洁员')
  OR (u.username = 'manager01' AND r.role_name = '客房经理');

INSERT INTO room_type (type_name, base_price, capacity) VALUES
    ('标准间', 298.00, 2),
    ('大床房', 358.00, 2),
    ('家庭房', 468.00, 3),
    ('商务套房', 688.00, 2);

INSERT INTO room (room_no, floor, room_type_id)
SELECT '301', 3, room_type_id FROM room_type WHERE type_name = '标准间'
UNION ALL SELECT '302', 3, room_type_id FROM room_type WHERE type_name = '标准间'
UNION ALL SELECT '303', 3, room_type_id FROM room_type WHERE type_name = '大床房'
UNION ALL SELECT '305', 3, room_type_id FROM room_type WHERE type_name = '家庭房'
UNION ALL SELECT '501', 5, room_type_id FROM room_type WHERE type_name = '商务套房'
UNION ALL SELECT '502', 5, room_type_id FROM room_type WHERE type_name = '大床房';

INSERT INTO goods (goods_name, sale_price, stock_qty) VALUES
    ('矿泉水', 5.00, 200),
    ('可乐', 8.00, 120),
    ('方便面', 12.00, 80),
    ('一次性洗漱套装', 15.00, 150);

INSERT INTO customer (name, phone, member_level) VALUES
    ('张三', '13900000001', 'NORMAL'),
    ('李四', '13900000002', 'SILVER'),
    ('王五', '13900000003', 'GOLD');
