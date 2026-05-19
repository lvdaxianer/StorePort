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

典型返回如下：

```json
{
  "objectKey": "images/logo.txt",
  "contentLength": 20,
  "contentType": "text/plain",
  "etag": "7a8d0f...",
  "lastModified": "2026-05-18T09:24:02.000Z",
  "metadata": {
    "source": "demo-bootstrap"
  }
}
```

如果你希望浏览某个 profile 下的已保存对象，可以访问列表接口：

```bash
curl "http://localhost:8080/objects/local-demo/list?limit=10"
curl "http://localhost:8080/objects/local-demo/list?prefix=images/&limit=10"
curl "http://localhost:8080/objects/local-demo/list?prefix=images/&delimiter=/&limit=10"
curl "http://localhost:8080/objects/local-demo/list?prefix=images/&delimiter=/&recursive=true&limit=10"
curl "http://localhost:8080/objects/local-demo/list?limit=1&cursor=docs/readme.txt"
```

平铺列表会返回对象集合：

```json
{
  "objects": [
    {
      "objectKey": "docs/readme.txt",
      "contentLength": 18,
      "contentType": "text/plain",
      "etag": "3c2b1a...",
      "lastModified": "2026-05-18T09:24:02.000Z",
      "metadata": {
        "source": "demo-bootstrap"
      }
    },
    {
      "objectKey": "images/logo.txt",
      "contentLength": 20,
      "contentType": "text/plain",
      "etag": "7a8d0f...",
      "lastModified": "2026-05-18T09:24:02.000Z",
      "metadata": {
        "source": "demo-bootstrap"
      }
    }
  ],
  "commonPrefixes": [],
  "nextCursor": null,
  "truncated": false
}
```

目录视图适合只看当前层：

```bash
curl "http://localhost:8080/objects/local-demo/list?prefix=&delimiter=/&limit=10"
```

典型返回如下：

```json
{
  "objects": [],
  "commonPrefixes": [
    "docs/",
    "images/"
  ],
  "nextCursor": null,
  "truncated": false
}
```

递归目录视图会展开返回全部对象，不再返回 `commonPrefixes`：

```bash
curl "http://localhost:8080/objects/local-demo/list?prefix=&delimiter=/&recursive=true&limit=10"
```

分页场景下，`nextCursor` 可能是原始对象键，也可能是 StorePort 为避免同名目录/对象歧义生成的不透明游标；调用方应原样回填到下一次请求：

```bash
curl "http://localhost:8080/objects/local-demo/list?limit=1"
curl "http://localhost:8080/objects/local-demo/list?limit=1&cursor=docs/readme.txt"
```

当请求参数非法时，HTTP 层会返回统一的 400 JSON：

```bash
curl "http://localhost:8080/objects/local-demo/list?delimiter=-"
curl "http://localhost:8080/objects/local-demo/list?limit=0"
```

典型错误响应如下：

```json
{
  "code": "INVALID_REQUEST",
  "message": "delimiter must be / when provided",
  "status": 400,
  "path": "/objects/local-demo/list",
  "timestamp": "2026-05-18T09:24:02.000Z"
}
```

## Build

```bash
mvn test
```
