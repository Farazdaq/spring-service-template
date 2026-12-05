# Shared Filesystem Infrastructure --- SOA Implementation Guide

## 1. Purpose

`infrastructureShared/filesystem` is a reusable file-storage capability
for the Spring Boot service-oriented application. It lets business
modules store, retrieve, and delete files without depending directly on
Java filesystem APIs, a particular server directory, Hostinger-specific
paths, or a storage vendor.

Potential consumers include:

-   **Products:** product images and downloadable documents.
-   **Identity:** profile pictures and identity documents.
-   **Orders:** invoices, receipts, and attachments.
-   **Notifications:** generated documents and email attachments.
-   **Loyalty:** campaign images and reward documents.

The filesystem owns physical bytes and provider operations. A business
module owns the business meaning of a file, its database record, its
relationship to a product/user/order, and the authorization policy
governing access.

## 2. Ownership boundaries

  -----------------------------------------------------------------------
  Responsibility                      Owner
  ----------------------------------- -----------------------------------
  Physical bytes and storage          Shared Filesystem
  operations                          

  Provider selection and storage      Shared Filesystem
  configuration                       

  Generated storage key               Shared Filesystem

  Product-image relationship          Products

  Profile-image relationship          Identity

  Invoice/order relationship          Orders

  Permission to upload or download a  Owning module, using shared
  business file                       Security

  Authentication and tenant context   Shared Security

  Durable business metadata           Owning module's database
  -----------------------------------------------------------------------

For example, Products may store a `ProductImage` record with
`product_id`, `storage_key`, `original_filename`, `content_type`,
`file_size`, and `created_at`. Products owns that record. Filesystem
stores the bytes referenced by `storage_key`.

Do not make a universal filesystem database table the owner of every
business relationship. A cross-module metadata catalogue may be added
later if there is a real requirement, but it should not replace module
ownership.

## 3. High-level architecture

``` mermaid
flowchart TB
    P[Products module]
    I[Identity module]
    O[Orders module]
    N[Notifications module]

    P --> API[Shared FileSystem API]
    I --> API
    O --> API
    N --> API

    API --> SVC[Storage service]
    SVC --> VAL[File validation]
    SVC --> PORT[FileStorage contract]

    PORT --> LOCAL[Local provider]
    PORT --> S3[S3-compatible provider - future]

    LOCAL --> DISK[(Host or VPS disk)]
    S3 --> OBJECT[(Object storage bucket)]
```

Business modules depend on the shared API. The storage service depends
on a provider-neutral contract. Concrete providers implement that
contract. Business modules must not depend on `LocalFileStorage`, S3 SDK
classes, or absolute server paths.

The current project is a service-oriented modular monolith: the modules
run in one deployable application. This filesystem is an in-process
shared infrastructure capability. If modules become independently
deployed services later, the same conceptual capability can be exposed
through a dedicated file service/API.

## 4. Target package structure

Package root:

``` text
com.template.spring_service_template.infrastructureShared.filesystem
```

Intended structure:

``` text
filesystem/
├── autoconfigure/
│   └── FileSystemAutoConfiguration.java
├── config/
│   └── FileStorageProperties.java
├── contract/
│   └── FileStorage.java
├── model/
│   ├── FileStorageRequest.java
│   ├── StoredFile.java
│   └── FileStorageInfo.java
├── provider/
│   ├── StorageProvider.java
│   ├── local/
│   │   └── LocalFileStorage.java
│   └── s3/
│       └── S3FileStorage.java        # future
├── validation/
│   ├── FileValidator.java
│   └── DefaultFileValidator.java
├── service/
│   └── DefaultFileStorageService.java
├── facade/
│   └── DefaultFileSystem.java
├── exception/
│   ├── FileStorageException.java
│   ├── FileValidationException.java
│   └── FileNotFoundException.java
└── FileSystem.java
```

This is the target structure, not a claim that every class has already
been implemented.

## 5. Implementation status and phases

### Status at guide creation

The initial Phase 1 source files were supplied:

-   `FileStorageProperties`
-   `FileStorage`
-   `FileStorageRequest`
-   `StoredFile`
-   `FileStorageInfo`
-   `FileStorageException`
-   `FileValidationException`
-   `FileNotFoundException`
-   Filesystem properties in `application.properties`

The last reported Maven build did **not** complete successfully. The
errors were in the existing Security facade:

``` text
DefaultSecurity.java:
- getCurrentAuthorizationContext() does not exist
- getCurrentTenantContext() does not exist
```

The actual provider methods supplied by the user are:

``` java
AuthorizationContextProvider.current()
TenantContextProvider.current()
```

The corresponding `DefaultSecurity` methods should delegate to those
actual methods. Until Maven is rerun and reports `BUILD SUCCESS`, the
filesystem files are created but the project-wide compile is not
verified.

### Roadmap

  -----------------------------------------------------------------------
  Phase                   Scope                   Expected result
  ----------------------- ----------------------- -----------------------
  1                       Foundation, properties, Provider-neutral API
                          contracts, models,      
                          exceptions              

  2                       Local filesystem        Secure local disk
                          provider                storage

  3                       Storage service and     Validated file
                          upload                  persistence

  4                       File validation         Size, extension, MIME
                                                  and content checks

  5                       Metadata retrieval      File information
                                                  without physical paths

  6                       Download and streaming  Efficient controlled
                                                  reads

  7                       Deletion and lifecycle  Safe deletion and
                                                  cleanup

  8                       Path safety and         Root confinement and
                          directories             traversal protection

  9                       Quotas and limits       File and optional
                                                  tenant limits

  10                      Multiple providers      Provider selection and
                                                  future S3 adapter

  11                      Auto-configuration and  Application-facing API
                          facade                  

  12                      Integration tests and   Verified behavior and
                          documentation           operations guide
  -----------------------------------------------------------------------

## 6. Phase 1: contracts and models

### 6.1 FileStorageProperties

Package: `filesystem/config/FileStorageProperties.java`

Configuration prefix: `platform.filesystem`.

The initial properties cover:

-   `enabled`: whether filesystem functionality is enabled.
-   `provider`: selected provider, initially `local`.
-   `local.root`: local storage root.
-   `limits.maxFileSize`: maximum individual file size in bytes.
-   `limits.maxFilesPerRequest`: maximum files accepted in one request.

Example:

``` properties
platform.filesystem.enabled=true
platform.filesystem.provider=local
platform.filesystem.local.root=${FILE_STORAGE_ROOT:storage}
platform.filesystem.limits.max-file-size=10485760
platform.filesystem.limits.max-files-per-request=10
```

`10485760` bytes is 10 MiB. Keep machine-specific paths out of Java
source and configure them per environment.

### 6.2 FileStorage contract

Package: `filesystem/contract/FileStorage.java`.

Initial contract:

``` java
public interface FileStorage {
    StoredFile store(FileStorageRequest request);
    InputStream open(String storageKey);
    boolean exists(String storageKey);
    void delete(String storageKey);
}
```

This is the provider boundary. `LocalFileStorage` implements it. A
future S3 adapter can implement the same interface. Callers should not
need to know which provider is active.

### 6.3 FileStorageRequest

``` java
public record FileStorageRequest(
    InputStream inputStream,
    String originalFilename,
    String contentType,
    long size
) {}
```

The stream contains the bytes. Filename, content type, and declared size
are client-supplied metadata and must be treated as untrusted.

The final API must document stream ownership: whether the storage
operation closes the supplied stream. Choose one rule and apply it
consistently. The implementation should count actual bytes while
streaming rather than trust the declared size.

### 6.4 StoredFile

``` java
public record StoredFile(
    String storageKey,
    String originalFilename,
    String contentType,
    long size,
    String checksum,
    Instant storedAt
) {}
```

