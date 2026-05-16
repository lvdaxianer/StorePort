# StorePort 设计说明

## 概述

StorePort 是一个面向 Java 的、与厂商无关的对象存储抽象与路由库。

它希望在 MinIO、阿里云 OSS、RustFS 等对象存储之上提供统一接口，使应用通过一致的 API 使用存储能力，而不直接耦合到某个厂商 SDK 或业务模型。

该项目被定义为一个可复用、可发布的基础设施库，而不是面向单一业务场景的存储模块。

当前这版设计仅覆盖第一阶段实现范围：

- `storeport-core`
- `storeport-router`
- `storeport-testing-kit`
- `storeport-provider-localfs`

远程 provider 模块暂时不进入实现范围，但本设计会先定义它们未来需要遵守的契约，以便在写远程 provider 代码之前把核心 API 稳定下来。

## 已确认的设计决策

V1 已明确以下前提约束：

- Java 基线版本：Java 17
- API 风格：优先提供同步阻塞式公共 API
- 扩展策略：先不设计异步 API，但保留未来扩展空间
- 模型风格：公共模型优先不可变，并通过 builder 或工厂方法提升易用性
- 交付策略：当前先完成设计，后续再落代码

## 目标

- 为 Java 应用提供统一的对象存储 API
- 通过可插拔实现支持多种对象存储 provider
- 同时支持直接传入 profile 和通过 profileId 解析的两种调用方式
- 保持 core 包不包含业务概念
- 让项目具备模块化发布与后续开源发布的基础
- 在实现 provider 之前先稳定公共抽象

## 非目标

- 不引入租户、域、业务桶模型等业务概念
- 不包含数据库表结构、持久化层或资源表管理
- 不包含权限模型或应用层授权逻辑
- 第一版不支持分片上传、断点续传、生命周期规则管理
- 第一版不支持跨 provider 迁移编排
- 库本身不承担应用层路由策略
- V1 不提供异步公共 API
- 第一阶段实现不包含 Spring Boot starter
- 第一阶段实现不包含任何具体 provider 实现

## 设计原则

### 厂商中立

公共 API 不得暴露 provider SDK 类型、provider 专属请求对象或 provider 专属异常。

### 业务隔离

库本身不得编码任何产品特定的对象模型、命名约定、路由策略或桶治理规则。

### 模块化组合

核心抽象、路由、provider 实现与契约测试必须拆分为独立模块，并保持明确的依赖方向。

### 稳定接口面

第一版优先收敛小而稳定的 API 面，而不是追求一次覆盖所有高级能力。

### 显式扩展

provider 之间的差异应通过扩展点承载，而不是泄漏到 core API 中。

### 显式失败

profile 查找失败、配置非法、对象不存在等情况必须通过明确异常表达，而不是返回 `null`、静默降级或使用含糊语义的返回值。

### 资源安全

凡是持有流或网络资源的下载结果，都必须显式声明资源生命周期责任。

## 推荐模块布局

```text
storeport/
  README.md
  pom.xml
  docs/
    superpowers/
      specs/
        2026-05-16-storeport-design.md
        2026-05-16-storeport-design.zh-CN.md
      plans/
  storeport-core/
  storeport-router/
  storeport-testing-kit/
  storeport-provider-localfs/
  storeport-provider-minio/        # 后续
  storeport-provider-oss/          # 后续
  storeport-provider-rustfs/       # 后续
  storeport-spring-boot-starter/   # 后续可选
```

## 包命名策略

本仓库统一使用的基础包名前缀必须是：

- `cc.lvdaxianerplus`

StorePort 相关代码必须放在该命名空间下，不使用独立顶级包名。

V1 推荐包结构：

```text
cc.lvdaxianerplus.storeport.core
cc.lvdaxianerplus.storeport.core.model
cc.lvdaxianerplus.storeport.core.exception
cc.lvdaxianerplus.storeport.core.spi
cc.lvdaxianerplus.storeport.router
cc.lvdaxianerplus.storeport.testing
cc.lvdaxianerplus.storeport.provider.localfs
```

