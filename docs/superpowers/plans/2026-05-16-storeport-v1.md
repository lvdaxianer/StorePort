# StorePort V1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build StorePort V1 as a Java 17 multi-module library with stable core abstractions, one real local file system provider, reusable provider contract tests, and a default router-based client.

**Architecture:** Use Maven multi-module layout. `storeport-core` defines stable public abstractions and exceptions, `storeport-provider-localfs` provides the first concrete backend using Java NIO, `storeport-testing-kit` provides reusable provider contract tests, and `storeport-router` composes profile resolution with provider routing for application-facing usage.

**Tech Stack:** Java 17, Maven, JUnit 5, Java NIO, Maven Surefire, Maven Compiler Plugin

---

## Planned File Structure

### Root

- Create: `pom.xml`
- Modify: `README.md`

### `storeport-core`

- Create: `storeport-core/pom.xml`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageClient.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProvider.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProfile.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/CredentialRef.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageCredentials.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProfileResolver.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageCredentialProvider.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/PutObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/GetObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/DeleteObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/ExistsObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/StatObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/PutObjectResult.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/ObjectMetadata.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/StoredObject.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageInvalidRequestException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageInvalidConfigException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageNotFoundException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageAccessDeniedException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageConflictException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageTimeoutException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageOperationException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageProfileNotFoundException.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/StorageCredentialException.java`
- Create: `storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/StorageProfileTest.java`
- Create: `storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/model/RequestModelTest.java`
- Create: `storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/model/StoredObjectTest.java`

### `storeport-provider-localfs`

- Create: `storeport-provider-localfs/pom.xml`
- Create: `storeport-provider-localfs/src/main/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFileSystemStorageProvider.java`
- Create: `storeport-provider-localfs/src/main/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFsPaths.java`
- Create: `storeport-provider-localfs/src/test/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFileSystemStorageProviderTest.java`
- Create: `storeport-provider-localfs/src/test/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFsContractTest.java`

### `storeport-testing-kit`

- Create: `storeport-testing-kit/pom.xml`
- Create: `storeport-testing-kit/src/main/java/cc/lvdaxianerplus/storeport/testing/StorageProviderContractContext.java`
- Create: `storeport-testing-kit/src/test/java/cc/lvdaxianerplus/storeport/testing/StorageProviderContract.java`

### `storeport-router`

- Create: `storeport-router/pom.xml`
- Create: `storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/StorageRouter.java`
- Create: `storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/DefaultStorageRouter.java`
- Create: `storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/RoutingStorageClient.java`
- Create: `storeport-router/src/test/java/cc/lvdaxianerplus/storeport/router/RoutingStorageClientTest.java`

## Task 1: Bootstrap Build And Core Profile Primitives

**Files:**
- Create: `pom.xml`
- Create: `storeport-core/pom.xml`
- Create: `storeport-provider-localfs/pom.xml`
- Create: `storeport-testing-kit/pom.xml`
- Create: `storeport-router/pom.xml`
- Create: `storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/StorageProfileTest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProfile.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/CredentialRef.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageCredentials.java`

- [ ] **Step 1: Create the multi-module Maven skeleton and a failing `StorageProfile` test**

```xml
<!-- /Users/lvdaxianer/workspace/my/project/StorePort/pom.xml -->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>cc.lvdaxianerplus</groupId>
    <artifactId>storeport-parent</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <modules>
        <module>storeport-core</module>
        <module>storeport-provider-localfs</module>
        <module>storeport-testing-kit</module>
        <module>storeport-router</module>
    </modules>

    <properties>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <junit.version>5.10.2</junit.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.junit.jupiter</groupId>
                <artifactId>junit-jupiter</artifactId>
                <version>${junit.version}</version>
                <scope>test</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>3.13.0</version>
                    <configuration>
                        <release>${maven.compiler.release}</release>
                    </configuration>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-surefire-plugin</artifactId>
                    <version>3.2.5</version>
                    <configuration>
                        <useModulePath>false</useModulePath>
                    </configuration>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

```xml
<!-- /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/pom.xml -->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>cc.lvdaxianerplus</groupId>
        <artifactId>storeport-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>
    <artifactId>storeport-core</artifactId>
    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

```xml
<!-- /Users/lvdaxianer/workspace/my/project/StorePort/storeport-provider-localfs/pom.xml -->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>cc.lvdaxianerplus</groupId>
        <artifactId>storeport-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>
    <artifactId>storeport-provider-localfs</artifactId>
    <dependencies>
        <dependency>
            <groupId>cc.lvdaxianerplus</groupId>
            <artifactId>storeport-core</artifactId>
            <version>${project.version}</version>
        </dependency>
    </dependencies>
