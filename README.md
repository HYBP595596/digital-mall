# 数字商城（digital-mall）

毕业设计项目：**Spring Boot 3.2 后端 + Vue 3 前端 + MySQL 8**，前后端分离。

## 目录结构

```
digital-mall/
├── biyesheji-backend/      后端（Spring Boot 3.2 / MyBatis-Plus 3.5.7 / JDK 17）
├── biyesheji-frontend/     前端（Vue 3 / Vite 5 / Element Plus / vue-router）
├── sql/                    数据库脚本
│   ├── seed_default_accounts.sql   初始化 3 个默认账号（id 1/2/3）
│   ├── backfill_user_role.sql      给无角色绑定的老用户补 USER（幂等）
│   ├── p1_3_filter_tag.sql         P1-3 结构：options_json、pms_tag、pms_spu_tag
│   ├── p1_3_seed_demo.sql          P1-3 演示数据（品牌/参数模板/3 个商品/标签，会清空相关表）
│   ├── p1_4_seed_sku.sql           P1-4 演示 SKU（幂等：清空 SKU + 显式 id 1~6）+ 店铺改名
│   ├── p1_5_seed_address.sql       P1-5 演示收货地址（user/admin/merchant 各 1 条默认地址，幂等）
│   └── p1_8_refund.sql             P1-8 退款审核增量 DDL（oms_refund_record 加 4 字段 + 2 索引，每库执行一次）
├── 启动全部.bat            一键启动前后端（Windows）
└── .gitignore              统一忽略规则（前后端共用）
```

## 运行

| 服务 | 端口 | 地址 |
|---|---|---|
| 前端（Vite dev） | **8080** | http://localhost:8080 |
| 后端（Spring Boot） | **8081** | http://localhost:8081 |
| 接口文档（Knife4j） | 8081 | http://localhost:8081/doc.html |
| 健康检查 | 8081 | http://localhost:8081/db/health |

**后端**：

```powershell
cd biyesheji-backend
.\mvnw.cmd clean package -DskipTests      # 或 IDEA 直接运行 BiyeshejiBackendApplication
java -jar target\biyesheji-backend-0.0.1-SNAPSHOT.jar
```

**前端**：

```powershell
cd biyesheji-frontend
npm install        # 首次
npm run dev
```

或者直接双击根目录的 `启动全部.bat`（会先等后端 8081 就绪，再起前端 8080）。

前端所有请求走 `/api` 前缀，由 Vite 代理去掉前缀后转发到 `http://localhost:8081`。

### 上传目录定位

- 配置：`file.upload-dir=${FILE_UPLOAD_DIR:./uploads}`（相对**进程工作目录**）
- **标准启动**（`启动全部.bat` 的 `/d` 参数 / IDEA 运行主类 / 在 `biyesheji-backend` 下 `mvnw spring-boot:run`）→ 工作目录 = `biyesheji-backend/` → 上传落在 `biyesheji-backend/uploads/`
- **不要从项目根直接 `java -jar`**（cwd 是项目根，上传会落到项目根的 `uploads/`）
- 启动日志会打印 `上传目录: <绝对路径>`——跑一次核对落点
- 换目录：设环境变量 `FILE_UPLOAD_DIR=/your/path`（绝对路径）
- `uploads/` 在 `.gitignore`，重启/换机不保留

## 默认账号

密码统一 `123456`（BCrypt 存储）：

| id | 账号 | 昵称 | 角色 | 登录后进入 |
|---|---|---|---|---|
| 1 | `admin` | 管理员 | `ADMIN` | 后台 `/admin/dashboard` |
| 2 | `merchant` | 商家 | `MERCHANT` | 后台 `/admin/dashboard` |
| 3 | `user` | 普通用户 | `USER` | 前台商城 `/` |

## 数据库

