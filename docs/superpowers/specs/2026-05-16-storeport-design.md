# StorePort Design

## Overview

StorePort is a vendor-neutral Java library for object storage abstraction and routing.

It provides a unified API across object storage providers such as MinIO, Alibaba Cloud OSS, and RustFS, so applications can use storage through one consistent interface without being coupled to vendor-specific SDKs or business-specific models.

The project is designed as a reusable, publishable infrastructure library rather than an application-specific storage module.

This design version covers only the first implementation slice:

- `storeport-core`
- `storeport-router`
- `storeport-testing-kit`
- `storeport-provider-localfs`

Remote provider modules remain out of implementation scope for now, but their future contracts are defined here so the core API is stable before remote provider code is written.

## Confirmed Design Decisions

The following constraints were explicitly chosen for V1:

- Java baseline: Java 17
- API style: synchronous public API first
- extensibility: keep room for future async extension without designing async APIs now
- model style: immutable public models first, with builder or factory methods for usability
- delivery scope: design now, code later

## Goals

- Provide a unified object storage API for Java applications.
- Support multiple storage providers through pluggable implementations.
- Support both direct profile usage and profile identifier based usage.
- Keep the core package free of business concepts.
- Make the project suitable for modular release and later publication.
- Stabilize the public abstraction before implementing provider modules.

## Non-Goals

- No business-specific concepts such as tenant, domain, or application bucket models.
- No database schema, persistence layer, or resource table management.
- No permission model or application-level authorization logic.
- No multipart upload, resumable upload, or lifecycle rule management in the first version.
- No cross-provider migration orchestration in the first version.
- No application routing policy logic in the library itself.
- No asynchronous public API in V1.
- No Spring Boot starter in the first implementation slice.
- No concrete provider implementation in the first implementation slice.

## Design Principles

### Vendor Neutrality

Public APIs must not expose provider SDK types, provider-specific request objects, or provider-specific exceptions.

### Business Isolation

The library must not encode any product-specific object model, naming convention, routing strategy, or bucket governance rule.

### Modular Composition

Core abstractions, routing, provider implementations, and contract testing must be separated into distinct modules with explicit dependency direction.

### Stable Surface Area

The first version should focus on a small, durable API surface instead of covering every advanced storage feature.

### Explicit Extensibility

Provider-specific differences should be handled through extension points instead of leaking into the core API.

### Failure Explicitness

Lookup failures, invalid configuration, and missing objects must be represented by explicit exceptions rather than `null`, silent fallback, or ambiguous return values.

### Resource Safety

Download results that hold streams or network resources must make lifecycle ownership explicit.

## Recommended Module Layout

```text
storeport/
  README.md
  pom.xml
  docs/
    superpowers/
      specs/
        2026-05-16-storeport-design.md
      plans/
  storeport-core/
  storeport-router/
  storeport-testing-kit/
  storeport-provider-localfs/
  storeport-provider-minio/        # later
  storeport-provider-oss/          # later
  storeport-provider-rustfs/       # later
  storeport-spring-boot-starter/   # optional later
```

## Package Naming Strategy

The base package name for this repository must be:

- `cc.lvdaxianerplus`

StorePort-specific code should be placed under that namespace instead of using a standalone top-level package.

Recommended package layout for V1:

```text
cc.lvdaxianerplus.storeport.core
cc.lvdaxianerplus.storeport.core.model
cc.lvdaxianerplus.storeport.core.exception
cc.lvdaxianerplus.storeport.core.spi
cc.lvdaxianerplus.storeport.router
cc.lvdaxianerplus.storeport.testing
cc.lvdaxianerplus.storeport.provider.localfs
```

Rules:

- all first-party code in this repository must start with `cc.lvdaxianerplus`
- `storeport` is the bounded package segment for this library
- business-specific packages can be introduced later by downstream projects under the same base namespace if needed
- provider modules added later should follow the same pattern, for example `cc.lvdaxianerplus.storeport.provider.minio`

This keeps the repository namespace stable while still leaving room for later business-oriented extensions without forcing StorePort itself to contain business concepts.

## Module Responsibilities

### `storeport-core`

Defines the public storage API, request and response models, exception hierarchy, resource models, and shared value objects.

This module must not depend on any provider SDK, Spring-specific API, or router implementation.

This module owns:

- `StorageClient`
- `StorageProvider`
- `StorageProfile`
- `StorageProfileResolver`
- `StorageCredentialProvider`
- `StorageCredentials`
- `CredentialRef`
- request and response models
- exception hierarchy
- capability extension interfaces

### `storeport-router`

Provides routing logic that selects a concrete provider based on a resolved `StorageProfile`, plus the default `StorageClient` implementation used by applications.

