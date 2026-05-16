package cc.lvdaxianerplus.storeport.core;

/**
 * 凭证解析器，负责将凭证引用解析为可用凭证。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public interface StorageCredentialProvider {

    /**
     * 解析凭证。
     *
     * @param credentialRef 凭证引用，不能为空
     * @return 凭证结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StorageCredentials resolve(CredentialRef credentialRef);
}