</project>
```

```xml
<!-- /Users/lvdaxianer/workspace/my/project/StorePort/storeport-testing-kit/pom.xml -->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>cc.lvdaxianerplus</groupId>
        <artifactId>storeport-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>
    <artifactId>storeport-testing-kit</artifactId>
    <dependencies>
        <dependency>
            <groupId>cc.lvdaxianerplus</groupId>
            <artifactId>storeport-core</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

```xml
<!-- /Users/lvdaxianer/workspace/my/project/StorePort/storeport-router/pom.xml -->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>cc.lvdaxianerplus</groupId>
        <artifactId>storeport-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>
    <artifactId>storeport-router</artifactId>
    <dependencies>
        <dependency>
            <groupId>cc.lvdaxianerplus</groupId>
            <artifactId>storeport-core</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/StorageProfileTest.java
package cc.lvdaxianerplus.storeport.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class StorageProfileTest {

    @Test
    void shouldRejectBlankProviderType() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            StorageProfile.builder()
                .profileId("local-dev")
                .providerType(" ")
                .bucket("assets")
                .properties(Map.of("rootDir", "/tmp/storeport"))
                .build()
        );

        assertEquals("providerType must not be blank", error.getMessage());
    }

    @Test
    void shouldExposeImmutableProperties() {
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", "/tmp/storeport"))
            .build();

        assertEquals("/tmp/storeport", profile.properties().get("rootDir"));
        assertThrows(UnsupportedOperationException.class, () -> profile.properties().put("x", "y"));
    }
}
```

- [ ] **Step 2: Run the core test to verify it fails**

Run: `mvn -q -pl storeport-core -am -Dtest=StorageProfileTest test`

Expected: FAIL with compilation errors because `StorageProfile`, `CredentialRef`, or `StorageCredentials` do not exist yet.

- [ ] **Step 3: Implement the profile primitives and make the test pass**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/CredentialRef.java
package cc.lvdaxianerplus.storeport.core;

import java.util.Map;

public record CredentialRef(String type, String value, Map<String, String> attributes) {

    public CredentialRef {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("type must not be blank");
        }
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("value must not be blank");
        }
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageCredentials.java
package cc.lvdaxianerplus.storeport.core;

import java.util.Map;

public record StorageCredentials(Map<String, String> attributes) {

