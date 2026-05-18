# StorePort
A vendor-neutral object storage abstraction and routing library for Java.

## Modules

- `storeport-core`: 公共 API、请求模型、异常体系
- `storeport-http-spring-boot-demo`: 最小可运行的 Spring Boot 只读示例应用
- `storeport-http-spring`: 基于 Spring Web 的资源只读 HTTP 适配层
- `storeport-provider-localfs`: 本地文件系统 provider
- `storeport-provider-memory`: 进程内内存 provider
- `storeport-testing-kit`: provider 契约测试支持
- `storeport-router`: 默认路由与客户端实现
- `storeport-support-basic`: 基于内存映射的 profile/credential 默认实现

## Quick Start

```java
StorageProfile profile = StorageProfile.builder()
    .profileId("local-dev")
    .providerType("localfs")
    .bucket("assets")
    .properties(Map.of("rootDir", "/data/storeport"))
    .build();

StorageProvider provider = new LocalFileSystemStorageProvider();
StorageRouter router = new DefaultStorageRouter(Map.of(provider.getProviderType(), provider));
StorageProfileResolver resolver = new MapBackedStorageProfileResolver(Map.of(profile.profileId(), profile));
StorageClient client = new RoutingStorageClient(router, resolver);

client.validate("local-dev");
```

### Local File System Provider

`storeport-provider-localfs` 通过 `properties.rootDir` 指定根目录，并使用 `bucket` 作为对象命名空间目录。

```java
PutObjectRequest request = new PutObjectRequest(
    "images/logo.txt",
    new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
    5L,
    "text/plain",
    Map.of("source", "demo"),
    true
);

client.put("local-dev", request);
```

### In-Memory Provider

`storeport-provider-memory` 通过 `properties.namespace` 提供进程内隔离命名空间，适合测试、演示和轻量场景。

```java
StorageProfile memoryProfile = StorageProfile.builder()
    .profileId("memory-dev")
    .providerType("memory")
    .bucket("assets")
    .properties(Map.of("namespace", "demo-space"))
    .build();
```

### Profile Validation

`StorageClient` 提供了统一的显式自检入口，适合在应用启动期提前发现配置错误。

```java
client.validate(profile);
client.validate("local-dev");
```

如果需要在启动期批量校验多个 profile，可以使用 `BatchStorageProfileValidator`：

```java
BatchStorageProfileValidator validator = new BatchStorageProfileValidator(router);
validator.validateAll(Map.of(
    profile.profileId(), profile
));
```

如果希望保留全部校验结果而不是遇错即停，可以使用汇总模式：

```java
BatchValidationReport report = validator.collectAll(Map.of(
    profile.profileId(), profile
));

if (report.hasFailures()) {
    report.invalidProfileIds().forEach(System.out::println);
}
```

`failures()` 返回的是只读错误视图，包含异常类型名称和错误消息，适合直接用于日志、健康检查输出或运维展示。
如果需要快速展示整体状态，也可以直接使用 `totalCount()`、`successCount()`、`failureCount()` 和 `isAllValid()`。

### HTTP Read API

`storeport-http-spring` 提供最小只读 HTTP 适配层，当前聚焦资源读取能力：

- `GET /objects/{profileId}?objectKey=...`：返回资源内容
- `HEAD /objects/{profileId}?objectKey=...`：只返回状态码和资源响应头

响应头会尽量映射对象元数据，包括 `Content-Type`、`Content-Length`、`ETag` 以及以 `X-StorePort-Meta-*` 暴露的自定义 metadata。

如果你想直接启动后用 `curl` 验证，可以使用 `storeport-http-spring-boot-demo`：

```bash
mvn -q -pl storeport-http-spring-boot-demo -am spring-boot:run \
  -Dspring-boot.run.arguments="--storeport.demo.profile-id=local-demo --storeport.demo.root-dir=/tmp/storeport-demo --storeport.demo.bucket=assets"
```

启动后会默认预置 `images/logo.txt`，因此可直接读取资源：

```bash
curl "http://localhost:8080/objects/local-demo?objectKey=images/logo.txt"
curl -I "http://localhost:8080/objects/local-demo?objectKey=images/logo.txt"
```

如果你希望利用标准 HTTP 条件读取减少重复传输，也可以先读取 `ETag`，再发起条件请求：

```bash
curl -I "http://localhost:8080/objects/local-demo?objectKey=images/logo.txt"
curl -H 'If-None-Match: "<etag-from-head>"' \
  "http://localhost:8080/objects/local-demo?objectKey=images/logo.txt"
```

如果你希望直接以结构化 JSON 方式读取资源元信息，可以访问：

```bash
curl "http://localhost:8080/objects/local-demo/metadata?objectKey=images/logo.txt"
```

如果你希望浏览某个 profile 下的已保存对象，可以访问列表接口：

```bash
curl "http://localhost:8080/objects/local-demo/list?limit=10"
curl "http://localhost:8080/objects/local-demo/list?prefix=images/&limit=10"
```

## Build

```bash
mvn test
```
