# 宾馆客房管理系统

数据库原理及应用课程设计 · 软件2401 第8组

面向宾馆日常客房经营管理，覆盖房间与房型维护、预订、入住、换房、续住、退房结算、房务清洁、客房消费、查询统计及顾客投诉处理。

## 技术选型

- 前端：Vue 3.5（组合式 API，`<script setup>` 写法）+ Vite 8 + Vue Router，包管理器 pnpm 10
- 后端：Spring Boot 3.4.4 + MyBatis（mybatis-spring-boot-starter 3.0.4），JDK 17，单工程分包
- 数据库：MySQL 8

## 模块划分

每个人的模块尽量分开，前后端按同一套模块名对应；公共代码只放 `common` 公开模块，各模块都可以使用。

| 成员 | 模块名 | 负责内容 |
| --- | --- | --- |
| 赵欣怡 | `basic-data` | 基础数据维护：用户和权限、客房信息、客房消费商品信息 |
| 程浩然 | `reservation` | 客房预定：预订、取消、超时未入住自动取消、预订查询 |
| 邹文豪 | `front-desk` | 前台管理：入住分房、预收房款或押金、客房消费、换房 / 续住、退房结算 |
| 刘泽阳 | `housekeeping` | 房间处理：入住期间清洁、退房检查、清洁任务通知与完成状态 |
| 王学鑫 | `pricing-query` | 房间价格规则、入住历史查询、在店客人查询、入住率统计 |
| 詹天润 | `statistics-complaint` | 房间状态与可入住空房查询、月 / 年营业额统计、顾客投诉处理 |
| 全组共用 | `common` | 公开模块：统一返回、异常处理、分页、状态枚举、工具类等 |

划分约定：

- 每个人只改自己模块目录下的代码；需要共用的东西先放进 `common`，不要复制到各模块。
- 模块之间不直接调用对方的 Mapper / 数据表，跨模块需要的数据通过对方模块提供的服务接口或 `common` 中的公开定义获取。
- 数据库模式全组统一：建表脚本集中放在 `db/`，核心表结构、状态值和字段含义不得各模块自行定义；改表先全组确认。

## 目录结构

```text
赵欣怡/ 程浩然/ 邹文豪/ 刘泽阳/ 王学鑫/ 詹天润/
            仓库根目录下每人一个姓名文件夹，放本人负责的 java/ xml/ sql/ frontend/ 文件
backend/    Spring Boot 单工程，后端包名 com.hotel.<模块名>（去掉连字符），src 里按模块分包
  src/main/java/com/hotel/
    common/                 公开模块：ApiResult、异常处理、健康检查
    basicdata/ reservation/ frontdesk/ housekeeping/
    pricingquery/ statisticscomplaint/
                            每人一个包，内部分 controller/service/mapper/entity/dto
  src/main/resources/mapper/<模块名>/   MyBatis Mapper XML
frontend/   Vue 3 + Vite
  src/common/               请求封装、布局
  src/modules/<模块名>/     一人一个目录：views/ api/ routes.ts
  src/router/               汇总各模块路由
db/         initializeTables.sql 为六人 SQL 片段按功能拼装的总初始化文件，约定见 db/README.md
```

## 本地启动

环境要求：JDK 17、Node ^22.18 或 >=24.12、pnpm 10、MySQL 8。

先建库并导入表结构和初始数据（18 张表）：

```bash
mysql -u root -p -e "CREATE DATABASE hotel_room_management DEFAULT CHARACTER SET utf8mb4;"
mysql -u root -p hotel_room_management < db/initializeTables.sql
mysql -u root -p hotel_room_management < db/seed.sql
```

后端数据库连接写在 `backend/src/main/resources/application.yml`：本地 MySQL、账号 `root`、密码 `123456`。自己本地 root 密码不是这个的，改 `application.yml` 里的 `password` 一行再启动：

```bash
cd backend
./mvnw spring-boot:run
# 健康检查：http://localhost:8080/api/health
```

前端：

```bash
cd frontend
pnpm install
pnpm dev
# http://localhost:5173 ，/api 请求自动代理到后端 8080
```

## 当前状态

- 需求分析已完成（v5），存放在课程资料仓库 `spim-myth` 的 `lis/shujvku/work-group/2/v5/`。
- 六个业务模块已全部实现并合并进 `main`，需求分析 33 条功能需求（FR-01～FR-33）均有对应接口和页面；数据库 18 张表，设计说明见 `docs/database-design.md`。
- 已做本地联调验证：MySQL 8 建表与初始数据执行成功，前后端跑通预订→入住→消费→换房→房务→退房结算→统计/投诉全链路，45 项接口测试全部通过。
