package cc.lvdaxianerplus.storeport.support.basic;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.CredentialRef;
import cc.lvdaxianerplus.storeport.core.StorageCredentialProvider;
import cc.lvdaxianerplus.storeport.core.StorageCredentials;
import cc.lvdaxianerplus.storeport.core.exception.StorageCredentialException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 基于内存映射的凭证解析器。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
public final class MapBackedStorageCredentialProvider implements StorageCredentialProvider {

    private final Map<String, Map<String, StorageCredentials>> credentialsByType;

    /**
     * 创建基于映射的凭证解析器。
     *
     * @param credentialsByType 按 type 与 value 组织的凭证注册表
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public MapBackedStorageCredentialProvider(Map<String, Map<String, StorageCredentials>> credentialsByType) {
        this.credentialsByType = immutableMap(validateCredentialsByType(requireNonNull(credentialsByType, "credentialsByType")));
    }

    /**
     * 按凭证引用解析可用凭证。
     *
     * @param credentialRef 凭证引用
     * @return 已注册凭证
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    public StorageCredentials resolve(CredentialRef credentialRef) {
        CredentialRef checkedCredentialRef = requireNonNull(credentialRef, "credentialRef");
        String type = requireNonBlank(checkedCredentialRef.type(), "credentialRef.type");
        String value = requireNonBlank(checkedCredentialRef.value(), "credentialRef.value");
        Map<String, StorageCredentials> credentials = credentialsByType.get(type);

        // 未注册 type 或 value 时统一转换为领域异常，避免泄漏内部存储结构。
        if (credentials == null || credentials.get(value) == null) {
            throw new StorageCredentialException("credential not found: " + type + "/" + value);
        } else {
            return credentials.get(value);
        }
    }

    /**
     * 校验并复制凭证注册表。
     *
     * @param source 原始注册表
     * @return 校验后的注册表副本
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Map<String, Map<String, StorageCredentials>> validateCredentialsByType(
        Map<String, Map<String, StorageCredentials>> source
    ) {
        Map<String, Map<String, StorageCredentials>> validatedRegistry = new LinkedHashMap<>(source.size());

        for (Map.Entry<String, Map<String, StorageCredentials>> entry : source.entrySet()) {
            String type = requireNonBlank(entry.getKey(), "credentialType");
            Map<String, StorageCredentials> credentials = requireNonNull(entry.getValue(), "credentials");
            validatedRegistry.put(type, immutableMap(validateCredentials(credentials)));
        }

        return validatedRegistry;
    }

    /**
     * 校验单一类型下的凭证映射。
     *
     * @param source 同类型凭证映射
     * @return 校验后的映射副本
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Map<String, StorageCredentials> validateCredentials(Map<String, StorageCredentials> source) {
        Map<String, StorageCredentials> validatedCredentials = new LinkedHashMap<>(source.size());

        for (Map.Entry<String, StorageCredentials> entry : source.entrySet()) {
            String value = requireNonBlank(entry.getKey(), "credentialValue");
            StorageCredentials credential = requireNonNull(entry.getValue(), "credential");
            validatedCredentials.put(value, credential);
        }

        return validatedCredentials;
    }
}
