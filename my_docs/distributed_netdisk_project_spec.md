# Java 中大型项目制作文档：分布式网盘系统

> 用途：将本文档直接复制给开发 Agent，让它按照文档完成项目开发。  
> 项目定位：Java 后端为主、可配套前端的中大型实战项目。  
> 推荐实现方式：先完成单体模块化 Spring Boot 项目，再保留后续微服务拆分空间。

---

## 1. Agent 角色要求

你是一名资深 Java 全栈开发工程师，请根据以下需求完整实现一个“分布式网盘系统”。

要求：

1. 代码结构清晰，遵循分层架构。
2. 后端必须使用 Java + Spring Boot。
3. 数据库使用 MySQL。
4. 缓存、临时状态、验证码、上传任务状态使用 Redis。
5. 文件对象存储使用 MinIO，后续可替换为阿里 OSS、腾讯 COS、Amazon S3。
6. 支持大文件分片上传、断点续传、MD5 秒传、文件分享、回收站、空间配额。
7. 项目必须可以本地一键启动，推荐提供 Docker Compose。
8. 后端接口必须提供 Swagger / OpenAPI 文档。
9. 必须包含初始化 SQL、README、接口说明、启动说明、测试账号。
10. 不要只写 Demo，要实现完整业务流程。

---

## 2. 项目名称

项目名：`CloudDrive` / `DistributedNetDisk`

中文名：分布式网盘系统

项目简介：

> 一个基于 Java Spring Boot 的分布式网盘系统，支持用户注册登录、文件夹管理、文件上传下载、大文件分片上传、秒传、断点续传、文件在线预览、分享链接、回收站、容量配额、后台管理等功能。系统使用 MySQL 存储元数据，Redis 存储上传任务和缓存数据，MinIO 存储真实文件对象。

---

## 3. 技术栈要求

### 3.1 后端技术栈

- Java 17 或 Java 21
- Spring Boot 3.x
- Spring Web
- Spring Security 或 Sa-Token
- JWT 登录认证
- MyBatis-Plus
- MySQL 8.x
- Redis 7.x
- MinIO Java SDK
- Springdoc OpenAPI / Swagger UI
- Lombok
- Hutool 或 Apache Commons 工具包
- MapStruct，可选
- Maven 或 Gradle，推荐 Maven
- JUnit 5
- Docker / Docker Compose

### 3.2 前端技术栈，可选但推荐实现

- Vue 3
- TypeScript
- Vite
- Element Plus
- Axios
- Pinia
- Vue Router

如果开发 Agent 只擅长后端，则至少需要提供可调用的 Swagger 接口和简单 HTML 上传测试页。

### 3.3 中间件

- MySQL：存储用户、文件元数据、分享信息、回收站记录、上传任务等。
- Redis：存储登录 token 黑名单、上传分片状态、临时分享访问计数、验证码、热点文件缓存。
- MinIO：存储真实文件内容。

---

## 4. 项目总体架构

采用模块化单体架构，后续可拆为微服务。

推荐模块：

```text
cloud-drive
├── cloud-drive-common        # 公共类、异常、响应体、工具类
├── cloud-drive-auth          # 登录认证、JWT、权限
├── cloud-drive-user          # 用户、容量、个人信息
├── cloud-drive-file          # 文件、文件夹、上传、下载、预览
├── cloud-drive-share         # 分享链接、提取码、访问控制
├── cloud-drive-admin         # 后台管理、日志、统计
└── cloud-drive-web           # 启动模块 / Controller 汇总
```

如果不做多 Maven Module，也可以使用单工程分包：

```text
com.example.clouddrive
├── common
├── config
├── security
├── module
│   ├── auth
│   ├── user
│   ├── file
│   ├── share
│   └── admin
├── infrastructure
│   ├── redis
│   ├── minio
│   └── mysql
└── CloudDriveApplication.java
```

---

## 5. 核心功能范围

### 5.1 用户模块

必须实现：

1. 用户注册
2. 用户登录
3. JWT 鉴权
4. 用户退出登录
5. 查询当前用户信息
6. 修改昵称、头像
7. 修改密码
8. 查询个人网盘容量
9. 用户状态管理：正常、禁用
10. 用户角色：普通用户、管理员

注册字段：

- 用户名
- 邮箱，可选
- 手机号，可选
- 密码
- 昵称

密码要求：