- MySQL 8.0.35，库名 `digital_mall`，端口 3306
- 重建默认账号数据：`sql/seed_default_accounts.sql`（**会清空 sys_user、sys_user_role，仅用于开发/演示库**）
- 演示商品数据：`sql/p1_3_seed_demo.sql`、`sql/p1_4_seed_sku.sql`、`sql/p1_5_seed_address.sql`（**会清空相关表，仅用于开发/演示库**）
- **P1-8 起必须先执行 `sql/p1_8_refund.sql` 再启动新后端包**：`OmsRefundRecord` 实体新增了 `prev_sub_status/merchant_reply/appeal_reason/admin_reply` 4 列，订单详情 `buildDetail` 会查询退款记录（MyBatis-Plus 的 SELECT 会带上这 4 列）；未执行 DDL 就启动会导致**所有订单详情**（买家/商家/管理员）SQL 报 `Unknown column`，不只是退款接口。新库初始化顺序：`digital_mall_schema.sql` → `sql/p1_8_refund.sql`（`digital_mall_schema.sql` 未同步这 4 列，增量脚本每库执行一次）
- 后端配置见 `biyesheji-backend/src/main/resources/application{-dev,prod,test}.properties`

## 接口开发规范（重要）

1. 除**白名单公开 GET 接口**（`LoginInterceptor.PUBLIC_GET_PATTERNS` 中的）外，新增 Controller 接口**必须显式加 `@RequireRole`**，否则默认「只需登录」；防止新写的接口裸奔。
2. **例外**：面向「任意登录用户」的接口（如 `/omsCart`、`/sysUser/info`）可不加 `@RequireRole`，但须在 Controller 类注释说明「任意登录用户」。
3. 白名单 `LoginInterceptor.PUBLIC_GET_PATTERNS` **只放 GET**；`@RequireRole` 和白名单互斥（进白名单 = 跳过认证 + 跳过角色校验）。
4. 新增**完全免登录路径**（不区分方法）加到 `WebMvcConfig.EXCLUDE_PATHS`；新增**只免登录的 GET 接口**加到 `LoginInterceptor.PUBLIC_GET_PATTERNS`。
5. 公开读接口必须过滤 `audit_status=1 && status=1`，子资源（参数 / 标签 / SKU）须 `isPublic(spuId)` 校验。
6. **统一返回 `{code, msg, data}`**：成功 `code=200`；业务错误用 `BizException(code, msg)`，由 `GlobalExceptionHandler` 处理（HTTP 200 + body code 非 200）；参数校验 `@Valid` 触发 HTTP 400。
7. **角色编码内嵌 JWT**：改角色后旧 token 仍带旧 role，用户需重新登录才生效；前端 `http.ts`：
   - HTTP **401** → `clearToken()` + `throw ApiError(401)`，由调用方决定跳登录 / 降级为游客
   - HTTP **403 且 token 无 role claim**（旧 token）→ 清会话 + `window.location.href = '/login'`
   - 其余 403 → 抛 `ApiError(403, 后端 msg)`，由页面提示
8. **操作日志**：写接口（新增 / 修改 / 删除 / 审核 / 支付等 Controller 方法）标 `@Log(title = "...", businessType = ...)`（`common.annotation.Log`，0其它 1新增 2修改 3删除 4审核 7支付），读接口不标；由 `OperLogInterceptor`（注册在 `LoginInterceptor` 之后，无 AOP 依赖）在请求 `afterCompletion` 写 `sys_oper_log`——401/403 不记；异常经 `GlobalExceptionHandler` 处理时打失败标记，标题追加 `[失败]`；不记录请求参数（避免敏感信息落日志）；写日志失败吞异常不影响业务
9. **文件上传**：`POST /file/upload`（`ADMIN` / `MERCHANT`，multipart 字段 `file`）——类型仅 jpg/jpeg/png/webp（扩展名 + Content-Type 去参数 + 文件头魔数三重校验），大小上限 5MB（`spring.servlet.multipart.*`）；文件存 `${FILE_UPLOAD_DIR:./uploads}`、服务端生成 UUID 文件名、返回 `{url: "/uploads/<uuid>.<ext>", filename}`；`/uploads/**` 已加入 `WebMvcConfig.EXCLUDE_PATHS`（浏览器 `<img>` 不带 token，不能 401）；`uploads/` 已在 `.gitignore`；前端上传统一用 `api/http.ts` 的 `uploadFile(file)`（内部用 `fetch` + `FormData`，不可用 `http.post`，它会固定 `Content-Type: application/json` 并 JSON.stringify）

## 接口权限一览

### 公开只读（白名单 GET，游客可调）

