# 摄影工作室预约管理系统

Spring Boot 3 + Vue 3 的摄影工作室预约管理系统：客户在线选套餐、挑档期、提交预约；门店在管理端审核、跟单、交付。

| 入口 | 地址 |
|---|---|
| 客户端 | http://localhost:5173/app |
| 管理端 | http://localhost:5173/admin |
| 接口文档 | http://127.0.0.1:8080/swagger-ui.html |

## 技术栈

- 后端：Spring Boot 3.5.16、MyBatis-Plus 3.5.19、MySQL 8、JJWT 0.12.6、Knife4j 4.5.0；按 Java 17 编译，本机用 JDK 24 运行
- 前端：Vue 3.5、Vite 6、Element Plus 2.14、Vue Router 4、Axios；JavaScript `<script setup>`，不用 TypeScript，不用 Pinia

## 目录结构

```
photo-studio/
├─ backend/     Spring Boot 工程（config/ 下是本地连接配置，不入库）
├─ frontend/    Vue 3 工程
├─ sql/         schema.sql 建表、data.sql 演示数据
└─ scripts/     setup-db.ps1 建库写配置、db-migrate.ps1 导库、
                gen-demo-images.py 生成占位图、concurrency-test.py 并发验证、
                concurrency-results/ 实测记录、jmeter/ JMeter 测试计划
```

## 环境要求

- JDK 17 及以上
- Maven 3.8 及以上
- MySQL 8.0 及以上
- Node.js 18 及以上

## 启动步骤

### 1. 初始化数据库

```powershell
.\scripts\setup-db.ps1
```

脚本会依次询问地址、端口、库名、应用账号名，并要求输入两次应用账号密码（至少 8 位），然后建库、建账号、导入 `sql/schema.sql` 与 `sql/data.sql`，最后把连接串和随机生成的 48 位 JWT 密钥写进 `backend/config/application-local.yml`。

密码用安全输入读取，不出现在命令行参数和命令历史里；生成的配置文件已在 `.gitignore` 中。

常用参数：`-ConfigOnly` 只重写配置、`-MysqlBin 'D:\MySQL Server 8.4\bin'` 指定客户端路径、`-SkipData` 不导入演示数据。

#### 不用 PowerShell 时手动建库（Linux / macOS / 任意系统）

答辩电脑不是 Windows 时，按下面四步手动完成同样的事（都在项目根目录执行）：

```bash
# 1. 建库（utf8mb4）
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS photo_studio DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

# 2. 建应用账号并授权（密码自定，至少 8 位）
mysql -u root -p -e "CREATE USER IF NOT EXISTS 'studio_app'@'%' IDENTIFIED BY '你的密码'; GRANT ALL PRIVILEGES ON photo_studio.* TO 'studio_app'@'%'; FLUSH PRIVILEGES;"

# 3. 导入表结构（会先 DROP 同名表再重建，导入会清空现有数据）
mysql --default-character-set=utf8mb4 -u root -p photo_studio < sql/schema.sql

# 4. 导入演示数据（档期与订单按「今天」动态生成，任何一天导入都能得到未来 30 天可预约的状态）
mysql --default-character-set=utf8mb4 -u root -p photo_studio < sql/data.sql
```

脚本最后会打印一份数据量自检表（套餐 12、样片 48、订单 34、轮播图 5 等），和 PRD 8.3 的下限对照。

第 1 步的 PowerShell 脚本还会生成 `backend/config/application-local.yml`，手动建库时需要自己写一份（该文件已在 `.gitignore` 中，不要提交）：

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/photo_studio?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
    username: studio_app
    password: 你的密码
    driver-class-name: com.mysql.cj.jdbc.Driver
app:
  jwt:
    secret: 至少 32 位的随机字符串
```

`app.jwt.secret` 留空会在启动时直接报错，不会带着空密钥跑起来。

### 2. 启动后端

```powershell
cd backend
mvn -s maven-settings.xml clean package
java -jar target/photo-studio-backend-1.0.0.jar
```

**必须在 `backend` 目录下启动**：`application.yml` 用 `spring.config.import: optional:file:./config/application-local.yml` 按相对路径读本地配置，上传目录 `app.upload.dir: ./uploads` 同样是相对路径。没跑第 1 步时 `app.jwt.secret` 为空，启动直接报错，不会带着空密钥跑起来。

`maven-settings.xml` 只配了阿里云镜像（本机直连中央仓库慢），网络正常时可以不加 `-s`。

想切并发方案可加 `--app.booking.lock-mode=for-update`，默认是 `optimistic`。

### 3. 启动前端

```powershell
cd frontend
npm install
npm run dev
```

开发服务器在 5173，`/api` 与 `/uploads` 已代理到 `http://127.0.0.1:8080`，不用另配跨域。