- 数据库中不能明文存储密码
- 使用 BCrypt 或其他安全哈希方式

默认容量：

- 普通用户默认 5GB
- 管理员可调整用户容量

---

### 5.2 文件夹模块

必须实现：

1. 创建文件夹
2. 重命名文件夹
3. 删除文件夹到回收站
4. 查询文件夹列表
5. 查询目录树
6. 移动文件夹
7. 防止循环移动，例如 A 移动到 A 的子目录
8. 同一目录下不允许同名文件夹

字段要求：

- 文件夹 ID
- 用户 ID
- 父级目录 ID
- 文件夹名称
- 路径或路径索引
- 创建时间
- 更新时间
- 删除状态

---

### 5.3 文件上传模块

必须实现三种上传方式：

#### 5.3.1 普通上传

适合小文件。

流程：

1. 前端选择文件。
2. 后端接收 MultipartFile。
3. 计算 MD5。
4. 检查当前用户剩余容量。
5. 上传到 MinIO。
6. 写入文件元数据到 MySQL。
7. 更新用户已用容量。

#### 5.3.2 MD5 秒传

适合同一个文件已经存在于系统中的场景。

流程：

1. 前端先计算文件 MD5，或后端提供检查接口。
2. 请求 `/api/files/instant-upload/check`。
3. 后端根据 MD5 查询真实文件对象是否存在。
4. 如果存在，不再上传真实文件，只为当前用户创建一条文件记录。
5. 如果不存在，返回需要正常上传。

注意：

- 秒传命中时，不能重复增加物理文件存储。
- 用户容量仍然应该增加，因为用户视角下占用了空间。
- 真实文件表需要维护引用计数 `ref_count`。

#### 5.3.3 大文件分片上传

适合大文件。

推荐分片大小：5MB 或 10MB。

流程：

1. 前端计算文件 MD5。
2. 前端调用初始化上传任务接口。
3. 后端创建上传任务，返回 uploadId、已上传分片列表。
4. 前端逐片上传。
5. 后端接收分片并存入 MinIO 临时目录或本地临时目录。
6. 每个分片上传成功后，Redis 记录分片状态。
7. 所有分片上传完成后，前端调用合并接口。
8. 后端校验所有分片是否完整。
9. 后端合并分片，生成最终对象。
10. 写入真实文件表和用户文件表。
11. 删除临时分片。
12. 更新容量。

必须支持：

- 断点续传：初始化上传时返回已上传分片编号。
- 分片重复上传自动跳过或覆盖。
- 合并前校验分片数量。
- 上传任务过期清理。

---

### 5.4 文件管理模块

必须实现：

1. 查询当前目录文件和文件夹
2. 文件重命名
3. 文件移动
4. 文件复制，可选
5. 文件删除到回收站
6. 文件批量删除
7. 文件下载
8. 文件在线预览
9. 文件搜索
10. 文件排序
11. 文件分类筛选：图片、视频、音频、文档、压缩包、其他
12. 查询文件详情

文件搜索：

- 支持按文件名模糊搜索
- 支持按类型筛选
- 支持按时间排序
- 支持分页

文件预览：

- 图片：直接返回临时访问链接
- PDF：返回预览链接
- 文本：读取内容并返回
- 视频：返回可播放链接，基础版本可直接通过 MinIO 预签名 URL 播放
- Office 文档：基础版本可下载，高级版本可接入 OnlyOffice 或 LibreOffice 转 PDF

---

### 5.5 文件下载模块

必须实现：

1. 单文件下载
2. 批量文件下载，可打包 zip
3. 文件夹下载，可打包 zip
4. 下载权限校验
5. 支持分享链接下载

下载方式：

- 小文件可由后端流式输出。
- 大文件推荐返回 MinIO 预签名 URL。

安全要求：

- 用户只能下载自己的文件。
- 通过分享链接访问时，必须校验分享状态、过期时间、提取码。

---

### 5.6 回收站模块

必须实现：

1. 删除文件或文件夹时进入回收站，不立即物理删除。
2. 查询回收站列表。
3. 从回收站恢复。
4. 从回收站彻底删除。
5. 定时清理超过保留期的数据。

保留期：

- 默认 30 天。

彻底删除逻辑：

1. 删除用户文件记录。
2. 真实文件引用计数减 1。
3. 如果引用计数为 0，则删除 MinIO 中的真实对象。
4. 更新用户已用容量。

注意：