| 接口 | 说明 |
|---|---|
| `GET /categories`、`/categories/page`、`/categories/{id}` | 分类 |
| `GET /pmsSpu`、`/pmsSpu/page`、`/pmsSpu/{id}` | 商品（**只返回 audit_status=1 && status=1**；`/page` 支持 `keyword`、`categoryId` 含直接子类） |
| `GET /pmsSku/spu/{spuId}` | SKU（父 SPU 公开才返回；否则空列表） |
| `GET /pmsSpuParamValue/spu/{spuId}` | 参数值（父 SPU 未公开返回空） |
| `GET /pmsSpuTag/spu/{spuId}` | 标签（父 SPU 未公开返回空） |
| `GET /pmsBrand`、`GET /pmsBrand/{id}` | 品牌 |
| `GET /pmsParamItem/panel/{categoryId}` | 筛选面板 |
| `GET /pmsTag/search` | 标签模糊搜索 |

> 白名单在拦截器里直接放行、不解析 token，Controller 无法区分匿名/登录，所以公开接口一律按公开口径过滤；
> 管理/商家端看全部（含待审/下架）走 `GET /pmsSpu/admin/page`（ADMIN 全部，MERCHANT 仅本店）。

### 登录后任意角色（不加 `@RequireRole`，不在白名单）

| 接口 | 说明 |
|---|---|
| `GET /omsCart` | 购物车列表（按店铺分组，含 shopName / valid） |
| `POST /omsCart` | 加购（超库存封顶，返回 adjusted / quantity） |
| `PUT /omsCart/{id}` | 改数量（校验库存 + 父 SPU 公开 + 归属） |
| `DELETE /omsCart/{id}` | 删单项（逻辑删除，校验归属） |
| `DELETE /omsCart` | 清空（逻辑删除，按 userId 过滤） |
| `GET /sysUser/info` | 当前登录用户信息 |
| `POST /pmsSpu/filter`、`POST /pmsSpu/search` | 商品筛选 / 搜索（只返回审核通过且上架；匿名 401） |
| `POST /umsShopApply/apply` | 提交商家入驻申请（`{shopName, idCard}`；已有店铺/已有待审申请 400） |
| `GET /umsShopApply/my` | 我的入驻申请记录（按 id 倒序） |
| `POST /omsOrderMain/submit` | 整车下单（`{addressId, remark}`；按店铺拆子单 + 条件扣库存，任一失败整体回滚 + 清空购物车；订单号=时间戳+6 位随机） |
| `POST /omsOrderMain/pay` | 模拟支付（`{orderNo, payMethod?}`；仅支持 SIMULATED，写成功流水 + 主单转待发货；重复支付/已取消 400） |
| `GET /omsOrderMain/my?current&size` | 我的订单分页（仅主订单，按 id 倒序） |
| `GET /omsOrderMain/{orderNo}` | 订单详情（主单 + 子单 + 明细；非本人/不存在统一 404） |
| `POST /omsOrderMain/cancel/{orderNo}` | 取消未支付订单（条件更新 + 回补库存；已支付/已取消 400） |
| `POST /omsOrderSub/confirm/{subId}` | 买家确认收货（仅订单所属买家，非本人/不存在统一 404；子单存在未结退款(0/2/3) 先返回 400「退款处理中，不能确认收货」；子单 1→2，聚合主单状态；主单已取消 400） |
| `POST /omsRefundRecord/apply` | 买家对子单申请退款（`{subId, reason}`；本人订单 + 主单已支付且未取消 + 子单 status ∈ {1,2} + 无未结退款(0/2/3) + 平台未裁决(5)；记录 status=0/prev_sub_status=申请前子单状态/退款金额=明细实收之和，子单 1/2→3） |
| `POST /omsRefundRecord/close/{id}` | 买家关闭退款申请（本人；status ∈ {0,2}→6 已关闭；撤销(0) 回退子单到 prev_sub_status 并聚合主单，接受商家拒绝(2) 子单不动） |
| `POST /omsRefundRecord/appeal/{id}` | 买家申诉（本人；仅商家拒绝(2) 且子单 ∈ {1,2}；`{appealReason}` 必填；记录 2→3、刷新 prev_sub_status=当前子单状态，子单 1/2→3） |
| `GET /omsRefundRecord/my?current&size` | 我的退款记录分页（按 id 倒序；含 orderNo/shopName） |
| `GET /umsAddress/my` | 我的收货地址（默认在前；完整地址 CRUD 留 P5） |