规则如下：

- 仓库内所有一方代码都必须以 `cc.lvdaxianerplus` 开头
- `storeport` 是该库的边界包段
- 未来如有业务代码，可在同一基础命名空间下继续扩展
- 后续 provider 模块也应沿用同样模式，例如 `cc.lvdaxianerplus.storeport.provider.minio`

这样既能稳定仓库级命名空间，也为将来业务扩展保留空间，同时不把业务概念强塞进 StorePort 本身。

## 模块职责

### `storeport-core`

负责定义公共存储 API、请求响应模型、异常体系、资源模型和共享值对象。

该模块不得依赖任何 provider SDK、Spring 专属 API 或路由实现。

该模块拥有以下内容：

- `StorageClient`
- `StorageProvider`
- `StorageProfile`
- `StorageProfileResolver`
- `StorageCredentialProvider`
- `StorageCredentials`
- `CredentialRef`
- 请求与响应模型
- 异常体系
- 能力扩展接口

### `storeport-router`

负责根据解析后的 `StorageProfile` 选择具体 provider，并提供默认的 `StorageClient` 实现给应用使用。

该模块只依赖 `storeport-core`。

该模块拥有以下内容：

- `StorageRouter`
- `DefaultStorageRouter`
- `RoutingStorageClient`
- provider 注册与查找逻辑
- profile 到 provider 的分发流程

该模块不负责 provider SDK 翻译逻辑，也不负责 provider 专属配置解析。

### `storeport-testing-kit`

负责提供可复用的契约测试和测试上下文抽象，用来验证不同 provider 的行为一致性。

该模块依赖 `storeport-core` 和选定的测试框架。

该模块拥有以下内容：

- provider 契约测试定义
- provider 测试上下文接口
- 通用行为断言
- 测试数据生成规范

该模块不得依赖 `storeport-router`，因为 provider 行为应该可以被单独验证。

### `storeport-provider-localfs`

负责提供 StorePort 的第一个真实 provider 实现，将 StorePort 操作映射到本地文件系统。

该模块在生产代码中只依赖 `storeport-core`，在测试中应使用 `storeport-testing-kit`。

该模块拥有以下内容：

- 本地文件系统 provider 实现
- bucket 到目录的映射规则
- objectKey 到相对路径的映射规则
- 本地路径安全校验
- 文件系统异常到 StorePort 异常的翻译

该模块不负责 profile 解析、路由选择，也不负责业务目录约定。

### 未来远程 Provider 模块

每个 provider 模块将负责对接具体对象存储后端，并实现 StorePort 的 provider 契约。

远程 provider 模块当前被明确排除在第一阶段实现范围之外，但它们未来接入时，不应要求 `storeport-core` 发生破坏性变更。

## 依赖方向

模块依赖方向必须保持如下：

```text
storeport-core
storeport-router      -> storeport-core
storeport-testing-kit -> storeport-core
storeport-provider-localfs -> storeport-core
provider modules      -> storeport-core
provider tests        -> storeport-testing-kit
```

testing-kit 不得依赖 router。router 是应用侧组合逻辑，而 provider 契约测试应直接验证 provider 本身。

## 核心领域模型

对外暴露的应当只有通用存储概念。

### 主要类型

- `StorageClient`
- `StorageProvider`
- `StorageProfile`
- `StorageRouter`
- `StorageProfileResolver`
- `StorageCredentialProvider`
- `StorageCredentials`
- `CredentialRef`
- `PutObjectRequest`
- `PutObjectResult`
- `GetObjectRequest`
- `DeleteObjectRequest`
- `ExistsObjectRequest`
- `StatObjectRequest`
- `StoredObject`
- `ObjectMetadata`
- `StorageException`

