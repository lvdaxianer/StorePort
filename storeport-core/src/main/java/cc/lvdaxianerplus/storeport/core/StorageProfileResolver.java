package cc.lvdaxianerplus.storeport.core;

/**
 * profile 解析器，负责根据 profileId 获取完整配置。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public interface StorageProfileResolver {

    /**
     * 解析 profile。
     *
     * @param profileId profile 标识，不能为空白
     * @return 解析得到的 profile
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StorageProfile resolve(String profileId);
}