生产构建 `npm run build` 产出 `frontend/dist`，与后端同域部署（Nginx 把 `/api`、`/uploads` 反代到 8080）；不同域时用环境变量 `VITE_API_BASE` 指定后端地址。

## 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 管理员 | `admin` | `Studio2027` |
| 客户 | `13800000001` ~ `13800000008` | `Client2027` |

演示数据：套餐类型 6、套餐 12、样片 48、摄影师 5、客户档案 12、沟通备注 14、订单 34（覆盖全部 8 种状态）、评价 8、站内通知 10、轮播图 5、系统参数 11、档期 1510（今天往前 120 天到往后 30 天）。

`data.sql` 按「今天」动态生成档期和订单日期，任何一天重新导入都能得到「未来 30 天可预约 + 历史订单」的状态。

## 核心业务规则

### 订单状态机

`10 待审核 → 20 已确认 → 30 已拍摄 → 40 选片完成 → 50 已交付 → 60 已评价`；`90 已驳回`、`91 已取消` 为终态。

每次流转用 `UPDATE ... WHERE id = ? AND status = ?` 做条件更新，影响 0 行即抛 40902「订单状态已变化」，避免并发下重复流转。

### 档期与并发

- 档期按「日期 + 上午/下午 + 摄影师」建唯一索引 `uk_slot`，同一档期只允许挂一笔订单。
- 提交预约默认走乐观锁：抢占档期时带 `version` 条件，失败返回 40901「该时段刚刚被预约，请重新选择」，前端刷新档期并高亮同日其他空闲档期。
- `app.booking.lock-mode=for-update` 切换为悲观锁（`SELECT ... FOR UPDATE`），用于两种方案的对比测试。

### 档期释放与「已关闭」

订单进入 90 / 91 时释放档期：

- 档期开始时间未过 → `status=0` 重新开放，`order_id` 解绑；
- 档期开始时间已过 → `status=2` 置为已关闭，只解绑不再开放。

客户端看到的档期状态由 `SlotDisplayState` 统一计算，满足下面任一条就显示「已关闭」：存储 `status=2`；档期被一笔非「待审核/已确认」的订单占用；拍摄日期不在可预约窗口内。

### 取消规则

- 待审核订单客户可随时取消；已确认订单需距拍摄开始超过 `cancel_limit_hours`（默认 48）小时，否则返回 40911，提示致电门店。
- 管理员取消必须填原因。
- 客户取消已确认订单时会通知门店。

### 其他

- 同一客户「待审核 + 已确认」订单最多 3 个（`max_active_orders`，管理端系统参数可改），超出返回 40905。
- 定时任务每 10 分钟把档期开始时间已过但仍是「待审核」的订单自动取消并释放档期。
- 未到拍摄时间不能提前标记已拍摄（40907）。
- 订单已交付且未评价时可评价，重复评价返回 40906。
- 定金不得超过套餐总价。

## 对 PRD 的补充与取舍

PRD 没写死或前后不一致的地方，实现时按下面定的，改代码前先看这里：

1. **首页接口拆成两个**：`GET /api/client/public/home` 不需要登录，返回轮播图、类型、推荐套餐等公开内容；`GET /api/client/home` 需要登录，额外返回当前客户的进行中订单。PRD 5.1.4 与附录 A.1 对首页路径和权限的写法不一致，拆开后两种调用都成立。
2. **F-BK-09（有效订单上限）、F-BK-10（超时自动取消）按 P0 实现**。PRD 表 4-4 标注状态机「必须严格按此实现」，但 T4 依赖 F-BK-10（P1）、预约事务里的上限校验依赖 F-BK-09（P1），降级会让状态机不完整。
3. **补充业务码 40910 ~ 40916**（PRD 附录 A.2 只定义到 40909）：原密码不正确、当前订单不可取消、档期已存在、同一类型下套餐名称重复、该类型下仍有套餐、该摄影师仍有未完成的档期、文件类型不合法。
4. **套餐名称唯一性在应用层校验**（同一类型下不允许同名），数据库没加唯一索引，因为套餐是逻辑删除，同名套餐删除后需要能重新建。
5. **档期导出**（`GET /api/admin/slots/export`）已实现。PRD 5.6.2 的页面说明里有「导出」按钮，功能点清单里却没有对应条目，这里补上了。
6. **T5「通知管理员」**写在 `notification` 表里，管理员在工作台可见；PRD 表 10-1 没有给管理员站内消息入口。
7. **改期只允许管理员操作**，会覆盖订单上的档期快照（`slot_id`、`photographer_id`、`shoot_date`、`period`、`start_time`、`end_time`、`photographer_name`）；先占新档期再放旧档期，任一步失败整体回滚。PRD 里改期是 P2，这里按可用品实现。
8. **注册时绑定线下档案**：手机号注册时，如果 `customer_profile` 里已有同手机号且未绑定账号的档案，直接绑定该档案并把来源改为「线上」，历史订单和沟通记录不会丢；已绑定过账号的返回 40909。