- 删除文件夹时，需要递归处理子文件和子文件夹。
- 恢复文件夹时，需要恢复其子项。

---

### 5.7 分享模块

必须实现：

1. 创建分享链接
2. 自动生成提取码
3. 设置有效期：1 天、7 天、30 天、永久
4. 取消分享
5. 查询我的分享列表
6. 通过分享码访问分享详情
7. 校验提取码
8. 保存他人分享文件到自己的网盘
9. 下载分享文件
10. 访问次数统计

分享类型：

- 文件分享
- 文件夹分享

分享访问规则：

1. 分享必须处于启用状态。
2. 未过期。
3. 提取码正确。
4. 原文件未被删除。
5. 被分享用户保存文件时，需要检查容量。

分享链接格式示例：

```text
/share/{shareCode}
```

---

### 5.8 空间容量模块

必须实现：

1. 每个用户有总容量和已用容量。
2. 上传前校验剩余容量。
3. 秒传也要增加已用容量。
4. 删除到回收站不释放容量。
5. 彻底删除后释放容量。
6. 管理员可以调整用户容量。

容量字段：

- total_quota
- used_quota

并发要求：

- 上传、删除、恢复时需要避免容量计算错误。
- 可以使用数据库行锁、乐观锁或 Redis 分布式锁。

---

### 5.9 管理后台模块

必须实现：

1. 管理员登录
2. 用户列表
3. 禁用 / 启用用户
4. 调整用户容量
5. 文件统计
6. 存储统计
7. 分享管理
8. 操作日志
9. 系统配置

统计指标：

- 用户总数
- 文件总数
- 物理文件总大小
- 用户逻辑文件总大小
- 今日上传数量
- 今日分享数量

---

## 6. 数据库设计

数据库名：`cloud_drive`

### 6.1 用户表：`sys_user`

```sql
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(64),
    email VARCHAR(128),
    phone VARCHAR(32),
    avatar_url VARCHAR(512),
    role VARCHAR(32) NOT NULL DEFAULT 'USER',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    total_quota BIGINT NOT NULL DEFAULT 5368709120 COMMENT '默认5GB',
    used_quota BIGINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0
);
```

### 6.2 真实文件表：`storage_file`

用于记录 MinIO 中的物理对象。

```sql
CREATE TABLE storage_file (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_md5 CHAR(32) NOT NULL,
    file_size BIGINT NOT NULL,
    file_type VARCHAR(64),
    mime_type VARCHAR(128),
    bucket_name VARCHAR(128) NOT NULL,
    object_name VARCHAR(512) NOT NULL,
    ref_count INT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_file_md5_size (file_md5, file_size)
);
```

### 6.3 用户文件表：`user_file`

用于记录用户视角下的文件和文件夹。

```sql
CREATE TABLE user_file (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL DEFAULT 0,
    storage_file_id BIGINT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_ext VARCHAR(32),
    file_size BIGINT NOT NULL DEFAULT 0,
    file_category VARCHAR(32),
    is_folder TINYINT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0回收站',
    deleted_time DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_user_parent (user_id, parent_id),
    INDEX idx_user_name (user_id, file_name),
    INDEX idx_storage_file (storage_file_id)
);
```

### 6.4 上传任务表：`upload_task`

```sql
CREATE TABLE upload_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    upload_id VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL DEFAULT 0,
    file_name VARCHAR(255) NOT NULL,
    file_md5 CHAR(32) NOT NULL,
    file_size BIGINT NOT NULL,
    chunk_size BIGINT NOT NULL,
    total_chunks INT NOT NULL,
    uploaded_chunks INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'UPLOADING',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    expire_time DATETIME NULL,
    INDEX idx_user_upload (user_id, upload_id)
);
```

### 6.5 分享表：`file_share`

```sql
CREATE TABLE file_share (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    file_id BIGINT NOT NULL,
    share_code VARCHAR(64) NOT NULL UNIQUE,
    extract_code VARCHAR(16) NOT NULL,
    expire_time DATETIME NULL,
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0取消',
    view_count INT NOT NULL DEFAULT 0,
    save_count INT NOT NULL DEFAULT 0,
    download_count INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_share (user_id),
    INDEX idx_share_code (share_code)
);
```

### 6.6 操作日志表：`operation_log`

