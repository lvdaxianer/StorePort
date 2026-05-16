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

        try {
            createParentDirectories(targetPath);
            copyContent(request, targetPath);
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

        // 先检查文件存在性，确保缺失对象走统一异常语义
        if (!Files.exists(targetPath)) {
            throw new StorageNotFoundException("object not found: " + request.objectKey());
        } else {
            try {
                return new StoredObject(
                    request.objectKey(),
                    Files.newInputStream(targetPath, StandardOpenOption.READ),
                    Files.size(targetPath),
                    Files.probeContentType(targetPath),
                    Map.of()
                );
            } catch (AccessDeniedException error) {
                throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
            } catch (IOException error) {
                throw new StorageOperationException("failed to read object: " + request.objectKey(), error);
            }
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

        try {
            Files.deleteIfExists(targetPath);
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
        return Files.exists(paths.objectPath(profile, request.objectKey()));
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

        // 先检查文件存在性，确保 stat 行为和 get 行为保持一致
        if (!Files.exists(targetPath)) {
            throw new StorageNotFoundException("object not found: " + request.objectKey());
        } else {
            try {
                FileTime lastModifiedTime = Files.getLastModifiedTime(targetPath);
                return new ObjectMetadata(
                    request.objectKey(),
                    Files.size(targetPath),
                    Files.probeContentType(targetPath),
                    null,
                    Instant.ofEpochMilli(lastModifiedTime.toMillis()),
                    Map.of()
                );
            } catch (AccessDeniedException error) {
                throw new StorageAccessDeniedException("access denied for object: " + request.objectKey(), error);
            } catch (IOException error) {
                throw new StorageOperationException("failed to stat object: " + request.objectKey(), error);
            }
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
}
