# 数据库设计说明

宾馆客房管理系统逻辑结构设计：概念设计（E-R 图）转关系模式的结果，
建表脚本为 `数据库脚本/initializeTables.sql`（六份组员 SQL 片段按功能拼装），
初始数据为 `数据库脚本/seed.sql`。数据库 MySQL 8，字符集 utf8mb4，
表名与字段名小写下划线，金额统一 `DECIMAL(10,2)`。

## 一、对概念设计的修正

E-R 图（14 个实体）转关系模式时做了以下修正，逐条对应评审发现的问题：

1. **用户与顾客拆分**：原「用户」实体混装员工与顾客，会员等级只对顾客有意义。
   拆为 `sys_user`（员工账号）与 `customer`（顾客，会员等级在此）。
2. **多对多用关联表**：用户-角色、角色-权限、入住单-同行住客均为多对多，
   分别建 `user_role`、`role_permission`、`check_in_guest`，不使用单值外键冒充。
3. **预订数量**：预订单按房型预订，增加 `room_count`，不锁定具体房号；
   入住时再通过用房记录分配实际客房。
4. **收退款可挂预订单**：`payment` 同时有 `check_in_id` 与 `reservation_id`，
   至少挂一个（CHECK 约束），预订押金与取消退款有处可记。
5. **派生属性处理**：用房时长不落库，由入房/离房时间推导；
   保留截止时间落库保存，便于超时自动取消按索引扫描，写入时由程序计算。
6. **计算值快照**：结算金额、房费小计在业务完成时汇总落库作为历史快照，
   消费明细小计用生成列 `amount = quantity * unit_price`，保证明细与小计永不矛盾。
7. **房间占用状态不冗余**：客房表只存清洁状态（净/脏）与启用状态，
   是否被占用由未结束的用房记录推导，「可入住空房」= 启用 + 净房 + 无在住用房记录。
8. **商品库存与消费小计**：商品增加 `stock_qty`，消费明细增加生成列小计。

## 二、关系模式一览（18 张表）

| 负责组员 | 表 | 主键 | 主要外键 |
|---|---|---|---|
| 赵欣怡 | sys_user 系统用户 | user_id | — |
| 赵欣怡 | role 角色 / permission 权限 | role_id / permission_id | — |
| 赵欣怡 | user_role / role_permission | 联合主键 | sys_user、role、permission |
| 赵欣怡 | customer 顾客 | customer_id | — |
| 赵欣怡 | room_type 房型 / room 客房 | room_type_id / room_id | room_type |
| 赵欣怡 | goods 商品 | goods_id | — |
| 程浩然 | reservation 预订单 | reservation_id | customer、room_type |
| 邹文豪 | check_in 入住单 | check_in_id | customer、reservation |
| 邹文豪 | check_in_guest 同行住客 | 联合主键 | check_in、customer |
| 邹文豪 | room_use 用房记录 | room_use_id | check_in、room |
| 邹文豪 | consumption 消费明细 | consumption_id | check_in、goods |
| 邹文豪 | payment 收退款流水 | payment_id | check_in、reservation、sys_user |
| 刘泽阳 | housekeeping_task 房务任务 | task_id | room、check_in、sys_user |
| 王学鑫 | price_rule 房价规则 | rule_id | room_type |
| 詹天润 | complaint 投诉单 | complaint_id | customer、check_in、room、sys_user |

## 三、3NF 说明

- 每张表属性均为原子值，无重复组（1NF）；关联表用联合主键，
  非主属性全部依赖整个主键（2NF）。
- 房型名称、基础房价只存于 room_type，客房表只存 room_type_id；
  商品名称、售价只存于 goods，消费明细只存成交单价快照；
  顾客姓名、电话、会员等级只存于 customer，预订单与入住单只存 customer_id。
  非主属性不传递依赖于主键（3NF）。
- 成交单价、成交每晚房价、结算金额是业务发生时的历史快照，
  与当前规则价/基础价是不同语义，不构成冗余。

## 四、统一状态与口径（全组共用，程序常量须与此一致）

- 账号/房型/客房/商品状态：`ENABLED` / `DISABLED`
- 清洁状态：`CLEAN` 净房 / `DIRTY` 脏房
- 会员等级：`NORMAL` / `SILVER` / `GOLD`
- 预订状态：`BOOKED` / `CHECKED_IN` / `CANCELLED` / `EXPIRED`
- 入住状态：`STAYING` / `CHECKED_OUT`
- 房务任务：类型 `CHECK` / `CLEAN` / `DAILY_CLEAN`，状态 `PENDING` / `PROCESSING` / `DONE`
- 投诉状态：`PENDING` / `PROCESSING` / `DONE`
- 款项类型：`DEPOSIT` 押金 / `PREPAY` 预收款 / `SETTLEMENT` 结算收款 / `REFUND` 退款 / `DEPOSIT_REFUND` 退押金；
  金额恒为正，方向由类型决定。**营业额 = SETTLEMENT − REFUND**（按入账时间归期），
  押金、预收款与退押金不计营业额，避免与结算重复。
- 房价选取：会员专属规则优先于不限等级规则，同层取 priority 大者，
  无规则时用房型基础房价；成交价写入用房记录快照。
- 入住率：统计期内实际入住客房夜数 ÷（启用客房数 × 统计天数）。
- 每日 10 点在住清洁：为在住客房生成 `DAILY_CLEAN` 任务（唯一键防重复生成），
  清洁期间房间仍为在住占用，不影响可入住判定之外的状态。

以上口径中，需求分析阶段列为待确认的事项（房态词义、预订锁定方式、
多人入住、房价优先级、押金与营业额、入住率公式等）已在此给出默认结论，
如组内或老师另有要求，改本文档与对应 SQL 片段后同步总文件。
