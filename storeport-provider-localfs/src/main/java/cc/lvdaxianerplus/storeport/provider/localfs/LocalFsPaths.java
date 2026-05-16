package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import java.nio.file.Path;

/**
 * 本地文件系统路径解析器，负责生成并校验 provider 使用的文件路径。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
final class LocalFsPaths {

    /**
     * 解析根目录。
     *
     * @param profile 存储 profile，不能为空
     * @return 规范化后的根目录路径
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    Path rootDirectory(StorageProfile profile) {
        String rootDir = profile.properties().get("rootDir");

        // 校验 rootDir 配置是否存在，避免 provider 落到未知位置
        if (rootDir == null || rootDir.isBlank()) {
            throw new StorageInvalidConfigException("localfs profile requires properties.rootDir");
        } else {
            return Path.of(rootDir).normalize();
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
        Path rootDirectory = rootDirectory(profile);
        Path bucketDirectory = rootDirectory.resolve(profile.bucket()).normalize();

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
        Path keyPath = Path.of(objectKey);
        Path bucketDirectory = bucketDirectory(profile);

        // 禁止绝对路径，避免请求直接访问主机任意路径
        if (keyPath.isAbsolute()) {
            throw new StorageInvalidRequestException("objectKey must not be an absolute path");
        } else {
            Path objectPath = bucketDirectory.resolve(keyPath).normalize();

            // 规范化后再次校验边界，防止通过 .. 穿越 bucket 目录
            if (!objectPath.startsWith(bucketDirectory)) {
                throw new StorageInvalidRequestException("objectKey must stay within bucket root");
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
        return Path.of(objectPath(profile, objectKey).toString() + ".storeport.meta");
    }
}