## 第一版 API 范围

第一版稳定能力范围包括：

- `put`
- `get`
- `delete`
- `exists`
- `stat`
- 显式 `contentType`
- 自定义对象 `metadata`
- 直接传入 profile 调用
- 通过 profileId 解析后调用
- 一个真实可运行的本地文件系统 provider 实现

第一版不包含：

- 分片上传
- 断点续传
- copy
- move
- provider 生命周期配置
- 对象列表能力
- 异步公共 API
- 基础契约中的 URL 生成能力
- provider 生命周期管理能力
- 对象列表分页与过滤能力
- 远程 provider 的具体实现

## 公共 API 设计

`StorageClient` 是应用侧主入口。

它必须支持两种调用模式：

1. 直接传入 `StorageProfile`
2. 通过 `profileId` 解析 `StorageProfile`

公共方法通过重载区分 profile 上下文，而对象操作本身始终通过独立 request 模型描述。

接口形态示例：

```java
public interface StorageClient {
    PutObjectResult put(StorageProfile profile, PutObjectRequest request);
    PutObjectResult put(String profileId, PutObjectRequest request);

    StoredObject get(StorageProfile profile, GetObjectRequest request);
    StoredObject get(String profileId, GetObjectRequest request);

    void delete(StorageProfile profile, DeleteObjectRequest request);
    void delete(String profileId, DeleteObjectRequest request);

    boolean exists(StorageProfile profile, ExistsObjectRequest request);
    boolean exists(String profileId, ExistsObjectRequest request);

    ObjectMetadata stat(StorageProfile profile, StatObjectRequest request);
    ObjectMetadata stat(String profileId, StatObjectRequest request);
}
```

该 API 刻意避免暴露业务概念或 provider SDK 语义。

### 为什么 `getUrl` 不放进基础契约

V1 不应在基础 `StorageClient` 或 `StorageProvider` 契约中包含 `getUrl`。

原因是：

- 有些 provider 可以提供稳定公网直链
- 有些 provider 只能提供临时签名 URL
- 有些 provider 只能生成内部地址或部署相关地址

这些并不是同一种能力。如果强行塞进 V1 基础契约，要么语义会被稀释，要么会迫使 provider 特性泄漏进抽象层。

如果后续确实需要 URL 能力，应单独设计扩展接口，例如 `ObjectUrlProvider`，并配套独立的 request 和 result 类型。

## 请求与响应模型

公共模型风格应当以不可变为主，通过 builder 或工厂方法提升可用性。

### 请求形态规则

基础契约中的每个对象操作都必须使用独立 request 类型，即使 V1 阶段只需要 `objectKey`。

这样可以保持 API 形态一致，并为未来扩展预留空间，避免因方法签名过早简化而产生破坏性变更。

### `PutObjectRequest`

必填字段：

- `String objectKey`
- `InputStream content`
- `long contentLength`

可选字段：

- `String contentType`
- `Map<String, String> metadata`
- `boolean overwrite`

补充约束：

- V1 中 `contentLength` 为必填
- V1 不支持长度未知的上传流
- `metadata` 在公共模型中必须归一化为不可变 Map

### `GetObjectRequest`

必填字段：

- `String objectKey`

### `DeleteObjectRequest`

必填字段：

- `String objectKey`

### `ExistsObjectRequest`

必填字段：

- `String objectKey`

### `StatObjectRequest`

必填字段：

- `String objectKey`

### `PutObjectResult`

建议字段：

- `String objectKey`
- `String etag`
- `long contentLength`
- `String contentType`

### `StoredObject`

必填字段：

- `String objectKey`
- `InputStream content`

建议字段：

- `long contentLength`
- `String contentType`
- `Map<String, String> metadata`

`StoredObject` 必须实现 `AutoCloseable`。

调用方负责关闭返回对象，从而关闭其底层流或网络资源。

预期使用方式：

