package cc.lvdaxianerplus.storeport.provider.localfs;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/**
 * 本地文件系统路径解析器，负责生成并校验 provider 使用的文件路径。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
final class LocalFsPaths {

    private static final String ROOT_DIR_PROPERTY = "rootDir";
    private static final String LOCK_SUFFIX = ".storeport.lock";
    private static final String METADATA_SUFFIX = ".storeport.meta";

    /**
     * 解析根目录。
     *
     * @param profile 存储 profile，不能为空
     * @return 规范化后的根目录路径
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    Path rootDirectory(StorageProfile profile) {
        String rootDir = requireProfile(profile).properties().get(ROOT_DIR_PROPERTY);

        // 校验 rootDir 配置是否存在，避免 provider 落到未知位置
        if (rootDir == null || rootDir.isBlank()) {
            throw new StorageInvalidConfigException("localfs profile requires properties." + ROOT_DIR_PROPERTY);
        } else {
            return parseRootDirectory(rootDir);
        }
    }

    /**
     * 解析 bucket 根目录。
     *
     * @param profile 存储 profile，不能为空
     * @return 规范化后的 bucket 目录
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    Path bucketDirectory(StorageProfile profile) {
        StorageProfile checkedProfile = requireProfile(profile);
        Path rootDirectory = rootDirectory(checkedProfile);
        Path bucketDirectory = rootDirectory.resolve(checkedProfile.bucket()).normalize();

        // 校验 bucket 目录仍在根目录下，避免配置导致路径越界
        if (!bucketDirectory.startsWith(rootDirectory)) {
            throw new StorageInvalidConfigException("bucket path must stay within rootDir");
        } else {
            return bucketDirectory;
        }
    }

    /**
     * 解析对象路径。
     *
     * @param profile 存储 profile，不能为空
     * @param objectKey 对象键，不能为空白
     * @return 规范化后的对象路径
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    Path objectPath(StorageProfile profile, String objectKey) {
        Path keyPath = parseObjectKey(requireObjectKey(objectKey));
        Path bucketDirectory = bucketDirectory(profile);

        // 禁止绝对路径，避免请求直接访问主机任意路径
        if (keyPath.isAbsolute()) {
            throw new StorageInvalidRequestException("objectKey must not be an absolute path");
        } else {
            Path objectPath = bucketDirectory.resolve(keyPath).normalize();

            // 规范化后再次校验边界，防止通过 .. 穿越 bucket 目录
            if (!objectPath.startsWith(bucketDirectory)) {
                throw new StorageInvalidRequestException("objectKey must stay within bucket root");
            } else if (objectPath.equals(bucketDirectory)) {
                throw new StorageInvalidRequestException("objectKey must resolve to a file within bucket root");
            } else {
                return objectPath;
            }
        }
    }

    /**
     * 解析对象元数据文件路径。
     *
     * @param profile 存储 profile，不能为空
     * @param objectKey 对象键，不能为空白
     * @return 元数据文件路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    Path metadataPath(StorageProfile profile, String objectKey) {
        Path objectPath = objectPath(profile, objectKey);
        return objectPath.resolveSibling(objectPath.getFileName().toString() + METADATA_SUFFIX);
    }

    /**
     * 解析对象锁文件路径。
     *
     * @param profile 存储 profile，不能为空
     * @param objectKey 对象键，不能为空白
     * @return 锁文件路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    Path lockPath(StorageProfile profile, String objectKey) {
        Path objectPath = objectPath(profile, objectKey);
        return objectPath.resolveSibling(objectPath.getFileName().toString() + LOCK_SUFFIX);
    }

    /**
     * 校验 profile 不能为空。
     *
     * @param profile 存储 profile
     * @return 原始 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile requireProfile(StorageProfile profile) {
        return requireNonNull(profile, "profile");
    }

    /**
     * 校验对象键不能为空。
     *
     * @param objectKey 对象键
     * @return 原始对象键
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String requireObjectKey(String objectKey) {
        return requireNonNull(objectKey, "objectKey");
    }

    /**
     * 解析 rootDir 配置为路径。
     *
     * @param rootDir 根目录配置
     * @return 规范化根目录路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Path parseRootDirectory(String rootDir) {
        try {
            return Path.of(rootDir).normalize();
        } catch (InvalidPathException error) {
            throw new StorageInvalidConfigException("localfs profile has invalid rootDir", error);
        }
    }

    /**
     * 解析对象键为路径片段。
     *
     * @param objectKey 对象键
     * @return 规范化前的键路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Path parseObjectKey(String objectKey) {
        try {
            return Path.of(objectKey);
        } catch (InvalidPathException error) {
            throw new StorageInvalidRequestException("objectKey contains invalid path characters", error);
        }
    }
}