-   `storageKey`: opaque identifier for later storage operations.
-   `originalFilename`: sanitized display metadata, not a physical path.
-   `contentType`: validated or detected media type.
-   `size`: actual stored byte count.
-   `checksum`: SHA-256 digest of stored content.
-   `storedAt`: time storage completed.

The provider generates the storage key. Never use the original filename
as the physical storage filename.

### 6.5 FileStorageInfo

``` java
public record FileStorageInfo(
    String provider,
    String storageKey,
    boolean available
) {}
```

This describes provider and availability information. It must not expose
absolute paths or credentials.

### 6.6 Exceptions

-   `FileStorageException`: I/O, permission, or physical storage
    failure.
-   `FileValidationException`: rejected upload or invalid file.
-   `FileNotFoundException`: requested storage key does not exist.

Map these to appropriate API errors using the application's
exception-handling conventions. Do not expose stack traces, internal
paths, or filesystem details to clients.

## 7. Upload flow

``` mermaid
sequenceDiagram
    participant Client
    participant Controller
    participant ProductService
    participant FS as Shared FileSystem
    participant Validator
    participant Provider as Local Provider
    participant DB as Products Database

    Client->>Controller: Multipart upload
    Controller->>ProductService: Upload request
    ProductService->>ProductService: Authorize product operation
    ProductService->>FS: Store request
    FS->>Validator: Validate file
    Validator-->>FS: Accepted
    FS->>Provider: Store stream
    Provider-->>FS: StoredFile
    FS-->>ProductService: StoredFile
    ProductService->>DB: Save business metadata and storageKey
    DB-->>ProductService: Saved
    ProductService-->>Controller: Upload result
    Controller-->>Client: Response
```

Detailed flow:

1.  Client submits a multipart file.
2.  Controller parses the request and applies request-level limits.
3.  Business service verifies that the caller may modify the target
    resource.
4.  Business service calls the shared filesystem API.
5.  Filesystem validates size, allowed type, and actual content as
    configured.
6.  Provider generates an opaque storage key.
7.  Provider streams bytes to storage and calculates the checksum.
8.  Filesystem returns `StoredFile`.
9.  Business module saves its own metadata record, including the storage
    key.
10. API returns a business-level response.

### Storage/database consistency

The database and filesystem are not one atomic transaction. A failure
can happen after bytes are stored but before the metadata record
commits.

Plan for this:

-   If the database write fails after storage succeeds, attempt
    compensating deletion.
-   If deletion also fails, record/log the orphan for reconciliation.
-   For complex workflows, use a pending-upload state or
    outbox/reconciliation job.
-   Do not assume a database rollback automatically removes a file
    written to disk or object storage.

## 8. Using it from Products

Products owns product-image metadata and the relationship to a product.
It does not write to a server path.

Illustrative service flow:

``` java
@Service
public class ProductImageService {

    private final FileSystem fileSystem;
    private final ProductRepository productRepository;
    private final ProductImageRepository imageRepository;

    public ProductImageService(
            FileSystem fileSystem,
            ProductRepository productRepository,
            ProductImageRepository imageRepository
    ) {
        this.fileSystem = fileSystem;
        this.productRepository = productRepository;
        this.imageRepository = imageRepository;
    }

    public ProductImage uploadImage(
            Long productId,
            FileStorageRequest request
    ) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product not found."
                ));

        // Apply product-level authorization and tenant checks here.

        StoredFile stored = fileSystem.store(request);

        try {
            ProductImage image = new ProductImage(
                    product.getId(),
                    stored.storageKey(),
                    stored.originalFilename(),
                    stored.contentType(),
                    stored.size()
            );

            return imageRepository.save(image);
        } catch (RuntimeException exception) {
            try {
                fileSystem.delete(stored.storageKey());
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
                // Record the orphan for later reconciliation.
            }
            throw exception;
        }
    }
}
```

**Illustrative API note:** `FileSystem`, `ProductImage`, and the shown
constructor are examples of the intended usage. They are not proof that
these exact classes/signatures already exist. Match them to the
completed facade and actual Products model.

Possible table:

``` sql
CREATE TABLE product_images (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    storage_key VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(150),
    file_size BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_product_images_product
        FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT uq_product_images_storage_key
        UNIQUE (storage_key)
);
```

Adapt names, types, and relationships to the real schema. Tenant-scoped
product lookup must enforce tenant boundaries.

## 9. Using it from Identity

Identity owns the user profile and profile-image relationship.

Conceptual flow:

``` text
IdentityController
  -> ProfileService
      -> authorize current user
      -> FileSystem.store(request)
      -> save returned storageKey in Identity database
```

For image replacement:

1.  Store the new image.
2.  Update the profile record to reference the new key.
3.  After the database update succeeds, schedule deletion of the old
    key.
4.  Retry deletion if it fails.

Do not delete the old image before the replacement is stored and the new
reference is committed.

## 10. Using it from Orders

Orders owns invoice metadata, order relationships, business status, and
access rules. Filesystem owns invoice bytes.

Download flow:

``` mermaid
sequenceDiagram
    participant Client
    participant API as Orders API
    participant Service as Orders Service
    participant Security
    participant FS as FileSystem

    Client->>API: Request invoice
    API->>Service: Resolve invoice
    Service->>Security: Check identity and permission
    Security-->>Service: Authorized
    Service->>Service: Verify order and tenant ownership
    Service->>FS: Open storageKey
    FS-->>Service: InputStream
    Service-->>API: Authorized stream
    API-->>Client: Stream invoice
```

Never authorize a download merely because a caller knows a storage key.
The owning business module must first authorize access to the associated
business record.

## 11. Validation and security

Uploads are an untrusted input boundary.

### Size

-   Enforce maximum size in the application.
-   Align limits in Spring multipart configuration and the reverse
    proxy.
-   Count bytes during streaming.
-   Reject a stream that exceeds the configured limit, even if the
    client declared a smaller size.

Example Spring configuration:

``` properties
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=12MB
```

Choose limits that match the filesystem policy. Request size may need to
exceed file size to account for multipart overhead and multiple fields.

### Extension and MIME

-   Use allowlists appropriate to each business use case.
-   Normalize filenames before extension checks.
-   Do not trust browser-supplied `Content-Type`.
-   Detect content type from actual bytes using suitable libraries or
    format-specific validation.
-   Treat extension, declared MIME type, and detected type as separate
    signals.

For example, product images might allow JPEG, PNG, and WebP, while
invoices might allow PDF. A single global allowlist is not necessarily
appropriate.

### Filename

-   Never concatenate user filenames into storage paths.
-   Strip path components and control characters from display metadata.
-   Generate storage keys independently.
-   Treat original filenames as untrusted.
-   Set safe `Content-Disposition` headers when serving downloads.

### Path traversal

The local provider must confine all operations to the configured storage
root:

1.  Resolve the configured root to a normalized absolute path.
2.  Resolve the storage key against that root.
3.  Normalize the resulting path.
4.  Verify the resolved path remains under the root.
5.  Reject unexpected separators or key formats.
6.  Consider symbolic-link behavior; avoid following attacker-controlled
    links.
7.  Apply least-privilege OS permissions.

A simple string-prefix check is not sufficient path protection.

### Private storage

Keep private files outside the public web root. Do not expose a
browsable storage directory. Serve protected files through an authorized
endpoint or use short-lived signed URLs where supported and appropriate.

## 12. Download and streaming

Stream large files instead of loading them entirely into memory.

Avoid `inputStream.readAllBytes()` for potentially large files.

A download operation should:

-   Authorize the business record before opening the file.
-   Set a validated `Content-Type`.
-   Set a safe `Content-Disposition`.
-   Set content length when reliably known.
-   Stream to the response.
-   Close streams reliably.
-   Avoid logging contents or sensitive metadata.

The HTTP layer may use Spring MVC `StreamingResponseBody`. The
filesystem layer should not depend on HTTP response classes.

## 13. Storage keys and metadata

A storage key is an opaque identifier, for example:

``` text
f7d6c2e9-7a61-4a12-9d37-...
```