```java
try (StoredObject object = client.get(profile, request)) {
    // 读取 object.content()
}
```

### `ObjectMetadata`

建议字段：

- `String objectKey`
- `long contentLength`
- `String contentType`
- `String etag`
- `Instant lastModified`
- `Map<String, String> metadata`

## 配置模型

`StorageProfile` 应表示一个通用的存储目标描述。

结构示例：

```java
public final class StorageProfile {
    private final String profileId;
    private final String providerType;
    private final String endpoint;
    private final String region;
    private final String bucket;
    private final Map<String, String> properties;
    private final CredentialRef credentialRef;
}
```

### 字段语义

- `profileId` 用于诊断、profileId 调用模式和测试命名
- `providerType` 标识应选择哪种 provider 实现
- `endpoint` 描述 provider 接入地址
- `region` 为区域感知型 provider 预留
- `bucket` 表示 provider 侧的容器名称
- `properties` 承载 provider 专属扩展配置
- `credentialRef` 指向凭证解析入口，而不限定凭证存储位置

core 模型不应把静态 AK/SK 之类字段直接固化为一等属性，因为未来认证方式可能包括临时凭证、令牌交换或外部密钥系统。

### 校验边界

`StorageProfile` 需要具备足够的结构以支撑路由和 provider 调用，但校验职责要分层：

- 构造器或 builder 校验明显的输入形态问题，例如必填字段为空
- router 校验是否具备可路由性，例如缺少 `providerType`
- provider 校验后端专属配置是否完整

这样既能保证 `storeport-core` 足够严格，又不会把 provider 知识提前塞进 core。

### 本地文件系统 Provider 配置

V1 的第一个真实 provider 是本地文件系统 provider。

它的根目录必须通过以下配置项提供：

- `StorageProfile.properties["rootDir"]`

这被明确视为 provider 专属配置，而不是 core 公共字段。

本地文件系统 provider 的路径模型为：

```text
<rootDir>/<bucket>/<objectKey>
```

其中：

- `rootDir` 是 provider 专属的本地存储根目录
- `bucket` 仍使用 `StorageProfile` 中的通用容器字段
- `objectKey` 可以包含层级路径段

## 凭证抽象

凭证解析必须通过独立接口抽象出来。

```java
public interface StorageCredentialProvider {
    StorageCredentials resolve(CredentialRef credentialRef);
}
```

这样做的好处是：

- 凭证不与 core 配置模型直接绑定
- 应用可以从配置文件、环境变量、密钥系统、KMS 或数据库中解析凭证
- provider 模块可以专注于存储行为，而不是秘密管理

### 失败规则

凭证解析不得返回 `null`。

当凭证无法解析或不可用时，必须抛出明确的 StorePort 异常，例如 `StorageCredentialException`。

## Profile 解析

应用并不一定愿意每次都传入完整 `StorageProfile`。

为了支持基于 profileId 的调用方式，定义：

```java
public interface StorageProfileResolver {
    StorageProfile resolve(String profileId);
}
```

这使以下来源成为可能：

- 配置文件
- 数据库
- 缓存
- 远程配置系统

StorePort 不规定 profile 的存储位置和生命周期管理方式。

### 失败规则

profile 解析不得返回 `null`。

当 profile 不存在时，必须抛出明确的 StorePort 异常，例如 `StorageProfileNotFoundException`。

## Provider 契约

每个 provider 模块都必须实现相同的基础 provider 接口。

```java
public interface StorageProvider {
    String getProviderType();

    PutObjectResult put(StorageProfile profile, PutObjectRequest request);
    StoredObject get(StorageProfile profile, GetObjectRequest request);
    void delete(StorageProfile profile, DeleteObjectRequest request);
    boolean exists(StorageProfile profile, ExistsObjectRequest request);
    ObjectMetadata stat(StorageProfile profile, StatObjectRequest request);
}
```

