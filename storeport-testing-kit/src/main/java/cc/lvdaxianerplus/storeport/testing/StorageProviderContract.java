package cc.lvdaxianerplus.storeport.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * provider 共享契约测试基类。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public abstract class StorageProviderContract {

    private static final String TEXT_PLAIN = "text/plain";
    private static final String CONTENT_HELLO = "hello";
    private static final String CONTENT_FIRST = "first";
    private static final String CONTENT_SECOND = "second";
    private static final String CONTRACT_VALUE = "contract";

    /**
     * 获取测试上下文。
     *
     * @return 契约测试上下文
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    protected abstract StorageProviderContractContext context();

    /**
     * 验证对象可上传后再下载。
     *
     * @throws Exception 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldUploadAndDownloadObject() throws Exception {
        StorageProviderContractContext checkedContext = context();
        String objectKey = buildObjectKey(checkedContext, "upload-download.txt");

        putTextObject(checkedContext, objectKey, CONTENT_HELLO, Map.of("case", CONTRACT_VALUE), true);

        try (StoredObject object = provider(checkedContext).get(validProfile(checkedContext), new GetObjectRequest(objectKey))) {
            assertEquals(CONTENT_HELLO, new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals(TEXT_PLAIN, object.contentType());
            assertEquals(CONTRACT_VALUE, object.metadata().get("case"));
        }
    }

    /**
     * 验证对象上传后可以获取元数据并判断存在。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldStatUploadedObject() {
        StorageProviderContractContext checkedContext = context();
        String objectKey = buildObjectKey(checkedContext, "stat.txt");

        putTextObject(checkedContext, objectKey, CONTENT_HELLO, Map.of("source", CONTRACT_VALUE), true);

        ObjectMetadata metadata = provider(checkedContext).stat(validProfile(checkedContext), new StatObjectRequest(objectKey));
        assertEquals(contentLength(CONTENT_HELLO), metadata.contentLength());
        assertEquals(TEXT_PLAIN, metadata.contentType());
        assertEquals(CONTRACT_VALUE, metadata.metadata().get("source"));
        assertTrue(provider(checkedContext).exists(validProfile(checkedContext), new ExistsObjectRequest(objectKey)));
    }

    /**
     * 验证非法 profile 会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldRejectInvalidProfile() {
        StorageProviderContractContext checkedContext = context();
        assertThrows(StorageInvalidConfigException.class, () ->
            provider(checkedContext).exists(invalidProfile(checkedContext), new ExistsObjectRequest(buildObjectKey(checkedContext, "bad.txt")))
        );
    }

    /**
     * 验证显式 profile 校验可接受有效配置。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldValidateValidProfile() {
        StorageProviderContractContext checkedContext = context();
        provider(checkedContext).validateProfile(validProfile(checkedContext));
    }

    /**
     * 验证显式 profile 校验会拒绝非法配置。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectInvalidProfileDuringValidation() {
        StorageProviderContractContext checkedContext = context();

        assertThrows(StorageInvalidConfigException.class, () ->
            provider(checkedContext).validateProfile(invalidProfile(checkedContext))
        );
    }

    /**
     * 验证空 profile 会优先触发参数校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfile() {
        StorageProviderContractContext checkedContext = context();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            provider(checkedContext).exists(null, new ExistsObjectRequest(buildObjectKey(checkedContext, "null-profile.txt")))
        );

        assertEquals("profile must not be null", error.getMessage());
    }

    /**
     * 验证空请求会优先触发参数校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullRequest() {
        StorageProviderContractContext checkedContext = context();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            provider(checkedContext).exists(validProfile(checkedContext), null)
        );

        assertEquals("request must not be null", error.getMessage());
    }

    /**
     * 验证路径穿越会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldRejectIllegalPathTraversal() {
        StorageProviderContractContext checkedContext = context();
        assertThrows(StorageInvalidRequestException.class, () ->
            provider(checkedContext).get(validProfile(checkedContext), new GetObjectRequest("../escape.txt"))
        );
    }

    /**
     * 验证缺失对象会抛出不存在异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldRaiseNotFoundForMissingObject() {
        StorageProviderContractContext checkedContext = context();
        assertThrows(StorageNotFoundException.class, () ->
            provider(checkedContext).get(validProfile(checkedContext), new GetObjectRequest(buildObjectKey(checkedContext, "missing.txt")))
        );
    }

    /**
     * 验证禁止覆盖时会返回冲突异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectOverwriteWhenDisabled() {
        StorageProviderContractContext checkedContext = context();
        String objectKey = buildObjectKey(checkedContext, "overwrite.txt");

        putTextObject(checkedContext, objectKey, CONTENT_FIRST, Map.of(), true);

        assertThrows(StorageConflictException.class, () ->
            putTextObject(checkedContext, objectKey, CONTENT_SECOND, Map.of(), false)
        );
    }

    /**
     * 执行文本对象写入。
     *
     * @param context 契约测试上下文
     * @param objectKey 对象键
     * @param content 文本内容
     * @param metadata 元数据
     * @param overwrite 是否允许覆盖
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void putTextObject(
        StorageProviderContractContext context,
        String objectKey,
        String content,
        Map<String, String> metadata,
        boolean overwrite
    ) {
        provider(context).put(validProfile(context), createTextRequest(objectKey, content, metadata, overwrite));
    }

    /**
     * 构建文本写入请求。
     *
     * @param objectKey 对象键
     * @param content 文本内容
     * @param metadata 元数据
     * @param overwrite 是否允许覆盖
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private PutObjectRequest createTextRequest(
        String objectKey,
        String content,
        Map<String, String> metadata,
        boolean overwrite
    ) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream(bytes),
            bytes.length,
            TEXT_PLAIN,
            metadata,
            overwrite
        );
    }

    /**
     * 计算文本 UTF-8 字节长度。
     *
     * @param content 文本内容
     * @return 字节长度
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private long contentLength(String content) {
        return content.getBytes(StandardCharsets.UTF_8).length;
    }

    /**
     * 构建带前缀的对象键。
     *
     * @param context 契约测试上下文
     * @param suffix 对象键后缀
     * @return 完整对象键
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String buildObjectKey(StorageProviderContractContext context, String suffix) {
        return context.keyPrefix() + "/" + suffix;
    }

    /**
     * 获取被测 provider。
     *
     * @param context 契约测试上下文
     * @return 被测 provider
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProvider provider(StorageProviderContractContext context) {
        return context.provider();
    }

    /**
     * 获取有效 profile。
     *
     * @param context 契约测试上下文
     * @return 有效 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile validProfile(StorageProviderContractContext context) {
        return context.validProfile();
    }

    /**
     * 获取非法 profile。
     *
     * @param context 契约测试上下文
     * @return 非法 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile invalidProfile(StorageProviderContractContext context) {
        return context.invalidProfile();
    }
}