It is not an absolute path, client filename, public URL, or
authorization token.

A provider may organize files into subdirectories based on key prefixes
to avoid very large single directories. That layout remains an
implementation detail.

The owning module stores the key in its database. Provider migration can
move bytes while preserving business records, using a controlled
migration/mapping process.

## 14. Hostinger deployment

### Hostinger VPS

A Hostinger VPS can host the Spring Boot application, subject to the
selected OS, Java runtime, deployment configuration, and available
resources.

Example Linux storage root:

``` properties
platform.filesystem.provider=local
platform.filesystem.local.root=/var/lib/my-application/storage
```

This is an example path; choose a suitable directory for the actual VPS.

Operational requirements:

-   Run the application as a dedicated non-root OS user.
-   Grant that user only the required storage permissions.
-   Keep files outside the public web root.
-   Ensure the directory exists and is writable.
-   Monitor disk capacity.
-   Back up files separately from the database.
-   Define retention and recovery procedures.
-   Do not assume files survive VPS rebuilds, disk replacement, or
    migration without persistent storage and backups.

### Shared and cloud web hosting

Do not assume ordinary Hostinger shared or cloud web hosting can run
this Spring Boot Java application. Verify the exact hosting plan's
supported runtimes and deployment model with Hostinger. A PHP File
Manager or document root is not automatically a supported persistent
storage integration for a separate Spring Boot application.

### Environment-specific configuration

Local development:

``` properties
platform.filesystem.local.root=${FILE_STORAGE_ROOT:storage}
```

Linux VPS environment:

``` bash
export FILE_STORAGE_ROOT=/var/lib/my-application/storage
```

Keep production paths and secrets out of source control.

## 15. Future S3-compatible provider

The intended provider design is:

``` text
FileStorage
  ├── LocalFileStorage
  └── S3FileStorage
```

Both implement the same contract.

The S3 adapter maps:

-   `store` to object upload.
-   `open` to object retrieval stream.
-   `exists` to an object metadata/head request.
-   `delete` to object deletion.

Bucket, endpoint, region, credentials, encryption, and multipart upload
belong inside the S3 adapter and its configuration.

A future configuration might resemble:

``` properties
platform.filesystem.provider=s3
platform.filesystem.s3.endpoint=${S3_ENDPOINT}
platform.filesystem.s3.bucket=${S3_BUCKET}
platform.filesystem.s3.region=${S3_REGION}
```

These are proposed settings, not implemented properties. Do not select
`s3` until an actual provider, credentials handling, and integration
tests exist. Use a secret manager or deployment secrets for credentials;
never commit them to Git.

## 16. Multi-tenant isolation

A storage key does not prove tenant ownership.

The business module must:

1.  Resolve the authenticated principal and tenant through shared
    Security.
2.  Verify the target business record belongs to the current tenant.
3.  Verify the caller has the required permission.
4.  Obtain the storage key from that authorized business record.
5.  Ask filesystem to open the key.

Tenant-specific storage prefixes can provide an additional isolation
measure, but they do not replace authorization. Do not trust a tenant ID
supplied by the upload client as proof of ownership.

## 17. Quotas and limits

The initial configuration includes maximum individual file size and
maximum files per request. A complete quota system is a later phase.

Possible controls:

-   Maximum file size.
-   Maximum files per request.
-   Maximum total bytes per tenant.
-   Maximum file count per tenant.
-   Allowed file types per business use case.
-   Temporary-file retention.
-   Upload concurrency limits.

Reliable per-tenant quotas require coordinated accounting in a durable
data store when multiple application instances can upload concurrently.
An in-memory counter is insufficient.

## 18. Observability and audit

Log operational metadata, not file contents.

Useful fields:

-   Operation: STORE, OPEN, DELETE.
-   Provider.
-   Safe storage-key identifier.
-   Actual byte count.
-   Duration and outcome.
-   Request ID and correlation ID.
-   Owning module or business operation where available.