这个契约保证所有 provider 围绕同一组稳定能力对齐。

### Provider 职责边界

`StorageProvider` 负责：

- 将 StorePort 请求翻译为后端 SDK 调用
- 将后端失败翻译为 StorePort 异常
- 校验后端专属配置要求
- 遵守 StorePort 的资源生命周期契约

`StorageProvider` 不负责：

- 决定应用该使用哪个 profile
- 按 `profileId` 加载 profile
- 规定凭证必须存在哪里
- 承担业务路由规则

## 本地文件系统 Provider 设计

V1 必须包含一个最小真实 provider 实现：`storeport-provider-localfs`。

它的目标不是成为复杂的文件管理库，而是在远程 provider 尚未实现前，用一个真实后端来验证 StorePort 抽象本身是否成立。

### 能力范围

本地文件系统 provider 在 V1 只实现基础契约：

- `put`
- `get`
- `delete`
- `exists`
- `stat`

V1 不应额外暴露本地 provider 专属公共能力。

### Bucket 与对象映射

该 provider 的存储映射方式如下：

- 一个已配置的 `rootDir`
- `rootDir` 下的一个 bucket 子目录
- 根据 `objectKey` 解析出的一个文件路径

示例：

- `rootDir=/data/storeport`
- `bucket=public-assets`
- `objectKey=images/2026/a.png`

最终路径：

- `/data/storeport/public-assets/images/2026/a.png`

### 路径安全规则

本地文件系统 provider 必须支持层级 objectKey，但必须同时执行严格的路径安全校验。

规则如下：

- 允许 `images/2026/a.png` 这类层级 key
- 禁止绝对路径
- 禁止 `..` 路径穿越
- 规范化后的最终路径必须始终位于 `<rootDir>/<bucket>` 之下
- 安全校验必须基于规范化后的路径语义，不能只做简单字符串匹配

这是本地文件系统 provider 的强制要求，因为路径穿越是这类实现中风险最高的问题。

### 异常映射预期

本地文件系统 provider 应按一致语义映射异常。

建议映射示例：

- 缺少 `rootDir` 配置 -> `StorageInvalidConfigException`
- bucket 为空或 provider profile 不可用 -> `StorageInvalidConfigException`
- `objectKey` 路径非法 -> `StorageInvalidRequestException`
- 对象不存在 -> `StorageNotFoundException`
- 权限不足 -> `StorageAccessDeniedException`
- 一般文件 I/O 失败 -> `StorageOperationException`

## Router 设计

路由属于独立的组合职责，应放在 `storeport-router` 中。

接口示例：

```java
public interface StorageRouter {
    StorageProvider route(StorageProfile profile);
}
```

推荐默认实现：

```java
public final class DefaultStorageRouter implements StorageRouter {
    private final Map<String, StorageProvider> providers;
}
```

### Router 职责

- 根据 `providerType` 解析目标 provider
- 在找不到 provider 时尽早失败
- 在调用 provider 前完成基础可路由性校验

### Router 非职责

- 不做凭证解析
- 不做后端 SDK 翻译
- 不展开 provider 专属选项
- 不承担应用层路由策略

### 默认 Client 组合方式

router 模块应提供默认 `StorageClient` 实现，例如 `RoutingStorageClient`。

它的分发流程应为：

1. 接收应用侧公共调用
2. 如果通过 `profileId` 调用，则先解析出 `StorageProfile`
3. 基于 profile 路由到目标 `StorageProvider`
4. 将 request 委派给 provider 执行
5. 保持 StorePort 异常语义，不在 router 层重复翻译 provider 已翻译的异常

### Provider 注册模型

V1 推荐使用显式注册。

默认注册模型如下：

- provider 实例由外部显式传入
- 以 `providerType` 为键保存
- 重复注册在构造期或初始化期直接失败

`ServiceLoader` 等自动发现机制可以后续增加，但 V1 不应把它设为必需能力。