### 后台（`@RequireRole`）

| 接口 | 角色 | 说明 |
|---|---|---|
| `GET /sysUser/page` | ADMIN | 用户分页 |
| `GET /sysOperLog/page?current&size&title&operName` | ADMIN | 操作日志分页（`oper_time` / `id` 倒序；`title`、`operName` 模糊过滤） |
| `POST /file/upload` | ADMIN, MERCHANT | 上传图片（multipart `file`；jpg/png/webp，≤5MB；返回 `{url, filename}`） |
| `GET /pmsSpu/admin/page` | ADMIN, MERCHANT | 商品管理（含待审/下架；MERCHANT 按 shopId 只看本店；可选 `auditStatus` 过滤，`?auditStatus=0` 即待审列表） |
| `POST /pmsSpu/audit/{id}` | ADMIN | 商品审核（`{auditStatus:1\|2, auditReason?}`；通过即上架 status=1，驳回 status=0 且原因必填；只审待审商品） |
| `GET /omsOrderMain/admin/page?current&size&status` | ADMIN, MERCHANT | 订单管理（含全部状态；MERCHANT 按子单 EXISTS 仅看含本店子单的订单） |
| `GET /omsOrderMain/admin/{orderNo}` | ADMIN, MERCHANT | 管理端订单详情（ADMIN 全部子单/明细；MERCHANT 只返回本店子单/明细，无本店子单 404） |
| `POST /omsOrderSub/ship/{subId}` | MERCHANT | 商家发货（只能发本店子单，非本店/不存在统一 404；子单 0→1，聚合主单状态；未支付/已取消/主单状态非 1、2/子单非待发货均 400；主单行 `FOR UPDATE` 锁定 + 子单条件更新） |
| `GET /omsRefundRecord/admin/page?current&size&status` | ADMIN, MERCHANT | 管理端退款分页（ADMIN 全部；MERCHANT 仅本店子单的退款；`status` 可选过滤；按 id 倒序；含 orderNo/shopName；MERCHANT 无店返回空页） |
| `POST /omsRefundRecord/audit/{id}` | MERCHANT | 商家退款审核（`{status:1同意 2拒绝, merchantReply?}`；拒绝必填回复；只能审本店子单退款，非本店/无店统一 404；同意→记录1/子单→4/主单 `refund_amount` 累加；拒绝→记录2/子单回退 prev_sub_status） |
| `POST /omsRefundRecord/platform/{id}` | ADMIN | 平台退款裁决（`{status:4同意 5拒绝, adminReply?}`；拒绝必填回复；仅 status=3 可裁决；同意→记录4/子单→4/主单 `refund_amount` 累加；拒绝→记录5/子单回退 prev_sub_status，**系统终态**） |
| `GET /umsShopApply/admin/page?current&size&status` | ADMIN | 入驻申请分页（可选 `status` 过滤） |
| `POST /umsShopApply/audit/{id}` | ADMIN | 入驻审核（`{status:1\|2, remark?}`；通过→事务建店(shop_logo 空)+绑 MERCHANT 角色且不删 USER；驳回原因必填；通过后用户需**重新登录**生效） |
| `POST /categories`、`DELETE /categories/{id}` | ADMIN, MERCHANT | 分类写 |
| `POST /pmsSpu` | ADMIN, MERCHANT | 新增商品（仅 SPU 单表，不含 SKU/参数；商家：shopId 自动取自己店铺，强制 audit=0/status=0/sales=0；ADMIN 需显式 shopId） |
| `PUT /pmsSpu/{id}` | ADMIN, MERCHANT | 更新商品（商家只能改自己店，编辑后重新待审；不改销量/删除标记/店铺） |
| `DELETE /pmsSpu/{id}` | ADMIN, MERCHANT | 删除商品（商家只能删自己店，不通过 404） |
| `POST /pmsSpu/publish` | ADMIN, MERCHANT | 发布**完整商品**（body 为 `SpuPublishDTO`：name/categoryId/subtitle/... + `skuList` + `paramValues` + `featureTags`；商家 shopId 自动取自己店铺，无店 400，ADMIN 需显式 shopId；统一强制待审/下架/销量归零；min/max 价格由 SKU 派生；事务内建 SPU+SKU+参数值+标签 `syncSpuTags`） |