    public StorageCredentials {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProfile.java
package cc.lvdaxianerplus.storeport.core;

import java.util.Map;

public final class StorageProfile {

    private final String profileId;
    private final String providerType;
    private final String endpoint;
    private final String region;
    private final String bucket;
    private final Map<String, String> properties;
    private final CredentialRef credentialRef;

    private StorageProfile(Builder builder) {
        this.profileId = builder.profileId;
        this.providerType = requireNonBlank(builder.providerType, "providerType");
        this.endpoint = normalize(builder.endpoint);
        this.region = normalize(builder.region);
        this.bucket = requireNonBlank(builder.bucket, "bucket");
        this.properties = builder.properties == null ? Map.of() : Map.copyOf(builder.properties);
        this.credentialRef = builder.credentialRef;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String profileId() {
        return profileId;
    }

    public String providerType() {
        return providerType;
    }

    public String endpoint() {
        return endpoint;
    }

    public String region() {
        return region;
    }

    public String bucket() {
        return bucket;
    }

    public Map<String, String> properties() {
        return properties;
    }

    public CredentialRef credentialRef() {
        return credentialRef;
    }

    public static final class Builder {
        private String profileId;
        private String providerType;
        private String endpoint;
        private String region;
        private String bucket;
        private Map<String, String> properties;
        private CredentialRef credentialRef;

        public Builder profileId(String profileId) {
            this.profileId = normalize(profileId);
            return this;
        }

        public Builder providerType(String providerType) {
            this.providerType = providerType;
            return this;
        }

        public Builder endpoint(String endpoint) {
            this.endpoint = endpoint;
            return this;
        }

        public Builder region(String region) {
            this.region = region;
            return this;
        }

        public Builder bucket(String bucket) {
            this.bucket = bucket;
            return this;
        }

        public Builder properties(Map<String, String> properties) {
            this.properties = properties;
            return this;
        }

        public Builder credentialRef(CredentialRef credentialRef) {
            this.credentialRef = credentialRef;
            return this;
        }

        public StorageProfile build() {
            return new StorageProfile(this);
        }
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
```

- [ ] **Step 4: Run the test suite and verify it passes**

Run: `mvn -q -pl storeport-core -am -Dtest=StorageProfileTest test`

Expected: PASS with 2 tests run and 0 failures.

- [ ] **Step 5: Commit**

```bash
git add pom.xml storeport-core/pom.xml storeport-provider-localfs/pom.xml storeport-testing-kit/pom.xml storeport-router/pom.xml storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/CredentialRef.java storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageCredentials.java storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProfile.java storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/StorageProfileTest.java
git commit -F - <<'EOF'
build(core): 初始化多模块构建与基础 profile 模型

建立 StorePort 的 Maven 多模块骨架，并补齐首批核心值对象，
为后续请求模型、provider 实现和契约测试提供稳定基础。

- 新增父 POM 与四个子模块 POM
- 配置 Java 17、Surefire 和 JUnit 5
- 实现 StorageProfile、CredentialRef、StorageCredentials
- 通过单元测试锁定 profile 校验与不可变属性行为

影响范围：
- 新增构建骨架
- 新增 core 基础值对象
- 尚未引入 provider 与 router 逻辑

兼容性与风险：
- 当前仅建立基础结构，无运行时破坏性影响
- 后续新增字段时必须保持 StorageProfile 的不可变语义

Refs: StorePort V1 实现计划任务一
EOF
```

## Task 2: Implement Core Contracts, Models, And Exceptions

**Files:**
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageClient.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProvider.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProfileResolver.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageCredentialProvider.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/PutObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/GetObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/DeleteObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/ExistsObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/StatObjectRequest.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/PutObjectResult.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/ObjectMetadata.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/StoredObject.java`
- Create: `storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/exception/*.java`
- Create: `storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/model/RequestModelTest.java`
- Create: `storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/model/StoredObjectTest.java`

- [ ] **Step 1: Write failing tests for request validation and stream closing**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/model/RequestModelTest.java
package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RequestModelTest {

    @Test
    void shouldRejectNegativeContentLength() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new PutObjectRequest("images/a.png", new ByteArrayInputStream(new byte[] {1}), -1L, "image/png", Map.of(), false)
        );

        assertEquals("contentLength must be greater than or equal to 0", error.getMessage());
    }

    @Test
    void shouldCopyMetadataToImmutableMap() {
        PutObjectRequest request = new PutObjectRequest(
            "images/a.png",
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            "image/png",
            Map.of("k", "v"),
            false
        );

        assertEquals("v", request.metadata().get("k"));
        assertThrows(UnsupportedOperationException.class, () -> request.metadata().put("x", "y"));
    }
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/test/java/cc/lvdaxianerplus/storeport/core/model/StoredObjectTest.java
package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StoredObjectTest {

    @Test
    void shouldCloseUnderlyingStream() throws IOException {
        TrackingInputStream inputStream = new TrackingInputStream(new byte[] {1, 2, 3});
        StoredObject object = new StoredObject("images/a.png", inputStream, 3L, "image/png", Map.of());

        object.close();

        assertEquals(true, inputStream.closed);
    }

    private static final class TrackingInputStream extends ByteArrayInputStream {
        private boolean closed;

        private TrackingInputStream(byte[] buf) {
            super(buf);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
```

- [ ] **Step 2: Run the core tests to verify they fail**

Run: `mvn -q -pl storeport-core -am -Dtest=RequestModelTest,StoredObjectTest test`

Expected: FAIL with compilation errors because request models, `StoredObject`, interfaces, or exception classes do not exist yet.

- [ ] **Step 3: Implement the core API, models, and exceptions**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageClient.java
package cc.lvdaxianerplus.storeport.core;

import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;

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

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/StorageProvider.java
package cc.lvdaxianerplus.storeport.core;

import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;

public interface StorageProvider {
    String getProviderType();
    PutObjectResult put(StorageProfile profile, PutObjectRequest request);
    StoredObject get(StorageProfile profile, GetObjectRequest request);
    void delete(StorageProfile profile, DeleteObjectRequest request);
    boolean exists(StorageProfile profile, ExistsObjectRequest request);
    ObjectMetadata stat(StorageProfile profile, StatObjectRequest request);
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/PutObjectRequest.java
package cc.lvdaxianerplus.storeport.core.model;

import java.io.InputStream;
import java.util.Map;

public record PutObjectRequest(
    String objectKey,
    InputStream content,
    long contentLength,
    String contentType,
    Map<String, String> metadata,
    boolean overwrite
) {
    public PutObjectRequest {
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        }
        if (content == null) {
            throw new IllegalArgumentException("content must not be null");
        }
        if (contentLength < 0) {
            throw new IllegalArgumentException("contentLength must be greater than or equal to 0");
        }
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
        contentType = contentType == null || contentType.isBlank() ? null : contentType;
    }
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/StoredObject.java
package cc.lvdaxianerplus.storeport.core.model;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

public final class StoredObject implements AutoCloseable {
    private final String objectKey;
    private final InputStream content;
    private final long contentLength;
    private final String contentType;
    private final Map<String, String> metadata;

    public StoredObject(String objectKey, InputStream content, long contentLength, String contentType, Map<String, String> metadata) {
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        }
        if (content == null) {
            throw new IllegalArgumentException("content must not be null");
        }
        this.objectKey = objectKey;
        this.content = content;
        this.contentLength = contentLength;
        this.contentType = contentType == null || contentType.isBlank() ? null : contentType;
        this.metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public String objectKey() { return objectKey; }
    public InputStream content() { return content; }
    public long contentLength() { return contentLength; }
    public String contentType() { return contentType; }
    public Map<String, String> metadata() { return metadata; }

    @Override
    public void close() throws IOException {
        content.close();
    }
}
```

```java
// Create one file per exception under /exception, all extending StorageException.
package cc.lvdaxianerplus.storeport.core.exception;

public class StorageException extends RuntimeException {
    public StorageException(String message) { super(message); }
    public StorageException(String message, Throwable cause) { super(message, cause); }
}
```

```java
// Example sibling exception file: StorageInvalidRequestException.java
package cc.lvdaxianerplus.storeport.core.exception;

public final class StorageInvalidRequestException extends StorageException {
    public StorageInvalidRequestException(String message) { super(message); }
    public StorageInvalidRequestException(String message, Throwable cause) { super(message, cause); }
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-core/src/main/java/cc/lvdaxianerplus/storeport/core/model/GetObjectRequest.java
package cc.lvdaxianerplus.storeport.core.model;

public record GetObjectRequest(String objectKey) {
    public GetObjectRequest {
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        }
    }
}
```

```java
// Repeat the same validation shape for DeleteObjectRequest, ExistsObjectRequest, and StatObjectRequest.
// Add PutObjectResult and ObjectMetadata as immutable records with defensive copies for metadata maps.
```

- [ ] **Step 4: Run the core module tests**

Run: `mvn -q -pl storeport-core -am test`

Expected: PASS with `StorageProfileTest`, `RequestModelTest`, and `StoredObjectTest` all green.

- [ ] **Step 5: Commit**

```bash
git add storeport-core/src/main/java storeport-core/src/test/java
git commit -F - <<'EOF'
feat(core): 实现公共存储契约与基础模型

完成 StorePort V1 的 core 模块主体，建立统一的公共 API、
请求响应模型、资源关闭语义与异常体系。

- 新增 StorageClient、StorageProvider、解析器接口
- 实现请求模型、结果模型和 StoredObject
- 建立核心异常层次
- 通过测试锁定请求校验和流关闭行为

影响范围：
- 新增 core 公共接口与模型
- 为 provider、router、testing-kit 提供稳定依赖

兼容性与风险：
- 这些类型属于后续高成本兼容性面，命名和字段调整要谨慎
- StoredObject 的 close 语义后续不得改变

Refs: StorePort V1 实现计划任务二
EOF
```

## Task 3: Implement The Local File System Provider

**Files:**
- Create: `storeport-provider-localfs/src/test/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFileSystemStorageProviderTest.java`
- Create: `storeport-provider-localfs/src/main/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFsPaths.java`
- Create: `storeport-provider-localfs/src/main/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFileSystemStorageProvider.java`

- [ ] **Step 1: Write failing tests for happy-path storage and path safety**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-provider-localfs/src/test/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFileSystemStorageProviderTest.java
package cc.lvdaxianerplus.storeport.provider.localfs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileSystemStorageProviderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldStoreAndReadHierarchicalObjectKey() throws IOException {
        LocalFileSystemStorageProvider provider = new LocalFileSystemStorageProvider();
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        provider.put(profile, new PutObjectRequest(
            "images/2026/a.txt",
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            5L,
            "text/plain",
            Map.of("author", "codex"),
            true
        ));

        try (StoredObject object = provider.get(profile, new GetObjectRequest("images/2026/a.txt"))) {
            assertEquals("hello", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
        }

        assertEquals(true, provider.exists(profile, new ExistsObjectRequest("images/2026/a.txt")));
    }

    @Test
    void shouldRejectPathTraversal() {
        LocalFileSystemStorageProvider provider = new LocalFileSystemStorageProvider();
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        assertThrows(StorageInvalidRequestException.class, () ->
            provider.get(profile, new GetObjectRequest("../secret.txt"))
        );
    }

    @Test
    void shouldDeleteStoredObject() {
        LocalFileSystemStorageProvider provider = new LocalFileSystemStorageProvider();
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        provider.put(profile, new PutObjectRequest(
            "images/delete-me.txt",
            new ByteArrayInputStream("bye".getBytes(StandardCharsets.UTF_8)),
            3L,
            "text/plain",
            Map.of(),
            true
        ));

        provider.delete(profile, new DeleteObjectRequest("images/delete-me.txt"));

        assertFalse(provider.exists(profile, new ExistsObjectRequest("images/delete-me.txt")));
        assertThrows(StorageNotFoundException.class, () -> provider.get(profile, new GetObjectRequest("images/delete-me.txt")));
    }
}
```

- [ ] **Step 2: Run the localfs tests and verify they fail**

Run: `mvn -q -pl storeport-provider-localfs -am -Dtest=LocalFileSystemStorageProviderTest test`

Expected: FAIL with compilation errors because the provider and path helper do not exist yet.

- [ ] **Step 3: Implement the provider with normalized-path safety checks**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-provider-localfs/src/main/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFsPaths.java
package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import java.nio.file.Path;

final class LocalFsPaths {

    Path rootDirectory(StorageProfile profile) {
        String rootDir = profile.properties().get("rootDir");
        if (rootDir == null || rootDir.isBlank()) {
            throw new StorageInvalidConfigException("localfs profile requires properties.rootDir");
        }
        return Path.of(rootDir).normalize();
    }

    Path bucketDirectory(StorageProfile profile) {
        Path bucketPath = rootDirectory(profile).resolve(profile.bucket()).normalize();
        if (!bucketPath.startsWith(rootDirectory(profile))) {
            throw new StorageInvalidConfigException("bucket path must stay within rootDir");
        }
        return bucketPath;
    }

    Path objectPath(StorageProfile profile, String objectKey) {
        Path keyPath = Path.of(objectKey);
        if (keyPath.isAbsolute()) {
            throw new StorageInvalidRequestException("objectKey must not be an absolute path");
        }
        Path normalized = bucketDirectory(profile).resolve(keyPath).normalize();
        if (!normalized.startsWith(bucketDirectory(profile))) {
            throw new StorageInvalidRequestException("objectKey must stay within bucket root");
        }
        return normalized;
    }
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-provider-localfs/src/main/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFileSystemStorageProvider.java
package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageAccessDeniedException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.exception.StorageOperationException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.Map;

public final class LocalFileSystemStorageProvider implements StorageProvider {

    private final LocalFsPaths paths = new LocalFsPaths();

    @Override
    public String getProviderType() {
        return "localfs";
    }

    @Override
    public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
        Path target = paths.objectPath(profile, request.objectKey());
        try {
            Files.createDirectories(target.getParent());
            if (!request.overwrite() && Files.exists(target)) {
                throw new StorageOperationException("object already exists: " + request.objectKey());
            }
            Files.copy(request.content(), target, StandardCopyOption.REPLACE_EXISTING);
            return new PutObjectResult(request.objectKey(), null, request.contentLength(), request.contentType());
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to store object: " + request.objectKey(), error);
        }
    }

    @Override
    public StoredObject get(StorageProfile profile, GetObjectRequest request) {
        Path path = paths.objectPath(profile, request.objectKey());
        if (!Files.exists(path)) {
            throw new StorageNotFoundException("object not found: " + request.objectKey());
        }
        try {
            return new StoredObject(
                request.objectKey(),
                Files.newInputStream(path, StandardOpenOption.READ),
                Files.size(path),
                Files.probeContentType(path),
                Map.of()
            );
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to read object: " + request.objectKey(), error);
        }
    }

    @Override
    public void delete(StorageProfile profile, DeleteObjectRequest request) {
        Path path = paths.objectPath(profile, request.objectKey());
        try {
            Files.deleteIfExists(path);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to delete object: " + request.objectKey(), error);
        }
    }

    @Override
    public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
        return Files.exists(paths.objectPath(profile, request.objectKey()));
    }

    @Override
    public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
        Path path = paths.objectPath(profile, request.objectKey());
        if (!Files.exists(path)) {
            throw new StorageNotFoundException("object not found: " + request.objectKey());
        }
        try {
            FileTime lastModified = Files.getLastModifiedTime(path);
            return new ObjectMetadata(
                request.objectKey(),
                Files.size(path),
                Files.probeContentType(path),
                null,
                Instant.ofEpochMilli(lastModified.toMillis()),
                Map.of()
            );
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to stat object: " + request.objectKey(), error);
        }
    }
}
```

- [ ] **Step 4: Run the localfs module tests**

Run: `mvn -q -pl storeport-provider-localfs -am -Dtest=LocalFileSystemStorageProviderTest test`

Expected: PASS with hierarchical key, delete, and path traversal cases all green.

- [ ] **Step 5: Commit**

```bash
git add storeport-provider-localfs/src/main/java storeport-provider-localfs/src/test/java
git commit -F - <<'EOF'
feat(localfs): 实现本地文件系统 provider

新增 StorePort 的首个真实 provider，实现本地文件系统存储映射，
用于验证 core 抽象、路径安全规则与基础异常语义。

- 实现 localfs provider 与路径解析辅助类
- 固定 rootDir、bucket、objectKey 的本地路径映射方式
- 支持层级 key，并阻止绝对路径与路径穿越
- 通过测试覆盖上传、读取、删除和非法路径场景

影响范围：
- 新增 provider-localfs 模块主逻辑
- 引入首个真实后端实现

兼容性与风险：
- 本地路径校验属于安全边界，后续实现不得放宽
- overwrite、元数据和 contentType 后续增强时要保持现有行为兼容

Refs: StorePort V1 实现计划任务三
EOF
```

## Task 4: Add Reusable Provider Contract Tests

**Files:**
- Create: `storeport-testing-kit/src/main/java/cc/lvdaxianerplus/storeport/testing/StorageProviderContractContext.java`
- Create: `storeport-testing-kit/src/test/java/cc/lvdaxianerplus/storeport/testing/StorageProviderContract.java`
- Create: `storeport-provider-localfs/src/test/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFsContractTest.java`
- Modify: `storeport-provider-localfs/pom.xml`

- [ ] **Step 1: Write a failing provider contract test wired to localfs**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-provider-localfs/src/test/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFsContractTest.java
package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.testing.StorageProviderContract;
import cc.lvdaxianerplus.storeport.testing.StorageProviderContractContext;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.io.TempDir;

class LocalFsContractTest extends StorageProviderContract {

    @TempDir
    Path tempDir;

    @Override
    protected StorageProviderContractContext context() {
        StorageProfile valid = StorageProfile.builder()
            .profileId("local-valid")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        StorageProfile invalid = StorageProfile.builder()
            .profileId("local-invalid")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of())
            .build();

        return new StorageProviderContractContext() {
            @Override
            public StorageProvider provider() {
                return new LocalFileSystemStorageProvider();
            }

            @Override
            public StorageProfile validProfile() {
                return valid;
            }

            @Override
            public StorageProfile invalidProfile() {
                return invalid;
            }

            @Override
            public String keyPrefix() {
                return "contract";
            }
        };
    }
}
```

- [ ] **Step 2: Run the contract test and verify it fails**

Run: `mvn -q -pl storeport-provider-localfs -am -Dtest=LocalFsContractTest test`

Expected: FAIL with compilation errors because `StorageProviderContract` and `StorageProviderContractContext` do not exist yet.

- [ ] **Step 3: Implement the shared contract suite and hook localfs into it**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-testing-kit/src/main/java/cc/lvdaxianerplus/storeport/testing/StorageProviderContractContext.java
package cc.lvdaxianerplus.storeport.testing;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;

public interface StorageProviderContractContext {
    StorageProvider provider();
    StorageProfile validProfile();
    StorageProfile invalidProfile();
    String keyPrefix();
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-testing-kit/src/test/java/cc/lvdaxianerplus/storeport/testing/StorageProviderContract.java
package cc.lvdaxianerplus.storeport.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

public abstract class StorageProviderContract {

    protected abstract StorageProviderContractContext context();

    @Test
    void shouldUploadAndDownloadObject() throws Exception {
        String key = context().keyPrefix() + "/upload-download.txt";
        context().provider().put(context().validProfile(), new PutObjectRequest(
            key,
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            5L,
            "text/plain",
            Map.of("case", "contract"),
            true
        ));

        try (StoredObject object = context().provider().get(context().validProfile(), new GetObjectRequest(key))) {
            assertEquals("hello", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void shouldStatUploadedObject() {
        String key = context().keyPrefix() + "/stat.txt";
        context().provider().put(context().validProfile(), new PutObjectRequest(
            key,
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            5L,
            "text/plain",
            Map.of(),
            true
        ));

        assertEquals(5L, context().provider().stat(context().validProfile(), new StatObjectRequest(key)).contentLength());
        assertTrue(context().provider().exists(context().validProfile(), new ExistsObjectRequest(key)));
    }

    @Test
    void shouldRejectInvalidProfile() {
        assertThrows(StorageInvalidConfigException.class, () ->
            context().provider().exists(context().invalidProfile(), new ExistsObjectRequest(context().keyPrefix() + "/bad.txt"))
        );
    }

    @Test
    void shouldRejectIllegalPathTraversal() {
        assertThrows(StorageInvalidRequestException.class, () ->
            context().provider().get(context().validProfile(), new GetObjectRequest("../escape.txt"))
        );
    }

    @Test
    void shouldRaiseNotFoundForMissingObject() {
        assertThrows(StorageNotFoundException.class, () ->
            context().provider().get(context().validProfile(), new GetObjectRequest(context().keyPrefix() + "/missing.txt"))
        );
    }
}
```

```xml
<!-- Add the testing kit to /Users/lvdaxianer/workspace/my/project/StorePort/storeport-provider-localfs/pom.xml -->
<dependency>
    <groupId>cc.lvdaxianerplus</groupId>
    <artifactId>storeport-testing-kit</artifactId>
    <version>${project.version}</version>
    <scope>test</scope>
</dependency>
```

- [ ] **Step 4: Run the full localfs provider tests again**

Run: `mvn -q -pl storeport-provider-localfs -am test`

Expected: PASS with both `LocalFileSystemStorageProviderTest` and `LocalFsContractTest` green.

- [ ] **Step 5: Commit**

```bash
git add storeport-testing-kit/src/main/java storeport-testing-kit/src/test/java storeport-provider-localfs/pom.xml storeport-provider-localfs/src/test/java/cc/lvdaxianerplus/storeport/provider/localfs/LocalFsContractTest.java
git commit -F - <<'EOF'
test(contract): 建立 provider 契约测试并接入 localfs

新增可复用的 provider 契约测试基础设施，并让 localfs provider
作为首个实现接入该契约，验证设计中的一致性要求可以真正执行。

- 新增 provider 契约上下文接口
- 新增共享契约测试基类
- 将 localfs provider 接入契约测试
- 覆盖上传下载、stat、非法配置、路径安全和不存在对象场景

影响范围：
- 新增 testing-kit 模块测试基础设施
- 强化 localfs provider 的行为约束

兼容性与风险：
- 契约测试后续会成为新增 provider 的准入门槛
- 调整 core 异常语义时必须同步更新契约测试

Refs: StorePort V1 实现计划任务四
EOF
```

## Task 5: Implement Router Composition And End-To-End Usage

**Files:**
- Create: `storeport-router/src/test/java/cc/lvdaxianerplus/storeport/router/RoutingStorageClientTest.java`
- Create: `storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/StorageRouter.java`
- Create: `storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/DefaultStorageRouter.java`
- Create: `storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/RoutingStorageClient.java`
- Modify: `README.md`

- [ ] **Step 1: Write failing tests for provider routing and profileId dispatch**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-router/src/test/java/cc/lvdaxianerplus/storeport/router/RoutingStorageClientTest.java
package cc.lvdaxianerplus.storeport.router;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProfileResolver;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageProfileNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RoutingStorageClientTest {

    @Test
    void shouldRouteByProfileId() {
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("stub")
            .bucket("assets")
            .build();

        RoutingStorageClient client = new RoutingStorageClient(
            new DefaultStorageRouter(Map.of("stub", new StubProvider())),
            profileId -> {
                if ("local-dev".equals(profileId)) {
                    return profile;
                }
                throw new StorageProfileNotFoundException("profile not found: " + profileId);
            }
        );

        PutObjectResult result = client.put("local-dev", new PutObjectRequest(
            "a.txt",
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            "text/plain",
            Map.of(),
            true
        ));

        assertEquals("a.txt", result.objectKey());
    }

    @Test
    void shouldRejectUnknownProviderType() {
        StorageProfile profile = StorageProfile.builder()
            .profileId("broken")
            .providerType("missing")
            .bucket("assets")
            .build();

        RoutingStorageClient client = new RoutingStorageClient(new DefaultStorageRouter(Map.of()), profileId -> profile);

        assertThrows(StorageInvalidConfigException.class, () ->
            client.exists(profile, new ExistsObjectRequest("a.txt"))
        );
    }

    private static final class StubProvider implements StorageProvider {
        @Override
        public String getProviderType() { return "stub"; }
        @Override
        public PutObjectResult put(StorageProfile profile, PutObjectRequest request) { return new PutObjectResult(request.objectKey(), null, request.contentLength(), request.contentType()); }
        @Override
        public StoredObject get(StorageProfile profile, GetObjectRequest request) { throw new UnsupportedOperationException(); }
        @Override
        public void delete(StorageProfile profile, DeleteObjectRequest request) { }
        @Override
        public boolean exists(StorageProfile profile, ExistsObjectRequest request) { return false; }
        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) { throw new UnsupportedOperationException(); }
    }
}
```

- [ ] **Step 2: Run the router tests and verify they fail**

Run: `mvn -q -pl storeport-router -am -Dtest=RoutingStorageClientTest test`

Expected: FAIL with compilation errors because router types do not exist yet.

- [ ] **Step 3: Implement router types and add a minimal README usage section**

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/StorageRouter.java
package cc.lvdaxianerplus.storeport.router;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;

public interface StorageRouter {
    StorageProvider route(StorageProfile profile);
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/DefaultStorageRouter.java
package cc.lvdaxianerplus.storeport.router;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import java.util.Map;

public final class DefaultStorageRouter implements StorageRouter {
    private final Map<String, StorageProvider> providers;

    public DefaultStorageRouter(Map<String, StorageProvider> providers) {
        this.providers = Map.copyOf(providers);
    }

    @Override
    public StorageProvider route(StorageProfile profile) {
        StorageProvider provider = providers.get(profile.providerType());
        if (provider == null) {
            throw new StorageInvalidConfigException("no provider registered for type: " + profile.providerType());
        }
        return provider;
    }
}
```

```java
// /Users/lvdaxianer/workspace/my/project/StorePort/storeport-router/src/main/java/cc/lvdaxianerplus/storeport/router/RoutingStorageClient.java
package cc.lvdaxianerplus.storeport.router;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProfileResolver;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;

public final class RoutingStorageClient implements StorageClient {
    private final StorageRouter router;
    private final StorageProfileResolver profileResolver;

    public RoutingStorageClient(StorageRouter router, StorageProfileResolver profileResolver) {
        this.router = router;
        this.profileResolver = profileResolver;
    }

    @Override
    public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
        return router.route(profile).put(profile, request);
    }

    @Override
    public PutObjectResult put(String profileId, PutObjectRequest request) {
        return put(profileResolver.resolve(profileId), request);
    }

    @Override
    public StoredObject get(StorageProfile profile, GetObjectRequest request) {
        return router.route(profile).get(profile, request);
    }

    @Override
    public StoredObject get(String profileId, GetObjectRequest request) {
        return get(profileResolver.resolve(profileId), request);
    }

    @Override
    public void delete(StorageProfile profile, DeleteObjectRequest request) {
        router.route(profile).delete(profile, request);
    }

    @Override
    public void delete(String profileId, DeleteObjectRequest request) {
        delete(profileResolver.resolve(profileId), request);
    }

    @Override
    public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
        return router.route(profile).exists(profile, request);
    }

    @Override
    public boolean exists(String profileId, ExistsObjectRequest request) {
        return exists(profileResolver.resolve(profileId), request);
    }

    @Override
    public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
        return router.route(profile).stat(profile, request);
    }

    @Override
    public ObjectMetadata stat(String profileId, StatObjectRequest request) {
        return stat(profileResolver.resolve(profileId), request);
    }
}
```

```markdown
<!-- Append to /Users/lvdaxianer/workspace/my/project/StorePort/README.md -->
## Modules

- `storeport-core`: 公共 API、请求模型、异常体系
- `storeport-provider-localfs`: 本地文件系统 provider
- `storeport-testing-kit`: provider 契约测试
- `storeport-router`: 默认路由与客户端实现

## Build

```bash
mvn test
```
```

- [ ] **Step 4: Run the full repository tests**

Run: `mvn -q test`

Expected: PASS with core, localfs, testing-kit, and router tests all green.

- [ ] **Step 5: Commit**

```bash
git add storeport-router/src/main/java storeport-router/src/test/java README.md
git commit -F - <<'EOF'
feat(router): 实现默认路由客户端并补充使用说明

完成 StorePort 的默认路由模块，实现 profile 解析与 provider
分发链路，并在 README 中补充模块说明和构建入口。

- 新增 StorageRouter、DefaultStorageRouter、RoutingStorageClient
- 通过测试验证 profileId 调用与 providerType 路由
- 更新 README 说明模块职责和构建方式

影响范围：
- 新增 router 模块生产代码与测试
- 补充顶层使用说明

兼容性与风险：
- router 当前只做显式 provider 注册，后续若引入自动发现要保持兼容
- profileResolver 的异常语义必须和 core 约定保持一致

Refs: StorePort V1 实现计划任务五
EOF
```

## Self-Review

### Spec Coverage

- `storeport-core` 范围：Task 1 和 Task 2 覆盖
- `storeport-provider-localfs` 范围：Task 3 覆盖
- `storeport-testing-kit` 范围：Task 4 覆盖
- `storeport-router` 范围：Task 5 覆盖
- 基础包名 `cc.lvdaxianerplus`：所有任务文件路径均按该命名空间展开
- `rootDir` 配置、路径安全、层级 key：Task 3 和 Task 4 覆盖
- `StoredObject` 资源关闭责任：Task 2 覆盖
- 通过真实 provider 反向验证抽象：Task 3 和 Task 4 覆盖

没有发现未覆盖的规格项。

### Placeholder Scan

- 未使用 `TODO`、`TBD` 或“后续补充”式占位语
- 所有任务都给出明确文件路径、命令和提交方式
- 所有代码步骤都提供了可以直接照着实现的骨架

### Type Consistency

- 包名前缀统一为 `cc.lvdaxianerplus.storeport`
- `rootDir` 统一走 `StorageProfile.properties["rootDir"]`
- provider 类型统一使用 `localfs`
- router 类型、request 模型与异常名保持与设计稿一致