## 错误模型

provider SDK 异常必须翻译为 StorePort 异常。

建议异常层次：

- `StorageException`
- `StorageInvalidRequestException`
- `StorageInvalidConfigException`
- `StorageNotFoundException`
- `StorageAccessDeniedException`
- `StorageConflictException`
- `StorageTimeoutException`
- `StorageOperationException`
- `StorageProfileNotFoundException`
- `StorageCredentialException`

设计规则：

- 公共 API 中绝不暴露 provider SDK 异常类型
- 语义等价的 provider 失败应映射到相同的 StorePort 异常类型
- 异常信息应足够诊断问题，但不能泄漏敏感信息
- 在抽象层不要静默重试，除非未来专门设计该能力

## 扩展策略

core API 需要保持小而稳，但架构上必须支持未来扩展。

推荐扩展点：

- `StorageProfile.properties`
- `StorageCredentialProvider`
- 面向能力的 provider 子接口

未来高级能力可以通过独立接口引入，例如：

- `ObjectUrlProvider`
- `CopyObjectStorageProvider`
- `MultipartUploadStorageProvider`

这些能力不应强塞进第一版基础契约。

## 测试策略

不同 provider 的行为一致性应通过 `storeport-testing-kit` 中的共享契约测试来保证。

### Testing-Kit 范围

`storeport-testing-kit` 应提供：

- provider 契约测试套件
- provider 测试上下文抽象
- 通用存储行为断言
- 测试数据与清理约定

### Provider 契约覆盖范围

共享契约测试至少应覆盖：

- 上传后可下载
- 上传后通过 `stat` 验证元数据一致性
- 删除后对象不存在
- 不存在对象的异常映射
- 非法配置的异常映射
- 权限不足的异常映射
- overwrite 行为
- `StoredObject` 的资源关闭行为
- 层级 key 行为
- 非法路径拒绝行为

### 测试上下文形态

每个未来 provider 的测试套件都应提供一个上下文抽象，用于提供：

- 被测 provider
- 一个有效的 `StorageProfile`
- 一个非法的 `StorageProfile`
- 在可行时提供一个无权限 `StorageProfile`
- 唯一对象 key 前缀
- 测试前后清理能力

### 行为约束

testing-kit 应强制以下原则：

- 每个测试都使用唯一 object key
- 测试验证的是行为，不是 provider 内部实现细节
- 测试不假定 provider 专属的 ETag 格式
- 只有在后端确实需要时，才允许一个严格受限的一致性等待窗口
- 测试必须验证 `StoredObject` 的资源生命周期契约

## 版本与发布策略

推荐版本演进路径：

- 从 `0.x` 开始
- 先稳定 `StorageClient`、request 模型、`StorageProfile` 和异常契约
- 只有在真实 provider 验证过行为和扩展点之后，才考虑发布 `1.0`

建议：

- 把 `storeport-core` 视为最稳定的模块
- request 形态和异常形态都属于高成本兼容性决策
- 通过 `storeport-testing-kit` 发现契约漂移，再考虑增加更多 provider

## 推荐实现顺序

进入代码实现阶段后，建议顺序为：

1. `storeport-core`
2. `storeport-provider-localfs`
3. `storeport-testing-kit`
4. `storeport-router`

原因：

- core 契约必须先稳定
- 本地文件系统 provider 能尽早给 core 契约一个真实实现
- testing-kit 能在 router 组合逻辑落地前，先基于真实实现反向验证 core 契约是否足够稳
- router 在 core 抽象与测试预期明确后会更容易实现

## 有意延后的开放问题

以下主题被明确延后，不在 V1 设计中定稿：

- 异步 API 设计
- 签名 URL 能力设计
- 对象列表模型
- multipart 上传契约
- Spring Boot 自动装配模型
- provider 专属属性命名规范

这些内容是有意延后的，以保持第一版公共契约小而稳定。