### 完全免登录（`WebMvcConfig.EXCLUDE_PATHS`，不区分方法）

| 接口 | 说明 |
|---|---|
| `POST /sysUser/login`、`POST /sysUser/register` | 登录 / 注册 |
| `GET /db/health` | 健康检查 |
| 文档资源 `/doc.html`、`/v3/api-docs/**`、`/webjars/**`、`/swagger-ui/**` | Knife4j |

## 前台交互约定

- **浏览类**（看列表 / 详情 / 分类）：游客可留在当前页，走白名单 GET
- **动作类**（加购 / 筛选 / 搜索 / 购物车）：游客操作时提示并跳登录页（带 `redirect` 回跳参数）
  - **加购** → `redirect: route.fullPath`（回详情页重新点，因为未登录时加购请求未发出，不能回 `/cart` 看空车）
  - **购物车入口** → `redirect: '/cart'`
  - **分类 / 搜索 / 顶栏登录按钮** → `redirect: route.fullPath`（当前在 `/`）
  - **直接访问 `/cart` 被守卫拦截** → `/cart` 的 `beforeEnter` 带 `redirect: to.fullPath`
  - **`/checkout`、`/orders`、`/orders/:orderNo` 同样在 `beforeEnter` 里带 `redirect: to.fullPath`**；下单为整车结算（Checkout.vue），支付/取消用 `ElMessageBox.confirm` 弹窗，订单详情为独立页面 `OrderDetail.vue`
  - **`/shop-apply`（入驻申请）放在前台**：`/admin` 父守卫会把 USER 踢回前台，申请入驻的恰恰是 USER；Home/SpuDetail 顶栏对非后台用户显示「申请入驻」。`/admin/shop-audit`、`/admin/spu-audit` 子路由带 `meta.roles: ['ADMIN']`，`/admin` 父守卫校验后非 ADMIN 跳回 `/admin/dashboard`
  - **商家入驻/审核演示流程**：注册新账号 → `/shop-apply` 提交申请 → 管理员 `/admin/shop-audit` 通过（自动建店 + 绑 MERCHANT）→ **重新登录**拿新 role → 商家 `/admin/spu-publish` 发布商品（或 `POST /pmsSpu/publish`，shopId 自动取自己店铺）→ 管理员 `/admin/spu-audit` 审核通过即上架；`user(3)` 保留做买家演示
  - **管理端页面**（`/admin` 子路由均带 `meta.roles` 校验）：`/admin/my-orders` + `/admin/spu-publish`（仅 MERCHANT；后者为发布商品表单：分类/品牌下拉、SKU 动态行、参数面板、图片上传、特点标签）、`/admin/all-orders` + `/admin/oper-log`（仅 ADMIN）、`/admin/refund-audit`（MERCHANT/ADMIN；商家可审核本店退款，管理员只读）、`/admin/refund-platform`（仅 ADMIN；待平台介入列表 + 同意/拒绝裁决）、`/admin/orders/:orderNo`（ADMIN/MERCHANT 共用详情，数据来自 `GET /omsOrderMain/admin/{orderNo}`；商家详情只显示本店子单并额外显示「本店子单合计」，且对 `sub.status=0` 的子单显示「发货」按钮；ADMIN 无发货按钮；子单下展示最新退款记录）
  - **订单履约（P1-7）**：子单状态 0待发货→1已发货→2已收货（3退款中、4已退款）；主单状态由后端按子单聚合（全部**已收货**=4、全部发货（含退款中/已退款）=3、部分发货=2、否则 1；只更新 1/2/3 状态的主单）。商家在 `/admin/orders/:orderNo` 对 `status=0` 子单点「发货」，买家在 `/orders/:orderNo` 对 `status=1` 且无未结退款的子单点「确认收货」；`/orders` 列表对主单 `status=2/3` 显示「去确认收货」并跳详情。发货/确认收货均先 `FOR UPDATE` 锁主单行再条件更新子单并聚合主单，失败信息见接口表
  - **退款审核（P1-8，拼多多式多方协商）**：`oms_refund_record.status` 7 状态：0待商家审核 →（商家同意）1商家同意退款（终态）/（商家拒绝）2商家已拒绝；2 可由买家关闭→6已关闭（终态）或申诉→3待平台介入；3 →（平台同意）4平台同意退款（终态）/（平台拒绝）5平台已拒绝（系统终态，后续申诉走人工客服，不在系统范围）。子单状态：申请/申诉→3退款中；同意→4已退款；拒绝/撤销→回退 `prev_sub_status`。未结退款 = `status ∈ {0,2,3}`，阻塞同子单再次申请，且子单有未结退款时「确认收货」返回 400「退款处理中，不能确认收货」；平台已拒绝(5) 后同子单再次申请返回 400「平台已裁决，如需申诉请联系客服」。同意退款（1/4）时主单 `refund_amount` 累加（不回补库存、不写支付流水、不改主单状态；含退款子单的主单不会自动变已完成 4）。所有子单状态变更（apply/close 撤销/appeal/audit/platform）统一调用 `OmsOrderSubService.refreshMainStatus`（锁主单后再 `FOR UPDATE` 读子单）。前端：买家 `/orders/:orderNo` 子单下显示退款状态/商家回复/申诉/管理员裁决与按钮矩阵（申请退款/撤销申请/接受商家拒绝/申请平台介入，平台拒绝显示客服提示），`/orders/refunds` 我的退款页（`Orders.vue` 顶栏入口）；商家/管理员 `/admin/refund-audit`（ADMIN 只读，审核按钮仅 MERCHANT）、管理员 `/admin/refund-platform`（仅 status=3 待平台介入）
