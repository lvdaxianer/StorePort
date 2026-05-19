package cc.lvdaxianerplus.storeport.provider.localfs;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ListObjectsPagination.estimateListCapacity;
import static cc.lvdaxianerplus.storeport.core.internal.ListObjectsPagination.paginate;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageAccessDeniedException;
import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.exception.StorageOperationException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsResult;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Stream;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 本地文件系统 provider，将对象存储语义映射到本地目录和文件。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class LocalFileSystemStorageProvider implements StorageProvider {

    private static final String PROVIDER_TYPE = "localfs";
    private static final String CONTENT_TYPE_PROPERTY = "contentType";
    private static final String ETAG_PROPERTY = "etag";
    private static final String METADATA_PREFIX = "metadata.";
    private static final String TEMP_FILE_SUFFIX = ".storeport.tmp";
    private static final String METADATA_FILE_SUFFIX = ".storeport.meta";
    private static final String LOCK_FILE_SUFFIX = ".storeport.lock";
    private static final String ETAG_ALGORITHM = "SHA-256";
    private static final String ROOT_DIR_NOT_DIRECTORY_MESSAGE = "localfs rootDir must be a directory";
    private static final String ROOT_DIR_NOT_WRITABLE_MESSAGE = "localfs rootDir is not writable";
    private static final int OBJECT_LOCK_STRIPE_COUNT = 64;
    private static final ReentrantLock[] OBJECT_LOCKS = createObjectLocks();

    private final LocalFsPaths paths = new LocalFsPaths();

    /**
     * 返回 provider 类型。
     *
     * @return 固定返回 localfs
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public String getProviderType() {
        return PROVIDER_TYPE;
    }

    /**
     * 显式校验 localfs profile，并提前准备根目录。
     *
     * @param profile 存储 profile，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    public void validateProfile(StorageProfile profile) {
        StorageProfile checkedProfile = requireNonNull(profile, "profile");
        Path rootDirectory = paths.rootDirectory(checkedProfile);

        try {
            ensureRootDirectoryReady(rootDirectory);
        } catch (IOException error) {
            throw new StorageInvalidConfigException(error.getMessage(), error);
        }
    }

    /**
     * 写入对象到本地文件系统。
     *
     * @param profile 存储 profile，不能为空
     * @param request 写入请求，不能为空
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
        PutObjectRequest checkedRequest = requirePutRequest(request);
        Path targetPath = paths.objectPath(profile, checkedRequest.objectKey());
        Path metadataPath = paths.metadataPath(profile, checkedRequest.objectKey());
        Path lockPath = paths.lockPath(profile, checkedRequest.objectKey());

        try {
            return withObjectLock(targetPath, () -> withFileLock(lockPath, () -> putLocked(checkedRequest, targetPath, metadataPath)));
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + checkedRequest.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to store object: " + checkedRequest.objectKey(), error);
        }
    }

    /**
     * 在同对象锁保护下执行写入逻辑。
     *
     * @param request 已校验写入请求
     * @param targetPath 对象文件路径
     * @param metadataPath 元数据文件路径
     * @return 写入结果
     * @throws IOException 写入失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private PutObjectResult putLocked(PutObjectRequest request, Path targetPath, Path metadataPath) throws IOException {
        ExistingObjectBackup backup = prepareBackupForWrite(targetPath, metadataPath, request);

        try {
            StoredContent storedContent = storeContent(request, targetPath, metadataPath);
            writeMetadata(request, metadataPath, storedContent.etag());
            cleanupBackup(backup);
            return new PutObjectResult(
                request.objectKey(),
                storedContent.etag(),
                storedContent.contentLength(),
                request.contentType()
            );
        } catch (FileAlreadyExistsException error) {
            throw new StorageConflictException("object already exists: " + request.objectKey(), error);
        } catch (AccessDeniedException error) {
            rollbackFailedWrite(targetPath, metadataPath, backup, error);
            throw error;
        } catch (IOException error) {
            rollbackFailedWrite(targetPath, metadataPath, backup, error);
            throw error;
        }
    }

    /**
     * 在正式写入前准备旧对象备份，并在备份阶段失败时直接做异常映射。
     *
     * @param targetPath 内容文件路径
     * @param metadataPath 元数据文件路径
     * @param request 已校验写入请求
     * @return 已准备完成的备份信息
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private ExistingObjectBackup prepareBackupForWrite(Path targetPath, Path metadataPath, PutObjectRequest request) {
        try {
            return prepareBackup(targetPath, metadataPath, request.overwrite());
        } catch (FileAlreadyExistsException error) {
            throw new StorageConflictException("object already exists: " + request.objectKey(), error);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to store object: " + request.objectKey(), error);
        }
    }

    /**
     * 读取本地对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 读取请求，不能为空
     * @return 存储对象结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public StoredObject get(StorageProfile profile, GetObjectRequest request) {
        GetObjectRequest checkedRequest = requireGetRequest(request);
        Path targetPath = paths.objectPath(profile, checkedRequest.objectKey());
        Path metadataPath = paths.metadataPath(profile, checkedRequest.objectKey());
        Path lockPath = paths.lockPath(profile, checkedRequest.objectKey());

        try {
            return withObjectLock(
                targetPath,
                () -> withFileLock(lockPath, () -> readStoredObject(targetPath, metadataPath, checkedRequest.objectKey()))
            );
        } catch (NoSuchFileException error) {
            throw new StorageNotFoundException("object not found: " + checkedRequest.objectKey(), error);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + checkedRequest.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to read object: " + checkedRequest.objectKey(), error);
        }
    }

    /**
     * 删除本地对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 删除请求，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public void delete(StorageProfile profile, DeleteObjectRequest request) {
        DeleteObjectRequest checkedRequest = requireDeleteRequest(request);
        Path targetPath = paths.objectPath(profile, checkedRequest.objectKey());
        Path metadataPath = paths.metadataPath(profile, checkedRequest.objectKey());
        Path lockPath = paths.lockPath(profile, checkedRequest.objectKey());

        try {
            withObjectLock(targetPath, () -> {
                withFileLock(lockPath, () -> {
                    deleteRegularFileIfExists(targetPath);
                    deleteRegularFileIfExists(metadataPath);
                });
            });
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + checkedRequest.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to delete object: " + checkedRequest.objectKey(), error);
        }
    }

    /**
     * 判断本地对象是否存在。
     *
     * @param profile 存储 profile，不能为空
     * @param request 存在性请求，不能为空
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
        ExistsObjectRequest checkedRequest = requireExistsRequest(request);
        Path targetPath = paths.objectPath(profile, checkedRequest.objectKey());
        Path lockPath = paths.lockPath(profile, checkedRequest.objectKey());

        try {
            return withObjectLock(targetPath, () -> withFileLock(lockPath, () -> findRegularFileAttributes(targetPath).isPresent()));
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + checkedRequest.objectKey(), error);
        } catch (SecurityException error) {
            throw new StorageAccessDeniedException("access denied for object: " + checkedRequest.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to check object existence: " + checkedRequest.objectKey(), error);
        }
    }

    /**
     * 获取本地对象元数据。
     *
     * @param profile 存储 profile，不能为空
     * @param request 元数据请求，不能为空
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
        StatObjectRequest checkedRequest = requireStatRequest(request);
        Path targetPath = paths.objectPath(profile, checkedRequest.objectKey());
        Path metadataPath = paths.metadataPath(profile, checkedRequest.objectKey());
        Path lockPath = paths.lockPath(profile, checkedRequest.objectKey());

        try {
            return withObjectLock(
                targetPath,
                () -> withFileLock(lockPath, () -> readObjectMetadata(targetPath, metadataPath, checkedRequest.objectKey()))
            );
        } catch (NoSuchFileException error) {
            throw new StorageNotFoundException("object not found: " + checkedRequest.objectKey(), error);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + checkedRequest.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to stat object: " + checkedRequest.objectKey(), error);
        }
    }

    /**
     * 列出本地对象元信息。
     *
     * @param profile 存储 profile，不能为空
     * @param request 列表请求，不能为空
     * @return 对象元信息列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public ListObjectsResult list(StorageProfile profile, ListObjectsRequest request) {
        StorageProfile checkedProfile = requireNonNull(profile, "profile");
        ListObjectsRequest checkedRequest = requireListRequest(request);
        Path bucketDirectory = paths.bucketDirectory(checkedProfile);

        try {
            ensureRootDirectoryReady(paths.rootDirectory(checkedProfile));
            ListedObjects listedObjects = readListedObjects(bucketDirectory, checkedRequest);
            return paginate(listedObjects.objects(), listedObjects.commonPrefixes(), checkedRequest);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object listing", error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to list objects", error);
        }
    }

    /**
     * 校验写入请求不能为空。
     *
     * @param request 写入请求
     * @return 原始写入请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private PutObjectRequest requirePutRequest(PutObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验读取请求不能为空。
     *
     * @param request 读取请求
     * @return 原始读取请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private GetObjectRequest requireGetRequest(GetObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验删除请求不能为空。
     *
     * @param request 删除请求
     * @return 原始删除请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private DeleteObjectRequest requireDeleteRequest(DeleteObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验存在性请求不能为空。
     *
     * @param request 存在性请求
     * @return 原始存在性请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private ExistsObjectRequest requireExistsRequest(ExistsObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验列表请求不能为空。
     *
     * @param request 列表请求
     * @return 原始列表请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ListObjectsRequest requireListRequest(ListObjectsRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验元数据请求不能为空。
     *
     * @param request 元数据请求
     * @return 原始元数据请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StatObjectRequest requireStatRequest(StatObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 确保根目录存在、为目录且可写。
     *
     * @param rootDirectory 根目录路径
     * @throws IOException 目录准备失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void ensureRootDirectoryReady(Path rootDirectory) throws IOException {
        if (Files.exists(rootDirectory, LinkOption.NOFOLLOW_LINKS)) {
            verifyRootDirectoryType(rootDirectory);
        } else {
            Files.createDirectories(rootDirectory);
        }

        // rootDir 必须是目录，避免后续对象路径解析落到普通文件之下。
        if (Files.isDirectory(rootDirectory, LinkOption.NOFOLLOW_LINKS)) {
            verifyRootDirectoryWritable(rootDirectory);
        } else {
            throw new IOException(ROOT_DIR_NOT_DIRECTORY_MESSAGE);
        }
    }

    /**
     * 读取目录下的对象列表。
     *
     * @param bucketDirectory bucket 目录
     * @param request 列表请求
     * @return 对象元信息列表
     * @throws IOException 遍历失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ListedObjects readListedObjects(Path bucketDirectory, ListObjectsRequest request) throws IOException {
        java.util.List<ObjectMetadata> objects = new ArrayList<>(estimateListCapacity(request.limit()));
        java.util.Set<String> commonPrefixes = new LinkedHashSet<>(estimateListCapacity(request.limit()));

        if (Files.exists(bucketDirectory, LinkOption.NOFOLLOW_LINKS)) {
            collectListedObjects(objects, commonPrefixes, bucketDirectory, request);
        } else {
            // bucket 目录缺失时直接返回空列表，保持只读列举的无副作用语义。
        }

        objects.sort(Comparator.comparing(ObjectMetadata::objectKey));
        List<String> orderedCommonPrefixes = new ArrayList<>(commonPrefixes);
        orderedCommonPrefixes.sort(String::compareTo);
        return new ListedObjects(objects, orderedCommonPrefixes);
    }

    /**
     * 收集 bucket 目录下命中的对象元数据。
     *
     * @param objects 结果列表
     * @param bucketDirectory bucket 目录
     * @param request 列表请求
     * @throws IOException 遍历失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void collectListedObjects(
        java.util.List<ObjectMetadata> objects,
        java.util.Set<String> commonPrefixes,
        Path bucketDirectory,
        ListObjectsRequest request
    ) throws IOException {
        try (Stream<Path> pathsStream = Files.walk(bucketDirectory)) {
            pathsStream
                .filter(this::isRegularObjectPath)
                .filter(path -> !isInternalStoragePath(path))
                .forEach(path -> addListedObject(objects, commonPrefixes, bucketDirectory, path, request));
        }
    }

    /**
     * 将命中的对象加入结果列表。
     *
     * @param objects 结果列表
     * @param bucketDirectory bucket 目录
     * @param objectPath 对象文件路径
     * @param request 列表请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void addListedObject(
        java.util.List<ObjectMetadata> objects,
        java.util.Set<String> commonPrefixes,
        Path bucketDirectory,
        Path objectPath,
        ListObjectsRequest request
    ) {
        String objectKey = toObjectKey(bucketDirectory, objectPath);
        String prefix = request.prefix();

        // prefix 命中时才继续处理，避免无效 stat 开销。
        if (prefix == null || objectKey.startsWith(prefix)) {
            if (shouldAddAsFlatObject(request)) {
                addFlatListedObject(objects, objectPath, objectKey);
            } else {
                addDirectoryViewResult(objects, commonPrefixes, objectPath, objectKey, prefix, request.delimiter());
            }
        } else {
            // 当前对象不匹配 prefix。
        }
    }

    /**
     * 判断当前请求是否应按平铺对象视图返回结果。
     *
     * @param request 列表请求
     * @return true 表示平铺视图，false 表示目录聚合视图
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private boolean shouldAddAsFlatObject(ListObjectsRequest request) {
        if (request.delimiter() == null) {
            return true;
        } else {
            return request.recursive();
        }
    }

    /**
     * 追加平铺列表结果。
     *
     * @param objects 结果列表
     * @param objectPath 对象路径
     * @param objectKey 对象键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void addFlatListedObject(java.util.List<ObjectMetadata> objects, Path objectPath, String objectKey) {
        try {
            objects.add(readObjectMetadata(objectPath, toMetadataPath(objectPath), objectKey));
        } catch (IOException error) {
            throw new StorageOperationException("failed to list objects", error);
        }
    }

    /**
     * 追加目录视图结果。
     *
     * @param objects 当前层对象列表
     * @param commonPrefixes 当前层目录前缀集合
     * @param objectPath 对象路径
     * @param objectKey 对象键
     * @param prefix 查询前缀
     * @param delimiter 目录分隔符
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void addDirectoryViewResult(
        java.util.List<ObjectMetadata> objects,
        java.util.Set<String> commonPrefixes,
        Path objectPath,
        String objectKey,
        String prefix,
        String delimiter
    ) {
        String normalizedPrefix = prefix == null ? "" : prefix;
        String remainingPath = objectKey.substring(normalizedPrefix.length());
        int delimiterIndex = remainingPath.indexOf(delimiter);

        // 当前层直接文件进入 objects，子路径则归并到 commonPrefixes。
        if (delimiterIndex < 0) {
            addFlatListedObject(objects, objectPath, objectKey);
        } else {
            commonPrefixes.add(normalizedPrefix + remainingPath.substring(0, delimiterIndex + delimiter.length()));
        }
    }

    /**
     * 判断路径是否为 metadata 文件。
     *
     * @param path 路径
     * @return true 表示 metadata 文件，false 表示对象文件
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private boolean isInternalStoragePath(Path path) {
        String fileName = path.getFileName().toString();

        // 内部 metadata、lock、临时文件都不应暴露给对象列表。
        if (fileName.endsWith(METADATA_FILE_SUFFIX)) {
            return true;
        } else if (fileName.endsWith(LOCK_FILE_SUFFIX)) {
            return true;
        } else if (fileName.endsWith(TEMP_FILE_SUFFIX)) {
            return true;
        } else {
            return fileName.contains(TEMP_FILE_SUFFIX + ".");
        }
    }

    /**
     * 判断路径是否为真实普通对象文件。
     *
     * @param path 路径
     * @return true 表示普通文件，false 表示目录或符号链接
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private boolean isRegularObjectPath(Path path) {
        return Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    /**
     * 将对象文件路径转换为对象键。
     *
     * @param bucketDirectory bucket 目录
     * @param objectPath 对象文件路径
     * @return 对象键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String toObjectKey(Path bucketDirectory, Path objectPath) {
        return bucketDirectory.relativize(objectPath).toString().replace('\\', '/');
    }

    /**
     * 由对象文件路径推导 metadata 路径。
     *
     * @param objectPath 对象文件路径
     * @return metadata 路径
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private Path toMetadataPath(Path objectPath) {
        return objectPath.resolveSibling(objectPath.getFileName().toString() + METADATA_FILE_SUFFIX);
    }

    /**
     * 目录视图读取结果。
     *
     * @param objects 当前层对象列表
     * @param commonPrefixes 当前层目录前缀列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private record ListedObjects(
        java.util.List<ObjectMetadata> objects,
        java.util.List<String> commonPrefixes
    ) {
    }

    /**
     * 校验根目录路径类型必须为目录。
     *
     * @param rootDirectory 根目录路径
     * @throws IOException 根目录不是目录时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void verifyRootDirectoryType(Path rootDirectory) throws IOException {
        if (Files.isDirectory(rootDirectory, LinkOption.NOFOLLOW_LINKS)) {
            // 显式保留目录分支，便于后续统一走可写性探测逻辑。
        } else {
            throw new IOException(ROOT_DIR_NOT_DIRECTORY_MESSAGE);
        }
    }

    /**
     * 校验根目录是否具备可写能力。
     *
     * @param rootDirectory 根目录路径
     * @throws IOException 可写性检查失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void verifyRootDirectoryWritable(Path rootDirectory) throws IOException {
        Path probePath = createRootDirectoryProbeFile(rootDirectory);

        try {
            Files.deleteIfExists(probePath);
        } catch (IOException error) {
            throw new IOException(ROOT_DIR_NOT_WRITABLE_MESSAGE, error);
        }
    }

    /**
     * 创建根目录可写性探测文件。
     *
     * @param rootDirectory 根目录路径
     * @return 探测文件路径
     * @throws IOException 创建探测文件失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Path createRootDirectoryProbeFile(Path rootDirectory) throws IOException {
        try {
            return Files.createTempFile(rootDirectory, "storeport-root-check", ".tmp");
        } catch (AccessDeniedException error) {
            throw new IOException(ROOT_DIR_NOT_WRITABLE_MESSAGE, error);
        }
    }

    /**
     * 创建父级目录。
     *
     * @param targetPath 目标文件路径
     * @throws IOException 创建目录失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    private void createParentDirectories(Path targetPath) throws IOException {
        Path parentPath = targetPath.getParent();

        // 只有存在父目录时才尝试创建，避免空父节点分支错误
        if (parentPath != null) {
            Files.createDirectories(parentPath);
        } else {
            // 保持空分支显式，说明当前路径本身已是 bucket 根层文件
        }
    }

    /**
     * 执行对象内容落盘。
     *
     * @param request 写入请求
     * @param targetPath 目标路径
     * @param metadataPath 元数据路径
     * @return 实际落盘结果
     * @throws IOException 写入失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StoredContent storeContent(PutObjectRequest request, Path targetPath, Path metadataPath) throws IOException {
        createParentDirectories(targetPath);
        createParentDirectories(metadataPath);
        Path tempPath = createTempPath(targetPath);

        try {
            StoredContent storedContent = copyContent(request, tempPath);
            moveContent(tempPath, targetPath, request.overwrite());
            return storedContent;
        } catch (IOException error) {
            cleanupTempPath(tempPath, error);
            throw error;
        }
    }

    /**
     * 复制输入流内容到目标路径。
     *
     * @param request 写入请求
     * @param targetPath 目标文件路径
     * @return 实际落盘结果
     * @throws IOException 复制失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    private StoredContent copyContent(PutObjectRequest request, Path targetPath) throws IOException {
        MessageDigest messageDigest = createEtagDigest();

        // 复制内容时同步计算 etag，避免写入完成后再次读取文件计算摘要。
        try (DigestInputStream digestInputStream = new DigestInputStream(request.content(), messageDigest)) {
            long storedLength = Files.copy(digestInputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            return new StoredContent(storedLength, toHex(messageDigest.digest()));
        }
    }

    /**
     * 创建同目录临时文件路径。
     *
     * @param targetPath 目标文件路径
     * @return 临时文件路径
     * @throws IOException 创建失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Path createTempPath(Path targetPath) throws IOException {
        return Files.createTempFile(targetPath.getParent(), targetPath.getFileName().toString(), TEMP_FILE_SUFFIX);
    }

    /**
     * 将临时文件移动为最终对象文件。
     *
     * @param tempPath 临时文件路径
     * @param targetPath 目标文件路径
     * @param overwrite 是否允许覆盖
     * @throws IOException 移动失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void moveContent(Path tempPath, Path targetPath, boolean overwrite) throws IOException {
        // 允许覆盖时显式替换现有文件，保持调用方期望的覆盖语义
        if (overwrite) {
            Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } else {
            // 禁止覆盖时依赖 move 的已存在异常，避免先检查后写入的竞态窗口
            Files.move(tempPath, targetPath);
        }
    }

    /**
     * 清理失败写入留下的临时文件。
     *
     * @param tempPath 临时文件路径
     * @param originalError 原始异常
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void cleanupTempPath(Path tempPath, IOException originalError) {
        try {
            Files.deleteIfExists(tempPath);
        } catch (IOException cleanupError) {
            originalError.addSuppressed(cleanupError);
        }
    }

    /**
     * 写入旁路元数据文件。
     *
     * @param request 写入请求
     * @param metadataPath 元数据文件路径
     * @param etag 内容摘要
     * @throws IOException 写入失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void writeMetadata(PutObjectRequest request, Path metadataPath, String etag) throws IOException {
        ensureRegularFilePath(metadataPath);
        Properties properties = toMetadataProperties(request, etag);

        try (OutputStream outputStream = Files.newOutputStream(
            metadataPath,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE
        )) {
            properties.store(outputStream, "storeport localfs metadata");
        }
    }

    /**
     * 将写入请求转换为旁路元数据属性。
     *
     * @param request 写入请求
     * @param etag 内容摘要
     * @return 可持久化属性对象
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Properties toMetadataProperties(PutObjectRequest request, String etag) {
        Properties properties = new Properties();
        properties.setProperty(CONTENT_TYPE_PROPERTY, request.contentType() == null ? "" : request.contentType());
        properties.setProperty(ETAG_PROPERTY, etag);

        // 将业务元数据逐项持久化，保证后续 get/stat 可以完整恢复
        for (Map.Entry<String, String> entry : request.metadata().entrySet()) {
            properties.setProperty(buildMetadataPropertyName(entry.getKey()), entry.getValue());
        }

        return properties;
    }

    /**
     * 构建元数据属性名。
     *
     * @param key 元数据键
     * @return 带前缀的属性名
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String buildMetadataPropertyName(String key) {
        return new StringBuilder(METADATA_PREFIX.length() + key.length()).append(METADATA_PREFIX).append(key).toString();
    }

    /**
     * 读取旁路元数据文件。
     *
     * @param metadataPath 元数据文件路径
     * @return 读取后的元数据结果
     * @throws IOException 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StoredObjectMetadata readMetadata(Path metadataPath) throws IOException {
        ensureRegularFilePath(metadataPath);
        Properties properties = loadMetadataProperties(metadataPath);
        Map<String, String> metadata = extractMetadata(properties);
        return new StoredObjectMetadata(
            normalizeOptionalText(properties.getProperty(CONTENT_TYPE_PROPERTY)),
            normalizeOptionalText(properties.getProperty(ETAG_PROPERTY)),
            immutableStringMap(metadata)
        );
    }

    /**
     * 加载旁路元数据属性文件。
     *
     * @param metadataPath 元数据文件路径
     * @return 属性对象
     * @throws IOException 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Properties loadMetadataProperties(Path metadataPath) throws IOException {
        Properties properties = new Properties();

        // 元数据文件存在时恢复显式 contentType 和自定义 metadata
        try {
            try (InputStream inputStream = Files.newInputStream(metadataPath, StandardOpenOption.READ)) {
                properties.load(inputStream);
            }
        } catch (NoSuchFileException error) {
            // 历史对象或无元数据文件场景返回空属性，保持向后兼容
        }

        return properties;
    }

    /**
     * 从属性文件中提取业务元数据。
     *
     * @param properties 属性对象
     * @return 用户元数据映射
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Map<String, String> extractMetadata(Properties properties) {
        Map<String, String> metadata = createMetadataMap(properties);

        for (String propertyName : properties.stringPropertyNames()) {
            // 只提取 metadata 前缀字段，避免污染保留属性
            if (propertyName.startsWith(METADATA_PREFIX)) {
                metadata.put(propertyName.substring(METADATA_PREFIX.length()), properties.getProperty(propertyName));
            } else {
                // 非 metadata 前缀字段交给专用属性读取
            }
        }

        return metadata;
    }

    /**
     * 构建读取结果对象。
     *
     * @param targetPath 对象文件路径
     * @param metadataPath 元数据文件路径
     * @param objectKey 对象键
     * @return 存储对象结果
     * @throws IOException 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StoredObject readStoredObject(Path targetPath, Path metadataPath, String objectKey) throws IOException {
        ensureObjectExists(targetPath, objectKey);
        long contentLength = Files.size(targetPath);
        StoredObjectMetadata metadata = readMetadata(metadataPath);
        return openStoredObject(targetPath, objectKey, contentLength, metadata);
    }

    /**
     * 构建对象元数据结果。
     *
     * @param targetPath 对象文件路径
     * @param metadataPath 元数据文件路径
     * @param objectKey 对象键
     * @return 对象元数据
     * @throws IOException 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private ObjectMetadata readObjectMetadata(Path targetPath, Path metadataPath, String objectKey) throws IOException {
        ensureObjectExists(targetPath, objectKey);
        FileTime lastModifiedTime = Files.getLastModifiedTime(targetPath);
        long contentLength = Files.size(targetPath);
        StoredObjectMetadata metadata = readMetadata(metadataPath);
        return new ObjectMetadata(
            objectKey,
            contentLength,
            metadata.contentType(),
            metadata.etag(),
            Instant.ofEpochMilli(lastModifiedTime.toMillis()),
            metadata.metadata()
        );
    }

    /**
     * 查询目标路径是否存在普通文件属性。
     *
     * @param targetPath 目标路径
     * @return 命中普通文件时返回属性，否则返回空
     * @throws IOException 属性读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Optional<BasicFileAttributes> findRegularFileAttributes(Path targetPath) throws IOException {
        Optional<BasicFileAttributes> attributes = findPathAttributes(targetPath);

        // 只有普通文件才符合对象存储语义，其余文件类型统一视为缺失
        if (attributes.isPresent() && attributes.get().isRegularFile()) {
            return attributes;
        } else {
            return Optional.empty();
        }
    }

    /**
     * 读取路径属性；缺失路径返回空，其余 IO 错误继续向上抛出。
     *
     * @param targetPath 目标路径
     * @return 路径属性
     * @throws IOException 属性读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Optional<BasicFileAttributes> findPathAttributes(Path targetPath) throws IOException {
        try {
            return Optional.of(Files.readAttributes(targetPath, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS));
        } catch (NoSuchFileException error) {
            return Optional.empty();
        }
    }

    /**
     * 校验对象是否存在且是普通文件。
     *
     * @param targetPath 目标路径
     * @param objectKey 对象键
     * @throws IOException 文件属性读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void ensureObjectExists(Path targetPath, String objectKey) throws IOException {
        Optional<BasicFileAttributes> attributes = findRegularFileAttributes(targetPath);

        // 使用真实文件属性判断存在性，避免 Files.exists 将权限问题误判为不存在
        if (attributes.isEmpty()) {
            throw new StorageNotFoundException("object not found: " + objectKey);
        } else {
            // 文件存在且类型正确，允许继续处理
        }
    }

    /**
     * 删除对象文件；目录、符号链接和缺失路径统一视为无对象可删。
     *
     * @param targetPath 目标路径
     * @throws IOException 删除失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void deleteRegularFileIfExists(Path targetPath) throws IOException {
        Optional<BasicFileAttributes> attributes = findRegularFileAttributes(targetPath);

        // 仅普通文件才参与对象删除，避免把目录或符号链接误当成对象处理。
        if (attributes.isPresent()) {
            Files.delete(targetPath);
        } else {
            // 缺失路径或非普通文件都按无对象处理，保持 delete 幂等语义。
        }
    }

    /**
     * 根据属性数量预估元数据 Map 容量。
     *
     * @param properties 属性对象
     * @return 预估后的可变 Map
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Map<String, String> createMetadataMap(Properties properties) {
        int capacity = calculateMapCapacity(properties.size());
        return new LinkedHashMap<>(capacity);
    }

    /**
     * 计算 HashMap 建议初始容量。
     *
     * @param elementCount 元素数量
     * @return 建议容量
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private int calculateMapCapacity(int elementCount) {
        // 至少保留默认最小容量，避免小集合被算成 0 导致再次扩容。
        if (elementCount <= 0) {
            return 1;
        } else {
            return Math.max(1, (int) Math.ceil(elementCount / 0.75D));
        }
    }

    /**
     * 打开对象输入流并构建读取结果。
     *
     * @param targetPath 对象文件路径
     * @param objectKey 对象键
     * @param contentLength 内容长度
     * @param metadata 元数据读取结果
     * @return 存储对象结果
     * @throws IOException 打开流失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StoredObject openStoredObject(
        Path targetPath,
        String objectKey,
        long contentLength,
        StoredObjectMetadata metadata
    ) throws IOException {
        InputStream inputStream = Files.newInputStream(targetPath, StandardOpenOption.READ);
        return new StoredObject(objectKey, inputStream, contentLength, metadata.contentType(), metadata.metadata());
    }

    /**
     * 创建用于计算 etag 的摘要器。
     *
     * @return SHA-256 摘要器
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private MessageDigest createEtagDigest() {
        try {
            return MessageDigest.getInstance(ETAG_ALGORITHM);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("missing digest algorithm: " + ETAG_ALGORITHM, error);
        }
    }

    /**
     * 将摘要字节转换为十六进制字符串。
     *
     * @param digest 摘要字节
     * @return 十六进制摘要
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String toHex(byte[] digest) {
        StringBuilder builder = new StringBuilder(digest.length * 2);

        for (byte value : digest) {
            builder.append(String.format("%02x", value));
        }

        return builder.toString();
    }

    /**
     * 在对象键对应的条带锁下执行带返回值操作。
     *
     * @param objectPath 对象路径
     * @param supplier 受保护操作
     * @param <T> 返回值类型
     * @return 操作返回值
     * @throws IOException 操作失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private <T> T withObjectLock(Path objectPath, StorageIoSupplier<T> supplier) throws IOException {
        ReentrantLock objectLock = objectLockFor(objectPath);
        objectLock.lock();

        try {
            return supplier.get();
        } finally {
            objectLock.unlock();
        }
    }

    /**
     * 在对象键对应的条带锁下执行无返回值操作。
     *
     * @param objectPath 对象路径
     * @param runnable 受保护操作
     * @throws IOException 操作失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void withObjectLock(Path objectPath, StorageIoRunnable runnable) throws IOException {
        withObjectLock(objectPath, () -> {
            runnable.run();
            return null;
        });
    }

    /**
     * 根据对象路径选择条带锁。
     *
     * @param objectPath 对象路径
     * @return 对应条带锁
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private ReentrantLock objectLockFor(Path objectPath) {
        int lockIndex = Math.floorMod(objectPath.normalize().toString().hashCode(), OBJECT_LOCK_STRIPE_COUNT);
        return OBJECT_LOCKS[lockIndex];
    }

    /**
     * 创建固定数量的对象条带锁。
     *
     * @return 条带锁数组
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static ReentrantLock[] createObjectLocks() {
        ReentrantLock[] objectLocks = new ReentrantLock[OBJECT_LOCK_STRIPE_COUNT];

        for (int index = 0; index < OBJECT_LOCK_STRIPE_COUNT; index++) {
            objectLocks[index] = new ReentrantLock();
        }

        return objectLocks;
    }

    /**
     * 在锁文件保护下执行带返回值操作。
     *
     * @param lockPath 锁文件路径
     * @param supplier 受保护操作
     * @param <T> 返回值类型
     * @return 操作结果
     * @throws IOException 获取文件锁或执行失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private <T> T withFileLock(Path lockPath, StorageIoSupplier<T> supplier) throws IOException {
        createParentDirectories(lockPath);

        try (FileChannel fileChannel = FileChannel.open(
            lockPath,
            StandardOpenOption.CREATE,
            StandardOpenOption.WRITE
        ); FileLock ignored = fileChannel.lock()) {
            return supplier.get();
        }
    }

    /**
     * 在锁文件保护下执行无返回值操作。
     *
     * @param lockPath 锁文件路径
     * @param runnable 受保护操作
     * @throws IOException 获取文件锁或执行失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void withFileLock(Path lockPath, StorageIoRunnable runnable) throws IOException {
        withFileLock(lockPath, () -> {
            runnable.run();
            return null;
        });
    }

    /**
     * 在覆盖写入前准备旧对象备份。
     *
     * @param targetPath 内容文件路径
     * @param metadataPath 元数据文件路径
     * @param overwrite 是否允许覆盖
     * @return 备份结果
     * @throws IOException 备份失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private ExistingObjectBackup prepareBackup(Path targetPath, Path metadataPath, boolean overwrite) throws IOException {
        // 仅覆盖场景需要备份旧对象，新写入失败时直接删除新文件即可回滚。
        if (overwrite) {
            return backupExistingObject(targetPath, metadataPath);
        } else {
            return ExistingObjectBackup.empty();
        }
    }

    /**
     * 备份当前对象内容与元数据文件。
     *
     * @param targetPath 内容文件路径
     * @param metadataPath 元数据文件路径
     * @return 备份结果
     * @throws IOException 备份失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private ExistingObjectBackup backupExistingObject(Path targetPath, Path metadataPath) throws IOException {
        Optional<Path> contentBackupPath = Optional.empty();
        Optional<Path> metadataBackupPath = Optional.empty();

        try {
            contentBackupPath = moveToBackupIfExists(targetPath);
            metadataBackupPath = moveToBackupIfExists(metadataPath);
            return new ExistingObjectBackup(contentBackupPath, metadataBackupPath);
        } catch (IOException error) {
            restoreBackupPath(contentBackupPath, targetPath, error);
            restoreBackupPath(metadataBackupPath, metadataPath, error);
            throw error;
        }
    }

    /**
     * 当源路径存在时移动到备份路径。
     *
     * @param sourcePath 原始路径
     * @return 备份路径，若源路径不存在则返回空
     * @throws IOException 移动失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Optional<Path> moveToBackupIfExists(Path sourcePath) throws IOException {
        ensureRegularFilePath(sourcePath);
        Path backupPath = createBackupPath(sourcePath);

        try {
            Files.move(sourcePath, backupPath);
            return Optional.of(backupPath);
        } catch (NoSuchFileException error) {
            return Optional.empty();
        }
    }

    /**
     * 校验目标路径若存在则必须是普通文件。
     *
     * @param sourcePath 原始路径
     * @throws IOException 存在非普通文件时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void ensureRegularFilePath(Path sourcePath) throws IOException {
        Optional<BasicFileAttributes> attributes = findPathAttributes(sourcePath);

        // 覆盖旧对象前仅允许处理普通文件，避免把目录或符号链接静默迁移走。
        if (attributes.isPresent() && !attributes.get().isRegularFile()) {
            throw new IOException("localfs path must be a regular file: " + sourcePath);
        } else {
            // 缺失路径或普通文件都允许继续后续备份流程。
        }
    }

    /**
     * 创建用于备份的同目录唯一路径。
     *
     * @param sourcePath 原始路径
     * @return 备份路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Path createBackupPath(Path sourcePath) {
        String fileName = sourcePath.getFileName().toString();
        return sourcePath.resolveSibling(fileName + TEMP_FILE_SUFFIX + "." + System.nanoTime() + ".bak");
    }

    /**
     * 在写入失败后回滚已落盘对象。
     *
     * @param targetPath 内容文件路径
     * @param metadataPath 元数据文件路径
     * @param backup 旧对象备份
     * @param originalError 原始异常
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void rollbackFailedWrite(
        Path targetPath,
        Path metadataPath,
        ExistingObjectBackup backup,
        IOException originalError
    ) {
        deleteRegularFileIfExists(targetPath, originalError);
        deleteRegularFileIfExists(metadataPath, originalError);
        restoreBackupPath(backup.contentBackupPath(), targetPath, originalError);
        restoreBackupPath(backup.metadataBackupPath(), metadataPath, originalError);
    }

    /**
     * 清理成功提交后不再需要的备份文件。
     *
     * @param backup 旧对象备份
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void cleanupBackup(ExistingObjectBackup backup) {
        // 备份已无用途时直接删除，避免磁盘上残留历史临时文件。
        backup.contentBackupPath().ifPresent(this::deleteBackupQuietly);
        backup.metadataBackupPath().ifPresent(this::deleteBackupQuietly);
    }

    /**
     * 恢复备份路径到原始位置。
     *
     * @param backupPath 备份路径
     * @param targetPath 原始路径
     * @param originalError 原始异常
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void restoreBackupPath(Optional<Path> backupPath, Path targetPath, IOException originalError) {
        if (backupPath.isPresent()) {
            try {
                Files.move(backupPath.get(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException restoreError) {
                originalError.addSuppressed(restoreError);
            }
        } else {
            // 没有历史文件需要恢复时保持空分支显式。
        }
    }

    /**
     * 删除指定路径并将失败信息附加到原始异常。
     *
     * @param path 需要删除的路径
     * @param originalError 原始异常
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void deleteRegularFileIfExists(Path path, IOException originalError) {
        try {
            deleteRegularFileIfExists(path);
        } catch (IOException cleanupError) {
            originalError.addSuppressed(cleanupError);
        }
    }

    /**
     * 删除成功提交后残留的备份路径。
     *
     * @param backupPath 备份路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void deleteBackupQuietly(Path backupPath) {
        try {
            Files.deleteIfExists(backupPath);
        } catch (IOException error) {
            // 成功路径上的备份清理失败不影响主流程，保持静默避免污染调用方。
        }
    }

    /**
     * 旁路元数据读取结果。
     *
     * @param contentType 内容类型
     * @param etag 内容摘要
     * @param metadata 元数据集合
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private record StoredObjectMetadata(String contentType, String etag, Map<String, String> metadata) {
    }

    /**
     * 对象内容落盘结果。
     *
     * @param contentLength 实际落盘长度
     * @param etag 内容摘要
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private record StoredContent(long contentLength, String etag) {
    }

    /**
     * 允许抛出 IOException 的返回值操作。
     *
     * @param <T> 返回值类型
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @FunctionalInterface
    private interface StorageIoSupplier<T> {

        /**
         * 执行受保护操作。
         *
         * @return 操作结果
         * @throws IOException 操作失败时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        T get() throws IOException;
    }

    /**
     * 允许抛出 IOException 的无返回值操作。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @FunctionalInterface
    private interface StorageIoRunnable {

        /**
         * 执行受保护操作。
         *
         * @throws IOException 操作失败时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        void run() throws IOException;
    }

    /**
     * 覆盖写入时保存旧对象内容与元数据的备份信息。
     *
     * @param contentBackupPath 旧内容备份路径
     * @param metadataBackupPath 旧元数据备份路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private record ExistingObjectBackup(Optional<Path> contentBackupPath, Optional<Path> metadataBackupPath) {

        /**
         * 构建空备份信息。
         *
         * @return 空备份
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private static ExistingObjectBackup empty() {
            return new ExistingObjectBackup(Optional.empty(), Optional.empty());
        }
    }
}