```sql
CREATE TABLE operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    username VARCHAR(64),
    module VARCHAR(64),
    operation VARCHAR(128),
    request_uri VARCHAR(255),
    request_method VARCHAR(16),
    ip VARCHAR(64),
    user_agent VARCHAR(512),
    status TINYINT NOT NULL DEFAULT 1,
    error_message TEXT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_time (user_id, create_time)
);
```

---

## 7. Redis Key 设计

```text
login:token:blacklist:{token}              # 退出登录后的 token 黑名单
upload:task:{uploadId}                     # 上传任务基础信息
upload:chunks:{uploadId}                   # 已上传分片集合
share:verify:{shareCode}:{userId/session}  # 分享提取码校验状态
captcha:{uuid}                             # 验证码，可选
file:preview:url:{fileId}                  # 预览 URL 缓存
quota:lock:{userId}                        # 容量变更锁
```

---

## 8. MinIO 存储设计

Bucket：`cloud-drive`

对象路径建议：

```text
files/{yyyy}/{MM}/{dd}/{md5}_{uuid}.{ext}
chunks/{uploadId}/{chunkIndex}
avatars/{userId}/{uuid}.{ext}
```

要求：

1. 真实文件使用随机对象名，不能直接使用用户原始文件名。
2. 用户文件名只保存在 MySQL 元数据中。
3. 预览和下载时使用后端鉴权后返回预签名 URL。
4. 临时分片合并完成后必须清理。

---

## 9. 接口设计

统一前缀：`/api`

统一响应格式：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

分页响应格式：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [],
    "total": 0,
    "pageNo": 1,
    "pageSize": 20
  }
}
```

### 9.1 认证接口

```text
POST   /api/auth/register          用户注册
POST   /api/auth/login             用户登录
POST   /api/auth/logout            用户退出
GET    /api/auth/me                当前用户信息
PUT    /api/auth/password          修改密码
```

### 9.2 用户接口

```text
GET    /api/users/me/quota         查询个人容量
PUT    /api/users/me/profile       修改个人资料
POST   /api/users/me/avatar        上传头像
```

### 9.3 文件夹接口

```text
POST   /api/folders                创建文件夹
PUT    /api/folders/{id}/rename    重命名文件夹
PUT    /api/folders/{id}/move      移动文件夹
GET    /api/folders/tree           查询目录树
DELETE /api/folders/{id}           删除文件夹到回收站
```

### 9.4 文件接口

```text
GET    /api/files                  查询文件列表
GET    /api/files/search           搜索文件
GET    /api/files/{id}             文件详情
PUT    /api/files/{id}/rename      文件重命名
PUT    /api/files/{id}/move        文件移动
DELETE /api/files/{id}             删除文件到回收站
POST   /api/files/batch-delete     批量删除到回收站
GET    /api/files/{id}/download    下载文件
GET    /api/files/{id}/preview     文件预览
```

### 9.5 上传接口

```text
POST   /api/upload/simple                      普通上传
POST   /api/upload/instant/check               秒传检查
POST   /api/upload/instant                     秒传确认
POST   /api/upload/chunk/init                  初始化分片上传
POST   /api/upload/chunk                       上传单个分片
GET    /api/upload/chunk/{uploadId}/status     查询上传状态
POST   /api/upload/chunk/{uploadId}/merge      合并分片
DELETE /api/upload/chunk/{uploadId}            取消上传任务
```

### 9.6 回收站接口

```text
GET    /api/recycle-bin             查询回收站
POST   /api/recycle-bin/{id}/restore 恢复文件或文件夹
DELETE /api/recycle-bin/{id}         彻底删除
DELETE /api/recycle-bin/clear        清空回收站
```

### 9.7 分享接口

```text
POST   /api/shares                    创建分享
GET    /api/shares/my                 我的分享列表
DELETE /api/shares/{id}               取消分享
GET    /api/shares/public/{shareCode} 获取分享信息
POST   /api/shares/public/{shareCode}/verify       校验提取码
POST   /api/shares/public/{shareCode}/save         保存到我的网盘
GET    /api/shares/public/{shareCode}/download     下载分享文件
```

### 9.8 管理员接口

```text
GET    /api/admin/users               用户列表
PUT    /api/admin/users/{id}/status   启用/禁用用户
PUT    /api/admin/users/{id}/quota    调整容量
GET    /api/admin/files/statistics    文件统计
GET    /api/admin/storage/statistics  存储统计
GET    /api/admin/shares              分享管理
GET    /api/admin/logs                操作日志
```

---

## 10. 关键业务流程

### 10.1 普通上传流程

```text
用户选择文件
  ↓
