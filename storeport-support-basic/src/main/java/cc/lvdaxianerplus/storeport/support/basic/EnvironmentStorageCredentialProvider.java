package cc.lvdaxianerplus.storeport.support.basic;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.CredentialRef;
import cc.lvdaxianerplus.storeport.core.StorageCredentialProvider;
import cc.lvdaxianerplus.storeport.core.StorageCredentials;
import cc.lvdaxianerplus.storeport.core.exception.StorageCredentialException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 基于环境变量命名约定的凭证解析器。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
public final class EnvironmentStorageCredentialProvider implements StorageCredentialProvider {

    private static final String DEFAULT_PREFIX = "storeport";
    private static final String ACCESS_KEY_SUFFIX = "ACCESS_KEY";
    private static final String SECRET_KEY_SUFFIX = "SECRET_KEY";
    private static final String SESSION_TOKEN_SUFFIX = "SESSION_TOKEN";

    private final Map<String, String> environment;
    private final String prefix;

    /**
     * 使用默认前缀创建环境变量凭证解析器。
     *
     * @param environment 环境变量映射
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public EnvironmentStorageCredentialProvider(Map<String, String> environment) {
        this(environment, DEFAULT_PREFIX);
    }

    /**
     * 使用自定义前缀创建环境变量凭证解析器。
     *
     * @param environment 环境变量映射
     * @param prefix 环境变量前缀
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public EnvironmentStorageCredentialProvider(Map<String, String> environment, String prefix) {
        this.environment = immutableStringMap(requireNonNull(environment, "environment"));
        this.prefix = requireNonBlank(prefix, "prefix");
    }

    /**
     * 从环境变量中解析凭证。
     *
     * @param credentialRef 凭证引用
     * @return 已解析凭证
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    public StorageCredentials resolve(CredentialRef credentialRef) {
        CredentialRef checkedCredentialRef = requireNonNull(credentialRef, "credentialRef");
        String type = requireNonBlank(checkedCredentialRef.type(), "credentialRef.type");
        String value = requireNonBlank(checkedCredentialRef.value(), "credentialRef.value");
        String variablePrefix = buildVariablePrefix(type, value);
        Map<String, String> attributes = collectCredentialAttributes(variablePrefix);

        // 至少需要 accessKey 和 secretKey 才视为环境变量凭证可用。
        if (attributes.containsKey("accessKey") && attributes.containsKey("secretKey")) {
            return new StorageCredentials(attributes);
        } else {
            throw new StorageCredentialException("credential not found: " + type + "/" + value);
        }
    }

    /**
     * 构造环境变量前缀。
     *
     * @param type 凭证类型
     * @param value 凭证标识
     * @return 标准化后的变量前缀
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String buildVariablePrefix(String type, String value) {
        validateCredentialType(type);
        return new StringBuilder()
            .append(normalizeToken(prefix))
            .append('_')
            .append(normalizeToken(value))
            .toString();
    }

    /**
     * 校验当前凭证类型是否受支持。
     *
     * @param type 凭证类型
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void validateCredentialType(String type) {
        // 当前实现仅负责环境变量类型，避免把其他类型误路由到错误命名约定。
        if ("env".equals(type)) {
            // 环境变量类型合法，允许继续解析。
        } else {
            throw new StorageCredentialException("credential not found: " + type + "/unsupported");
        }
    }

    /**
     * 收集环境变量中的凭证属性。
     *
     * @param variablePrefix 标准化前缀
     * @return 解析出的凭证属性
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Map<String, String> collectCredentialAttributes(String variablePrefix) {
        Map<String, String> attributes = new LinkedHashMap<>(3);
        putIfPresent(attributes, "accessKey", variablePrefix + '_' + ACCESS_KEY_SUFFIX);
        putIfPresent(attributes, "secretKey", variablePrefix + '_' + SECRET_KEY_SUFFIX);
        putIfPresent(attributes, "sessionToken", variablePrefix + '_' + SESSION_TOKEN_SUFFIX);
        return attributes;
    }

    /**
     * 环境变量存在且非空白时写入凭证属性。
     *
     * @param attributes 凭证属性映射
     * @param attributeName 目标属性名
     * @param variableName 环境变量名
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void putIfPresent(Map<String, String> attributes, String attributeName, String variableName) {
        String variableValue = environment.get(variableName);

        if (variableValue != null && !variableValue.isBlank()) {
            attributes.put(attributeName, variableValue);
        } else {
            // 缺失或空白变量按未配置处理，等待最终必填项校验统一判定。
        }
    }

    /**
     * 将任意 token 规范化为环境变量片段。
     *
     * @param token 原始片段
     * @return 规范化后的大写片段
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String normalizeToken(String token) {
        StringBuilder builder = new StringBuilder(token.length());

        for (int index = 0; index < token.length(); index++) {
            char currentChar = token.charAt(index);

            if (Character.isLetterOrDigit(currentChar)) {
                builder.append(Character.toUpperCase(currentChar));
            } else {
                builder.append('_');
            }
        }

        return builder.toString().replaceAll("_+", "_").replaceAll("^_|_$", "").toUpperCase(Locale.ROOT);
    }
}
