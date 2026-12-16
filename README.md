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
│   └── p1_3_seed_demo.sql          P1-3 演示数据（品牌/参数模板/3 个商品/标签，会清空相关表）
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
- 后端配置见 `biyesheji-backend/src/main/resources/application{-dev,prod,test}.properties`

## 接口开发规范（重要）

1. **新增 Controller 接口必须显式加 `@RequireRole`，否则默认「只需登录」即可访问。**
   防止新写的接口裸奔。
2. 写法：`@RequireRole({"ADMIN"})`、`@RequireRole({"ADMIN", "MERCHANT"})`；匹配是「或」，
   方法级优先于类级。
3. 匿名可读接口（**仅 GET**）统一维护在 `LoginInterceptor.PUBLIC_GET_PATTERNS`；
   白名单里的路径只按 GET 放行，同名 POST/PUT/DELETE 仍需 token + 角色。
4. 免登录路径（`/sysUser/login`、`/sysUser/register`、`/db/health`、文档资源）在
   `WebMvcConfig.EXCLUDE_PATHS` 中排除拦截，不要往这里加业务接口。
5. 角色编码：`ADMIN`（管理员）、`MERCHANT`（商家）、`USER`（普通用户）。
   JWT 内含 `userId` / `username` / `role`，**改角色后需要重新登录**才生效。
6. 返回统一结构 `{ "code": 200, "msg": "操作成功", "data": ... }`；
   业务失败在 Service 层抛 `BizException(code, msg)`，由 `GlobalExceptionHandler` 统一处理。
7. 现有接口权限一览：

| 接口 | 权限 |
|---|---|
| `GET /categories`、`/categories/page`、`/categories/{id}` | 匿名可读（白名单 GET） |
| `GET /pmsSpu`、`/pmsSpu/page`、`/pmsSpu/{id}`（**只返回审核通过且已上架**） | 匿名可读（白名单 GET） |
| `GET /pmsSpu/page` 还支持 `keyword`、`categoryId`（含直接子类） | 匿名可读（白名单 GET） |
| `GET /pmsParamItem/panel/{categoryId}`（筛选面板） | 匿名可读（白名单 GET） |
| `GET /pmsSpuParamValue/spu/{spuId}`（详情页参数表；父商品未公开返回空） | 匿名可读（白名单 GET） |
| `GET /pmsBrand`、`GET /pmsBrand/{id}` | 匿名可读（白名单 GET） |
| `GET /pmsTag/search`（标签模糊搜索） | 匿名可读（白名单 GET） |
| `GET /pmsSpuTag/spu/{spuId}`（某商品全部标签；父商品未公开返回空） | 匿名可读（白名单 GET） |
| `GET /pmsSpu/admin/page`（后台商品分页，含待审/下架） | ADMIN / MERCHANT（**不在白名单**；MERCHANT 仅本店） |
| `POST /pmsSpu/filter`（分类+参数+标签筛选） | 任意登录用户（**不在白名单**，匿名 401；只返回审核通过且上架） |
| `POST /pmsSpu/search`（关键词搜索） | 任意登录用户（**不在白名单**，匿名 401；只返回审核通过且上架） |
| `POST /categories`、`DELETE /categories/{id}` | ADMIN / MERCHANT |
| `POST/PUT/DELETE /pmsSpu`、`POST /pmsSpu/publish` | ADMIN / MERCHANT |
| `GET /sysUser/page` | ADMIN |
| `GET /sysUser/info` | 任意登录用户 |
| `POST /sysUser/login`、`/sysUser/register`、`GET /db/health` | 免登录 |

> 公开读接口（白名单 GET）统一收紧：`/pmsSpu`、`/pmsSpu/page`、`/pmsSpu/{id}` 只返回审核通过且上架的商品；
> `/pmsSpuParamValue/spu/{id}`、`/pmsSpuTag/spu/{id}` 对未公开的父商品返回空列表。
> 白名单在拦截器里直接放行、不解析 token，Controller 无法区分匿名/登录，所以公开接口一律按公开口径过滤，
> 管理/商家端看全部（含待审/下架）走 `GET /pmsSpu/admin/page`（ADMIN 全部，MERCHANT 仅本店）。

## 待办（P2）

- **水平越权校验**：`PmsSpuController` 的 `POST /pmsSpu`、`PUT /pmsSpu/{id}`、`DELETE /pmsSpu/{id}`、
  `POST /pmsSpu/publish` 都尚未校验 `shopId` 是否属于当前用户（`@RequireRole` 只解决垂直越权）。
  详见代码里的 `TODO(P2)`。
- **标签同步未接入写接口**：`PmsTagService.syncSpuTags(spuId, paramValues, featureTags)` 已实现，
  但还没有在商品发布/编辑保存时调用（等商品发布流程接入后再挂）；当前演示数据由 `p1_3_seed_demo.sql` 写入。
  接入时注意：`POST/PUT /pmsSpu` 现有请求体是 `PmsSpu` 实体，需新增 DTO 携带 `paramValues` + `featureTags`；
  `syncSpuTags` 会先删光旧关联再重建，PUT 未传 `paramValues` 时不能调用（否则清空标签）。