## 测试

单元测试：

```powershell
cd backend
mvn -s maven-settings.xml test
```

覆盖订单状态机、档期显示状态、预约提交（并发抢占、悲观锁分支、订单号格式、快照、HTML 清洗）、订单流转（非法流转、并发更新、取消释放档期、已过档期不重开、48 小时取消限制）。

并发测试（PRD 9.2）：

```powershell
python scripts/concurrency-test.py --mode optimistic
python scripts/concurrency-test.py --mode for-update   # 后端需以 --app.booking.lock-mode=for-update 重启
```

脚本只用 Python 标准库：注册并登录 100 个客户账号，挑一个空闲档期，100 个线程同时提交，再做数据库校验；之后管理员取消该订单，第二轮并发确认档期释放后仍然只有 1 个成功。数据库校验要用 mysql 客户端（不在 PATH 时用 `--mysql` 指定路径，库名、端口、账号用 `--db-*` 指定），密码通过环境变量 `MYSQL_PWD` 传入，不写在命令行里。

验收标准是恰好 1 个成功、其余返回 40901、没有 500，数据库里该档期关联的有效订单恰好 1 条。`scripts/concurrency-results/` 里是两种锁模式的实测记录：乐观锁 100 线程总耗时 220 ms、平均响应 94.9 ms，悲观锁总耗时 486 ms、平均响应 346.2 ms，两者结论都是全部通过。

装了 JMeter 的话也可以用 `scripts/jmeter/` 下的测试计划：

```powershell
python scripts/jmeter/prepare-tokens.py --base http://127.0.0.1:8080 --count 100
jmeter -n -t scripts/jmeter/booking-concurrency.jmx -l optimistic.jtl `
  -Jbase=http://127.0.0.1:8080 -JslotId=<空闲档期id> -JpackageId=1
```

## 演示素材

`backend/uploads/demo/` 下的封面、样片、摄影师头像、类型图标、轮播图都是脚本生成的占位图，答辩前请换成可公开使用的真实图片：

- 重新生成占位图：`python scripts/gen-demo-images.py`（加 `--force` 全部重写，需要 Pillow）
- 换成真实图片：在管理端对应页面用上传组件替换，文件落在 `backend/uploads/{packages,samples,photographers,banners,avatars,categories}/`
- 页面背景图：`frontend/public/bg.jpg`，直接替换该文件即可

图片比例：套餐封面 4:3、样片 3:2、摄影师头像 4:5、类型图标 1:1、轮播图 16:9，上传组件会按对应比例裁切预览。

## 安全

- 密码 BCrypt 存储；JWT HS256，12 小时过期；改密码或管理员重置密码会让旧 Token 立即失效（`token_version`），账号被禁用后请求直接返回 403。
- 数据权限一律从 Token 里取 `userId`，不信任前端传的 `userId`。
- 上传限制 jpg / jpeg / png / webp、单文件 5 MB，扩展名和 MIME 双重校验，文件名改 UUID，目录名走白名单。
- 用户输入过滤 HTML 标签，前端一律插值渲染，不用 `v-html`。
- 公开页面展示的评价，客户名脱敏为「姓 + **」。
- 日志不打印密码和 Token。
- `backend/config/application-local.yml` 含明文数据库密码与 JWT 密钥，已在 `.gitignore` 中，不要提交。

## 常见问题

| 现象 | 原因 / 处理 |
|---|---|
| 后端启动报 `app.jwt.secret` 为空 | 没跑 `scripts/setup-db.ps1`，或不在 `backend` 目录下启动 |
| 前端提示「网络异常，请检查后端是否已启动」 | 后端没起，或 8080 被占用 |
| 图片 404 | 后端不在 `backend` 目录启动，`./uploads` 指到了别处 |
| 提交预约提示「该时段刚刚被预约」 | 并发抢占失败，属正常业务提示，重选高亮的空闲档期即可 |
| 换电脑后数据库没了 | `scripts/db-migrate.ps1 -Mode Export` 导出，再在新机器上 `-Mode Import`；新机器仍需 `setup-db.ps1 -ConfigOnly` 建账号写配置 |
