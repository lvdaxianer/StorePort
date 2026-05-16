package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageAccessDeniedException;
import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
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
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 本地文件系统 provider，将对象存储语义映射到本地目录和文件。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class LocalFileSystemStorageProvider implements StorageProvider {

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
        return "localfs";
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
        Path targetPath = paths.objectPath(profile, request.objectKey());
        Path metadataPath = paths.metadataPath(profile, request.objectKey());

        try {
            createParentDirectories(targetPath);
            createParentDirectories(metadataPath);
            checkOverwritePolicy(request, targetPath);
            copyContent(request, targetPath);
            writeMetadata(request, metadataPath);
            return new PutObjectResult(request.objectKey(), null, request.contentLength(), request.contentType());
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
        Path targetPath = paths.objectPath(profile, request.objectKey());
        Path metadataPath = paths.metadataPath(profile, request.objectKey());

        try {
            ensureObjectExists(targetPath, request.objectKey());
            StoredObjectMetadata metadata = readMetadata(metadataPath);
            return new StoredObject(
                request.objectKey(),
                Files.newInputStream(targetPath, StandardOpenOption.READ),
                Files.size(targetPath),
                metadata.contentType(),
                metadata.metadata()
            );
        } catch (NoSuchFileException error) {
            throw new StorageNotFoundException("object not found: " + request.objectKey(), error);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to read object: " + request.objectKey(), error);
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
        Path targetPath = paths.objectPath(profile, request.objectKey());
        Path metadataPath = paths.metadataPath(profile, request.objectKey());

        try {
            Files.deleteIfExists(targetPath);
            Files.deleteIfExists(metadataPath);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to delete object: " + request.objectKey(), error);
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
        Path targetPath = paths.objectPath(profile, request.objectKey());

        try {
            return Files.isRegularFile(targetPath);
        } catch (SecurityException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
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
        Path targetPath = paths.objectPath(profile, request.objectKey());
        Path metadataPath = paths.metadataPath(profile, request.objectKey());

        try {
            ensureObjectExists(targetPath, request.objectKey());
            FileTime lastModifiedTime = Files.getLastModifiedTime(targetPath);
            StoredObjectMetadata metadata = readMetadata(metadataPath);
            return new ObjectMetadata(
                request.objectKey(),
                Files.size(targetPath),
                metadata.contentType(),
                null,
                Instant.ofEpochMilli(lastModifiedTime.toMillis()),
                metadata.metadata()
            );
        } catch (NoSuchFileException error) {
            throw new StorageNotFoundException("object not found: " + request.objectKey(), error);
        } catch (AccessDeniedException error) {
            throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
        } catch (IOException error) {
            throw new StorageOperationException("failed to stat object: " + request.objectKey(), error);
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
     * 校验覆盖策略。
     *
     * @param request 写入请求
     * @param targetPath 目标路径
     * @throws IOException 文件状态检查失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void checkOverwritePolicy(PutObjectRequest request, Path targetPath) throws IOException {
        // 当调用方明确禁止覆盖且目标已存在时，直接返回冲突异常
        if (!request.overwrite() && Files.exists(targetPath)) {
            throw new StorageConflictException("object already exists: " + request.objectKey());
        } else {
            // 显式保留 else，说明当前请求允许写入
        }
    }

    /**
     * 复制输入流内容到目标路径。
     *
     * @param request 写入请求
     * @param targetPath 目标文件路径
     * @throws IOException 复制失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    private void copyContent(PutObjectRequest request, Path targetPath) throws IOException {
        // 使用替换策略完成写入，后续如需更细粒度覆盖语义再单独扩展
        Files.copy(request.content(), targetPath, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * 写入旁路元数据文件。
     *
     * @param request 写入请求
     * @param metadataPath 元数据文件路径
     * @throws IOException 写入失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void writeMetadata(PutObjectRequest request, Path metadataPath) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("contentType", request.contentType() == null ? "" : request.contentType());

        // 将业务元数据逐项持久化，保证后续 get/stat 可以完整恢复
        for (Map.Entry<String, String> entry : request.metadata().entrySet()) {
            properties.setProperty("metadata." + entry.getKey(), entry.getValue());
        }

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
     * 读取旁路元数据文件。
     *
     * @param metadataPath 元数据文件路径
     * @return 读取后的元数据结果
     * @throws IOException 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StoredObjectMetadata readMetadata(Path metadataPath) throws IOException {
        Properties properties = new Properties();
        Map<String, String> metadata = new LinkedHashMap<>();

        // 元数据文件存在时恢复显式 contentType 和自定义 metadata
        if (Files.exists(metadataPath)) {
            try (InputStream inputStream = Files.newInputStream(metadataPath, StandardOpenOption.READ)) {
                properties.load(inputStream);
            }

            for (String propertyName : properties.stringPropertyNames()) {
                // 只提取 metadata 前缀字段，避免污染保留属性
                if (propertyName.startsWith("metadata.")) {
                    metadata.put(propertyName.substring("metadata.".length()), properties.getProperty(propertyName));
                } else {
                    // 非 metadata 前缀字段交给专用属性读取
                }
            }
        } else {
            // 历史对象或无元数据文件场景返回空元数据，保持向后兼容
        }

        return new StoredObjectMetadata(normalize(properties.getProperty("contentType")), Map.copyOf(metadata));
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
        // 使用 readAttributes 读取真实文件属性，避免 Files.exists 将权限问题误判为不存在
        if (!Files.readAttributes(targetPath, java.nio.file.attribute.BasicFileAttributes.class).isRegularFile()) {
            throw new StorageNotFoundException("object not found: " + objectKey);
        } else {
            // 文件存在且类型正确，允许继续处理
        }
    }

    /**
     * 规范化可选文本字段。
     *
     * @param value 输入值
     * @return 空白值返回 null，其余原样返回
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String normalize(String value) {
        // 统一空白文本处理，避免返回空字符串污染上层语义
        if (value == null || value.isBlank()) {
            return null;
        } else {
            return value;
        }
    }

    /**
     * 旁路元数据读取结果。
     *
     * @param contentType 内容类型
     * @param metadata 元数据集合
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private record StoredObjectMetadata(String contentType, Map<String, String> metadata) {
    }
}