- **登录成功后**：读 `route.query.redirect`，做三重校验（`startsWith('/')` && `!startsWith('//')` && `router.resolve(target).path !== '/login'`）后 `router.replace(redirect)`；无合法 redirect 时按角色 `router.replace` 到 `/admin` 或 `/`
- **`router.replace` 而非 `push`**：登录页不进浏览器历史，后退不回登录页
- 已知小瑕疵：`?redirect=/nope`（不存在的路径）通过校验后会被 catch-all 再导回 `/login`；`/spu/:id` 等的 `route.fullPath` 回跳正常

## 待办（P2）

- **官方选项判断**：`PmsSpuParamValueServiceImpl` / `PmsTagServiceImpl` 里用 `optionsJson.contains("\"" + val + "\"")`
  判断是否官方值，值互为包含关系时可能误判，P2 改为 JSON 解析后精确比较。
- **编辑商品时的 SKU/参数/标签更新**：`PUT /pmsSpu/{id}` 仍只更新 SPU 单表（可改主信息，但不改 SKU/参数/标签）；`POST /pmsSpu/publish` 的 `SpuPublishDTO` 事务发布已接入 `syncSpuTags`。若要编辑 SKU/参数，需要另做 SpuSaveDTO + 同步接口（PUT 未传 paramValues 时不能调 `syncSpuTags`，否则会清空旧标签）。

## 待办（P5 / 后续）

- **地址完整 CRUD**：当前只有 `GET /umsAddress/my` + seed 3 条地址；新增/编辑/删除/设默认留 P5
- **支付失败流水**：当前仅 SIMULATED 成功路径（`pay_status=1`）；失败流水需 `REQUIRES_NEW` 落库（避免随业务异常回滚）再补
- **商家查看自己待审商品详情**：公开 `GET /pmsSpu/{id}` 只返回已审核上架商品，商家待审商品在详情页 404；需另开 `GET /pmsSpu/admin/{id}`（ADMIN/MERCHANT + 归属校验）
- **商家入驻审核页申请人信息**：`/umsShopApply/admin/page` 目前返回申请实体（含 userId），如需显示 username/nickname 需再批量查 sys_user
- **订单 `sales` 统计**：下单/支付后可累加 `pms_spu.sales`（可选优化，未做）
- **商家子订单列表**：`GET /omsOrderSub/shop/page`（MERCHANT 仅本店子单分页，P1-7b 延后；当前商家订单列表复用 `GET /omsOrderMain/admin/page` 主单列表）
- **平台拒绝后的二次申诉**：按 P1-8 口径 `status=5` 为系统终态，后续申诉走人工客服（系统外），不在系统范围，不建客服工单表/客服接口
- **退款库存回补与支付流水**：P1-8 仅状态流转 + 主单 `refund_amount` 累加，不回补库存、不写 `oms_payment_transaction`（实物退货入库/支付网关退款不在范围）