Do not log file bytes, credentials, signed URLs, sensitive filenames, or
absolute paths in client-facing errors.

Restricted document access may also need an event through shared
Security audit. The owning business module supplies the business
context; filesystem should not invent the business meaning of access.

## 19. Testing strategy

### Unit tests

Test:

-   Unique generated keys independent of original filenames.
-   Empty-file policy.
-   Maximum-size enforcement.
-   Actual streamed byte count.
-   MIME/content validation.
-   SHA-256 checksum.
-   Missing-key behavior.
-   Delete behavior.
-   Path traversal and absolute-path attempts.
-   Symlink escape attempts where relevant.
-   I/O failures and partial writes.
-   Provider selection and invalid configuration.

### Integration tests

Use a temporary directory, not a developer's real storage folder.

1.  Store a file.
2.  Verify it exists under the temporary root.
3.  Read it back and compare bytes.
4.  Compare SHA-256 checksum.
5.  Delete it.
6.  Verify it no longer exists.
7.  Try an invalid path and verify rejection.
8.  Simulate failure and verify partial-file cleanup.

### Business-module tests

For Products, Identity, and Orders, test:

-   Authorization occurs before protected downloads.
-   One tenant cannot retrieve another tenant's file.
-   Business records store the returned key.
-   Database failure after upload triggers compensation or
    reconciliation.
-   Replacing a file does not delete the old file before the new
    reference commits.

Build commands:

``` powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
```

Record compile and test outcomes separately. Creating source files alone
does not mean a phase is complete.

## 20. Production checklist

-   [ ] Storage root is outside public web root.
-   [ ] Application runs as non-root user.
-   [ ] Storage permissions are least-privilege.
-   [ ] Reverse proxy, multipart, and filesystem limits agree.
-   [ ] Actual content is validated for sensitive file categories.
-   [ ] Storage keys are generated by the server.
-   [ ] Path traversal and symlink behavior are tested.
-   [ ] Downloads require business authorization.
-   [ ] Tenant isolation is enforced by the owning module.
-   [ ] Database/storage consistency has a recovery strategy.
-   [ ] Disk capacity and failures are monitored.
-   [ ] File backups exist and restoration is tested.
-   [ ] Retention and deletion policies are defined.
-   [ ] Provider credentials are not committed to Git.
-   [ ] Provider configuration is validated at startup.
-   [ ] Upload, read, delete, and authorization tests pass.

## 21. Core design rules

1.  Business modules depend on the filesystem API, never a concrete
    provider.
2.  Filesystem owns physical bytes; business modules own business
    metadata and relationships.
3.  Storage keys are opaque identifiers, not paths or URLs.
4.  Filenames, MIME types, and declared sizes are untrusted.
5.  Validate while streaming.
6.  Keep private files outside the public web root.
7.  Authorize through the owning business module before opening a
    protected file.
8.  Enforce tenant ownership in business queries and policies.
9.  Treat storage and database changes as a consistency workflow, not
    one atomic transaction.
10. Keep provider SDKs and provider-specific settings inside adapters.
11. Back up storage independently and test restoration.
12. Do not claim cloud-provider support until its adapter and tests
    exist.

## 22. Final mental model

Think of filesystem as a shared infrastructure capability, similar to
the shared Cache module:

-   Cache hides Redis and cache implementation details.
-   Filesystem hides local disk and object-storage implementation
    details.
-   Security supplies identity context and authorization capabilities.
-   Business modules own their business rules and data.

A Product service should say: **"Store this product image and return a
storage key."**

It should not say: **"Create this directory, construct this server path,
choose a filename, write bytes to disk, and manage file permissions."**

That separation makes storage reusable across the service-oriented
application and allows the provider to change without rewriting business
services.

### Implementation status reminder

This guide describes the intended architecture and phased
implementation. The initial filesystem foundation was supplied, but the
last reported full Maven build was blocked by two method-name errors in
`DefaultSecurity`. The actual provider methods are `current()`. Correct
the facade calls and rerun the build before marking Phase 1
compile-verified.