This module depends on `storeport-core` only.

This module owns:

- `StorageRouter`
- `DefaultStorageRouter`
- `RoutingStorageClient`
- provider registry and provider lookup behavior
- profile-to-provider dispatch flow

This module must not own provider SDK translation logic or provider-specific configuration parsing.

### `storeport-testing-kit`

Provides reusable contract tests and test context abstractions to verify behavior consistency across providers.

This module depends on `storeport-core` and the chosen test framework only.

This module owns:

- provider contract test definitions
- provider test context interfaces
- common behavior assertions
- test data generation conventions

This module must not depend on `storeport-router`, because provider behavior must be verifiable in isolation.

### `storeport-provider-localfs`

Provides the first real StorePort provider implementation by mapping StorePort operations onto the local file system.

This module depends on `storeport-core` only in production code, and should use `storeport-testing-kit` in tests.

This module owns:

- local file system provider implementation
- bucket-to-directory mapping
- object-key-to-relative-path mapping
- local path safety validation
- translation from file system errors into StorePort exceptions

This module must not own profile resolution, routing selection, or business-specific directory conventions.

### Future Remote Provider Modules

Each provider module will implement the StorePort provider contract for a specific storage backend.

Remote provider modules are intentionally excluded from the first implementation slice, but they must be able to adopt the core and testing contracts defined here without requiring a breaking change in `storeport-core`.

## Dependency Direction

The dependency direction must stay as follows:

```text
storeport-core
storeport-router      -> storeport-core
storeport-testing-kit -> storeport-core
storeport-provider-localfs -> storeport-core
provider modules      -> storeport-core
provider tests        -> storeport-testing-kit
```

The testing kit must not depend on the router module. Router behavior is application-side composition logic; provider contract tests should validate provider behavior directly.

## Core Domain Model

The library should expose only generic storage concepts.

### Main Types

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

## First-Version API Scope

The first stable version should support the following capabilities:

- `put`
- `get`
- `delete`
- `exists`
- `stat`
- explicit `contentType`
- custom object `metadata`
- direct profile invocation
- profile identifier based invocation
- one real local file system provider implementation

The first version should not include:

- multipart upload
- resumable upload
- copy
- move
- provider lifecycle configuration
- object listing
- asynchronous public APIs
- signed URL generation in the base contract
- provider lifecycle administration
- object listing pagination and filtering
- remote provider implementations

## Public API Design

`StorageClient` is the main entry point for applications.

It must support two invocation modes:

1. Direct profile mode
2. Profile identifier mode

The public methods should be overloads on profile context, while object operation parameters stay in dedicated request models.

Example interface shape:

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

This API intentionally avoids application concepts and vendor-specific SDK semantics.

### Why `getUrl` Is Not in the Base Contract

V1 must not include `getUrl` in the base `StorageClient` or `StorageProvider` contract.

Reason:

- some providers can expose stable public URLs
- some require signed temporary URLs
- some can only produce internal or deployment-specific endpoints

These are not one unified capability. Forcing them into the V1 base contract would either weaken semantics or force provider-specific behavior into the abstraction.

If URL generation is needed later, it should be introduced as a separate capability interface such as `ObjectUrlProvider`, with its own request and result types.

## Request and Response Models

The public model style should be immutable-first, with builder or factory methods for usability.

### Request Shape Rule

Every object operation in the base contract must use a dedicated request type, even when V1 only needs `objectKey`.

This rule keeps the API shape consistent and leaves room for future extension without a breaking signature change.

### `PutObjectRequest`

Required fields:

- `String objectKey`
- `InputStream content`
- `long contentLength`

Optional fields:

- `String contentType`
- `Map<String, String> metadata`
- `boolean overwrite`

Notes:

- `contentLength` is required in V1
- V1 does not support unknown-length upload streams
- metadata must be normalized to an immutable map in the public model

### `GetObjectRequest`

Required fields:

- `String objectKey`

### `DeleteObjectRequest`

Required fields:

- `String objectKey`

### `ExistsObjectRequest`

Required fields:

- `String objectKey`

### `StatObjectRequest`

Required fields:

- `String objectKey`

### `PutObjectResult`

Recommended fields:

- `String objectKey`
- `String etag`
- `long contentLength`
- `String contentType`

### `StoredObject`

Required fields:

- `String objectKey`
- `InputStream content`

Recommended fields:

- `long contentLength`
- `String contentType`
- `Map<String, String> metadata`

`StoredObject` must implement `AutoCloseable`.

The caller is responsible for closing the returned object and therefore closing the underlying stream or network resource.

Expected usage:

```java
try (StoredObject object = client.get(profile, request)) {
    // read object.content()
}
```

### `ObjectMetadata`

Recommended fields:

- `String objectKey`
- `long contentLength`
- `String contentType`
- `String etag`
- `Instant lastModified`
- `Map<String, String> metadata`

## Configuration Model

`StorageProfile` should be a generic description of a storage target.

Example shape:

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

### Field Intent

- `profileId` identifies the logical profile for diagnostics, profile-based invocation, and test naming
- `providerType` identifies which provider implementation should be used
- `endpoint` describes the provider endpoint
- `region` is available for region-aware providers
- `bucket` identifies the provider-side container name
- `properties` carries provider-specific extension settings
- `credentialRef` points to credential resolution without dictating where credentials are stored

The core model must not force static credentials into first-class fields because future authentication strategies may use temporary credentials, token exchange, or external secret systems.

### Validation Boundary

`StorageProfile` should carry enough shape for routing and provider invocation, but validation happens at different layers:

- constructor or builder validation checks obvious request-shape problems such as blank required values
- router validation checks routeability such as missing `providerType`
- provider validation checks backend-specific configuration completeness

This separation keeps `storeport-core` strict enough to avoid broken input while avoiding provider-specific knowledge in the core model.

### Local File System Provider Configuration

The first real provider in V1 is the local file system provider.

Its root directory must be configured through:

- `StorageProfile.properties["rootDir"]`

This is intentionally a provider-specific property rather than a first-class core field.

The local file system provider path model is:

```text
<rootDir>/<bucket>/<objectKey>
```

Where:

- `rootDir` is provider-specific local storage root
- `bucket` is still the generic container field from `StorageProfile`
- `objectKey` may include hierarchical path segments

## Credential Abstraction

Credential resolution must be abstracted behind a dedicated interface.

```java
public interface StorageCredentialProvider {
    StorageCredentials resolve(CredentialRef credentialRef);
}
```

Benefits:

- credentials are not tied to the core configuration model
- applications can resolve credentials from configuration files, environment variables, secret stores, KMS, or databases
- provider modules can stay focused on storage behavior rather than secret management

### Failure Rule

Credential resolution must not return `null`.

When credentials cannot be resolved or are unusable, the implementation must throw a dedicated StorePort exception such as `StorageCredentialException`.

## Profile Resolution

Applications may not want to pass a full `StorageProfile` every time.

To support profile identifier mode, define:

```java
public interface StorageProfileResolver {
    StorageProfile resolve(String profileId);
}
```

This enables:

- config-file-backed profiles
- database-backed profiles
- cache-backed profiles
- remote configuration systems

StorePort should not prescribe the storage location or lifecycle of profiles.

### Failure Rule

Profile resolution must not return `null`.

When a profile cannot be found, the implementation must throw a dedicated StorePort exception such as `StorageProfileNotFoundException`.

## Provider Contract

Each provider module must implement the same base provider interface.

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

This contract keeps all providers aligned around a stable capability set.

### Provider Responsibility Boundary

`StorageProvider` is responsible for:

- translating StorePort requests into backend SDK calls
- translating backend failures into StorePort exceptions
- validating backend-specific configuration needs
- honoring StorePort resource lifecycle contracts

`StorageProvider` is not responsible for:

- deciding which profile an application should use
- loading a profile by identifier
- storing credentials in a particular place
- applying business routing rules

## Local File System Provider Design

V1 must include one minimal real provider implementation: `storeport-provider-localfs`.

Its purpose is not to become a feature-heavy file management library. Its purpose is to validate that the StorePort abstraction works against a real backend before remote providers are implemented.

### Capability Scope

The local file system provider should implement only the V1 base contract:

- `put`
- `get`
- `delete`
- `exists`
- `stat`

It must not add extra provider-only public capabilities in V1.

### Bucket and Object Mapping

The provider should map storage concepts as follows:

- one configured `rootDir`
- one bucket subdirectory beneath `rootDir`
- one file path resolved from `objectKey`

Example:

- `rootDir=/data/storeport`
- `bucket=public-assets`
- `objectKey=images/2026/a.png`

Resolved path:

- `/data/storeport/public-assets/images/2026/a.png`

### Path Safety Rules

The local file system provider must support hierarchical object keys, but it must enforce strict path safety.

Rules:

- hierarchical keys such as `images/2026/a.png` are allowed
- absolute paths are rejected
- path traversal such as `..` is rejected
- the normalized final path must stay within `<rootDir>/<bucket>`
- safety validation must be based on normalized path semantics, not simple string matching

This rule is mandatory because path traversal is the highest-risk behavior in a local file system backed provider.

### Exception Mapping Expectations

The local file system provider should map failures into StorePort exceptions consistently.

Expected mapping examples:

- missing `rootDir` configuration -> `StorageInvalidConfigException`
- blank bucket or unusable provider profile -> `StorageInvalidConfigException`
- illegal `objectKey` path -> `StorageInvalidRequestException`
- missing object -> `StorageNotFoundException`
- permission failure -> `StorageAccessDeniedException`
- general file I/O failure -> `StorageOperationException`

## Router Design

Routing is a separate composition concern and belongs in `storeport-router`.

Example interface:

```java
public interface StorageRouter {
    StorageProvider route(StorageProfile profile);
}
```

Recommended default implementation:

```java
public final class DefaultStorageRouter implements StorageRouter {
    private final Map<String, StorageProvider> providers;
}
```

### Router Responsibilities

- resolve a provider by `providerType`
- fail early when no provider is registered for a requested type
- perform basic routeability validation before provider invocation

### Router Non-Responsibilities

- no credential resolution
- no backend SDK translation
- no provider-specific option expansion
- no application-level routing policy

### Default Client Composition

The router module should provide a default `StorageClient` implementation such as `RoutingStorageClient`.

Its dispatch flow should be:

1. accept the public client call
2. resolve `StorageProfile` when invoked by `profileId`
3. route the profile to a `StorageProvider`
4. delegate the request to that provider
5. preserve StorePort exception semantics without re-translating provider failures again

### Provider Registration Model

V1 should use explicit provider registration.

The default registration model is:

- provider instances are passed in explicitly
- providers are stored by `providerType`
- duplicate registration fails during construction or initialization

Automatic discovery via `ServiceLoader` or similar can be added later, but it should not be required in V1.

## Error Model

Provider SDK exceptions must be translated into StorePort exceptions.

Recommended hierarchy:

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

Design rules:

- never expose provider SDK exception types in the public API
- map equivalent provider failures to the same StorePort exception type
- include enough detail for diagnosis without leaking secrets
- avoid silent retries in the abstraction layer unless explicitly designed later

## Extension Strategy

The core API should stay small, but the architecture must support future expansion.

Recommended extension points:

- `StorageProfile.properties`
- `StorageCredentialProvider`
- capability-specific provider subinterfaces

Future advanced features may be introduced through separate interfaces such as:

- `ObjectUrlProvider`
- `CopyObjectStorageProvider`
- `MultipartUploadStorageProvider`

These advanced capabilities should not be forced into the first-version base contract.

## Testing Strategy

Behavior consistency across providers should be enforced by shared contract tests in `storeport-testing-kit`.

### Testing-Kit Scope

`storeport-testing-kit` should provide:

- a provider contract test suite
- a provider test context abstraction
- reusable assertions for common storage behavior
- test data and cleanup conventions

### Provider Contract Coverage

The shared contract tests should cover at least:

- upload followed by download
- upload followed by metadata verification through `stat`
- delete followed by non-existence
- not-found error mapping
- invalid configuration error mapping
- access-denied error mapping
- overwrite behavior
- resource closing behavior for `StoredObject`
- hierarchical key behavior
- illegal path rejection behavior

### Test Context Shape

Each future provider test suite should provide a context abstraction that can supply:

- the provider under test
- a valid `StorageProfile`
- an invalid `StorageProfile`
- an access-denied `StorageProfile` when feasible
- a unique object key prefix
- cleanup before and after tests

### Behavioral Rules

The testing kit should enforce these principles:

- every test uses a unique object key
- tests validate behavior, not provider internal implementation
- tests do not assume provider-specific ETag formatting
- tests may allow a tightly bounded consistency wait only where backend behavior truly requires it
- tests verify the resource-lifecycle contract of `StoredObject`

## Versioning and Release Strategy

Recommended versioning path:

- start with `0.x`
- stabilize `StorageClient`, request models, `StorageProfile`, and exception contracts first
- release `1.0` only after provider behavior and extension points are validated against real implementations

Recommendations:

- keep `storeport-core` as the most stable module
- treat request and exception shapes as high-cost compatibility decisions
- use `storeport-testing-kit` to detect contract drift before adding more providers

## Recommended Implementation Order

Once coding starts, the recommended order is:

1. `storeport-core`
2. `storeport-provider-localfs`
3. `storeport-testing-kit`
4. `storeport-router`

Why:

- the core contract must stabilize first
- the local file system provider gives the core contract one real implementation early
- the testing kit helps validate the contract against that real implementation before router composition adds more surface area
- router implementation is straightforward once the core abstractions and test expectations are fixed

## Open Questions Deferred Deliberately

The following topics are intentionally deferred from V1 design finalization:

- async API surface design
- signed URL capability design
- object listing model
- multipart upload contract
- Spring Boot auto-configuration model
- provider-specific property naming conventions

These are deferred on purpose to keep the first public contract small and durable.