调用普通上传接口
  ↓
后端校验登录状态
  ↓
校验父目录是否存在
  ↓
校验同目录是否重名
  ↓
校验容量是否足够
  ↓
计算文件 MD5
  ↓
查询 storage_file 是否已存在
  ↓
存在：引用计数 +1
不存在：上传 MinIO 并新增 storage_file
  ↓
新增 user_file
  ↓
更新用户 used_quota
  ↓
返回上传结果
```

### 10.2 秒传流程

```text
前端计算 MD5
  ↓
调用秒传检查接口
  ↓
后端查询 storage_file
  ↓
如果不存在，返回 needUpload=true
  ↓
如果存在，校验容量和同名文件
  ↓
创建 user_file
  ↓
storage_file ref_count +1
  ↓
用户 used_quota 增加
  ↓
返回秒传成功
```

### 10.3 分片上传流程

```text
前端计算 MD5
  ↓
初始化上传任务
  ↓
后端检查是否可秒传
  ↓
不能秒传则创建 upload_task
  ↓
返回 uploadId 和已上传分片
  ↓
前端上传分片
  ↓
后端保存分片并记录 Redis
  ↓
全部上传完成
  ↓
前端请求合并
  ↓
后端校验分片完整性
  ↓
合并文件并上传到 MinIO
  ↓
写入 storage_file 和 user_file
  ↓
更新容量
  ↓
清理临时分片和 Redis 状态
```

### 10.4 删除与彻底删除流程

删除到回收站：

```text
用户点击删除
  ↓
后端校验文件归属
  ↓
将 user_file.status 设置为 0
  ↓
记录 deleted_time
  ↓
不释放用户容量
  ↓
不删除 MinIO 文件
```

彻底删除：

```text
用户从回收站彻底删除
  ↓
后端校验文件归属
  ↓
逻辑删除 user_file
  ↓
storage_file.ref_count -1
  ↓
如果 ref_count = 0，删除 MinIO 对象和 storage_file 记录
  ↓
释放用户 used_quota
```

---

## 11. 权限与安全要求

1. 所有 `/api/files/**`、`/api/upload/**`、`/api/users/**` 接口必须登录后访问。
2. 管理员接口必须校验角色为 `ADMIN`。
3. 分享公开接口可以不登录，但保存到自己网盘必须登录。
4. 用户只能访问自己的文件。
5. 文件下载和预览必须校验权限。
6. 文件名需要过滤特殊字符，防止路径穿越。
7. MinIO 对象名不能使用用户输入的文件名。
8. 上传文件大小必须受限制。
9. 支持黑名单 token，退出登录后 token 不应继续可用。
10. 密码不能明文存储。
11. 接口需要统一异常处理。
12. 管理员操作需要记录操作日志。

---

## 12. 异常码设计

```text
200    成功
400    请求参数错误
401    未登录或 token 无效
403    无权限
404    资源不存在
409    资源冲突，例如同名文件
413    文件过大
500    系统内部错误
10001  用户名已存在
10002  用户名或密码错误
10003  用户已被禁用
20001  文件不存在
20002  文件夹不存在
20003  同名文件已存在
20004  容量不足
20005  上传任务不存在
20006  分片不完整
30001  分享不存在
30002  分享已过期
30003  提取码错误
30004  分享已取消
```

---

## 13. 后端代码结构要求

每个业务模块建议包含：

```text
controller
service
service.impl
mapper
entity
model.dto
model.vo
model.query
constant
enum
```

示例：

```text
module/file
├── controller
│   ├── FileController.java
│   ├── FolderController.java
│   ├── UploadController.java
│   └── RecycleBinController.java
├── service
│   ├── FileService.java
│   ├── FolderService.java
│   └── UploadService.java
├── service/impl
├── mapper
├── entity
├── model
│   ├── dto
│   ├── vo
│   └── query
└── enums
```

必须包含：

- `Result<T>` 统一响应类
- `PageResult<T>` 分页响应类
- `BusinessException` 业务异常
- `GlobalExceptionHandler` 全局异常处理
- `JwtUtil` 或 Token 工具类
- `SecurityConfig` 或鉴权拦截器
- `MinioService` 文件存储封装
- `RedisService` 缓存封装
- `FileTypeUtil` 文件类型工具
- `Md5Util` MD5 工具

---

## 14. 前端页面要求

如果实现前端，至少包含以下页面：

### 14.1 用户端页面

1. 登录页
2. 注册页
3. 网盘首页
4. 文件列表页
5. 文件夹树
6. 上传任务面板
7. 回收站页面
8. 我的分享页面
9. 分享访问页面
10. 个人中心

### 14.2 管理端页面

1. 管理员首页
2. 用户管理
3. 文件统计
4. 分享管理
5. 操作日志

### 14.3 网盘首页功能

- 面包屑导航
- 新建文件夹按钮
- 上传文件按钮
- 上传大文件按钮
- 搜索框
- 文件类型筛选
- 排序：名称、大小、时间
- 文件右键菜单：下载、重命名、移动、删除、分享
- 批量选择
- 容量进度条

---

## 15. Docker Compose 要求

必须提供 `docker-compose.yml`，至少包含：

1. MySQL
2. Redis
3. MinIO
4. 后端服务，可选
5. 前端服务，可选

示例服务名：

```text
mysql
redis
minio
cloud-drive-api
cloud-drive-web
```

环境变量建议：

```text
MYSQL_DATABASE=cloud_drive
MYSQL_USER=cloud_drive
MYSQL_PASSWORD=cloud_drive123
REDIS_HOST=redis
MINIO_ENDPOINT=http://minio:9000
MINIO_ACCESS_KEY=minioadmin
MINIO_SECRET_KEY=minioadmin
JWT_SECRET=please_change_this_secret
```

---

## 16. 配置文件要求

提供：

```text
application.yml
application-dev.yml
application-prod.yml
```

配置项必须包含：

- 服务端口
- MySQL 连接
- Redis 连接
- MinIO endpoint、bucket、accessKey、secretKey
- JWT secret、过期时间
- 上传分片大小
- 最大上传文件大小
- 回收站保留天数
- 默认用户容量

---

## 17. 定时任务要求

实现以下定时任务：

1. 清理过期上传任务
2. 清理临时分片
3. 清理超过 30 天的回收站文件
4. 清理过期分享
5. 统计每日上传量，可选

---

## 18. 日志要求

日志内容：

1. 登录日志
2. 上传日志
3. 下载日志
4. 删除日志
5. 分享日志
6. 管理员操作日志
7. 异常日志

日志要求：

- 重要操作写入 `operation_log` 表。
- 系统日志输出到控制台和文件。
- 不要在日志中打印用户密码、JWT secret、MinIO secret。

---

## 19. 测试要求

至少实现：

1. 用户注册登录测试
2. 普通上传测试
3. 秒传测试
4. 分片上传测试
5. 文件删除和恢复测试
6. 分享创建和访问测试
7. 容量不足测试
8. 无权限访问测试

如果时间有限，优先保证核心 Service 的单元测试。

---

## 20. README 要求

README 必须包含：

1. 项目介绍
2. 技术栈
3. 功能列表
4. 项目结构
5. 本地启动方式
6. Docker Compose 启动方式
7. 初始化 SQL 说明
8. 默认测试账号
9. Swagger 地址
10. MinIO 控制台地址
11. 常见问题
12. 项目截图位置，可占位

默认账号：

```text
管理员：
username: admin
password: admin123456

普通用户：
username: test
password: test123456
```

---

## 21. 开发顺序

请严格按照以下顺序开发，避免一次性堆代码。

### 阶段 1：项目基础搭建

1. 创建 Spring Boot 项目。
2. 集成 MySQL、MyBatis-Plus。
3. 集成 Redis。
4. 集成 MinIO。
5. 创建统一响应类、异常处理、日志配置。
6. 配置 Swagger。
7. 编写初始化 SQL。

交付物：项目可启动，Swagger 可访问，数据库连接正常。

### 阶段 2：用户与认证

1. 用户注册。
2. 用户登录。
3. JWT 鉴权。
4. 当前用户信息。
5. 管理员和普通用户角色区分。

交付物：可以注册、登录、访问受保护接口。

### 阶段 3：文件夹和基础文件管理

1. 创建文件夹。
2. 查询文件列表。
3. 重命名。
4. 移动。
5. 删除到回收站。

交付物：可以管理目录结构。

### 阶段 4：普通上传和下载

1. 普通文件上传。
2. MinIO 存储。
3. 文件元数据入库。
4. 文件下载。
5. 文件预览。
6. 容量更新。

交付物：小文件可以完整上传、下载、预览。

### 阶段 5：秒传和分片上传

1. MD5 秒传检查。
2. 秒传确认。
3. 初始化分片上传。
4. 上传分片。
5. 查询分片状态。
6. 合并分片。
7. 清理临时分片。

交付物：大文件可分片上传，刷新页面后可断点续传。

### 阶段 6：回收站

1. 回收站列表。
2. 恢复文件。
3. 彻底删除。
4. 清空回收站。
5. 定时清理。

交付物：删除、恢复、释放容量逻辑正确。

### 阶段 7：分享模块

1. 创建分享。
2. 提取码校验。
3. 分享访问。
4. 分享下载。
5. 保存到自己的网盘。
6. 取消分享。

交付物：可以生成分享链接，其他用户可访问和保存。

### 阶段 8：管理后台

1. 用户管理。
2. 容量调整。
3. 分享管理。
4. 文件统计。
5. 操作日志。

交付物：管理员可以管理系统核心数据。

### 阶段 9：前端或接口完善

1. 完善 Swagger 文档。
2. 开发 Vue 前端或简易测试页面。
3. 完善 README。
4. 补充测试。
5. Docker Compose 一键启动。

交付物：项目可以演示。

---

## 22. 验收标准

项目完成后必须满足：

1. 后端服务可以正常启动。
2. Swagger 文档可以访问。
3. MySQL、Redis、MinIO 连接正常。
4. 可以注册用户。
5. 可以登录并获得 token。
6. 登录后可以创建文件夹。
7. 可以上传小文件。
8. 可以下载文件。
9. 可以预览图片或文本文件。
10. 同一个文件再次上传可以秒传。
11. 大文件可以分片上传。
12. 中断后可以继续上传。
13. 可以删除文件到回收站。
14. 可以从回收站恢复。
15. 可以彻底删除并释放容量。
16. 可以创建分享链接和提取码。
17. 他人可以通过分享链接访问文件。
18. 可以保存分享文件到自己的网盘。
19. 管理员可以查看用户列表。
20. 管理员可以调整用户容量。
21. Docker Compose 可以启动依赖服务。
22. README 文档完整。

---

## 23. 加分功能

如果基础功能完成，可以继续实现：

1. WebSocket 上传进度推送
2. 文件夹打包 zip 下载
3. 图片缩略图
4. 视频转码
5. Office 文档转 PDF 预览
6. 文件版本管理
7. 回收站批量恢复
8. 文件收藏
9. 最近访问
10. 多端登录管理
11. 上传限速
12. 文件病毒扫描，可模拟
13. 用户操作审计
14. Elasticsearch 文件搜索
15. RabbitMQ 异步处理转码、缩略图、清理任务
16. 微服务拆分：auth-service、file-service、share-service、admin-service

---

## 24. 对 Agent 的具体交付要求

请最终交付以下内容：

```text
1. 完整后端源码
2. 前端源码，如果实现前端
3. 数据库初始化 SQL
4. docker-compose.yml
5. README.md
6. 接口文档，Swagger 自动生成即可
7. Postman Collection，可选
8. 测试账号
9. 关键功能演示说明
```

代码生成要求：

1. 每个阶段完成后，说明完成了哪些文件和功能。
2. 不要省略关键业务代码。
3. 不要只写伪代码。
4. 所有接口都要有参数校验。
5. 所有核心 Service 都要有事务控制。
6. 文件、容量、分享、删除等逻辑要注意并发和权限。
7. 所有配置项不要硬编码，放入 `application.yml`。
8. 如果某个高级功能暂时无法实现，需要给出可运行的基础替代方案。

---

## 25. MVP 优先级

如果开发时间有限，优先完成以下 MVP：

1. 用户注册登录
2. JWT 鉴权
3. 创建文件夹
4. 文件列表
5. 普通上传
6. 文件下载
7. 文件删除到回收站
8. 回收站恢复和彻底删除
9. MD5 秒传
10. 分片上传
11. 分享链接
12. Docker Compose
13. README

MVP 完成后再做管理后台和高级预览。

---

## 26. 最终一句话指令

请按照本文档从零开始实现一个可运行、可演示、代码结构清晰的 Java 分布式网盘系统。先完成后端核心功能和 Docker Compose，再根据时间补充前端页面、管理后台和高级功能。

