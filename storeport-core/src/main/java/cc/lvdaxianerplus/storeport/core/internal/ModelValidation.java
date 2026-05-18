package cc.lvdaxianerplus.storeport.core.internal;

import java.util.List;
import java.util.Map;

/**
 * 模型层共享校验工具，统一处理必填字段、可选文本和不可变集合复制。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
public final class ModelValidation {

    /**
     * 禁止实例化工具类。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private ModelValidation() {
        throw new IllegalStateException("ModelValidation must not be instantiated");
    }

    /**
     * 校验字符串字段不能为空白。
     *
     * @param value 字段值
     * @param fieldName 字段名
     * @return 校验通过后的原始值
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public static String requireNonBlank(String value, String fieldName) {
        // 统一拦截空白字符串，避免多个模型重复定义相同错误语义。
        if (isBlank(value)) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        } else {
            return value;
        }
    }

    /**
     * 校验对象字段不能为空。
     *
     * @param value 字段值
     * @param fieldName 字段名
     * @param <T> 字段类型
     * @return 校验通过后的原始值
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public static <T> T requireNonNull(T value, String fieldName) {
        // 统一空对象校验，避免调用方遗漏空引用防御。
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " must not be null");
        } else {
            return value;
        }
    }

    /**
     * 校验数值字段不能小于零。
     *
     * @param value 数值
     * @param fieldName 字段名
     * @return 校验通过后的原始值
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public static long requireNonNegative(long value, String fieldName) {
        // 统一数值边界语义，避免模型对象携带非法负数。
        if (value < 0L) {
            throw new IllegalArgumentException(fieldName + " must be greater than or equal to 0");
        } else {
            return value;
        }
    }

    /**
     * 校验数值字段必须大于零。
     *
     * @param value 数值
     * @param fieldName 字段名
     * @return 校验通过后的原始值
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public static int requirePositive(int value, String fieldName) {
        // 统一正整数边界语义，避免分页或 limit 参数出现 0/负数。
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0");
        } else {
            return value;
        }
    }

    /**
     * 规范化可选文本字段。
     *
     * @param value 输入值
     * @return 空白值返回 null，其余返回原值
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public static String normalizeOptionalText(String value) {
        // 统一把空白文本折叠为 null，减少上层分支差异。
        if (isBlank(value)) {
            return null;
        } else {
            return value;
        }
    }

    /**
     * 复制并冻结字符串属性映射。
     *
     * @param source 原始属性映射
     * @return 不可变映射；当原值为空时返回空映射
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public static Map<String, String> immutableStringMap(Map<String, String> source) {
        // 统一复制 Map，避免外部继续修改模型内部状态。
        return immutableMap(source);
    }

    /**
     * 复制并冻结任意类型映射。
     *
     * @param source 原始映射
     * @param <K> 键类型
     * @param <V> 值类型
     * @return 不可变映射；当原值为空时返回空映射
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public static <K, V> Map<K, V> immutableMap(Map<K, V> source) {
        // 统一复制通用 Map，便于其他模块复用同一套不可变语义。
        if (source == null) {
            return Map.of();
        } else {
            return Map.copyOf(source);
        }
    }

    /**
     * 复制并冻结列表。
     *
     * @param source 原始列表
     * @param <T> 元素类型
     * @return 不可变列表；当原值为空时返回空列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public static <T> List<T> immutableList(List<T> source) {
        // 统一复制 List，避免调用方在结果返回后继续篡改集合。
        if (source == null) {
            return List.of();
        } else {
            return List.copyOf(source);
        }
    }

    /**
     * 判断字符串是否为空或空白。
     *
     * @param value 输入字符串
     * @return 为空或空白返回 true，否则返回 false
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static boolean isBlank(String value) {
        // 将空值与空白判定集中封装，保证所有模型语义一致。
        if (value == null) {
            return true;
        } else {
            return value.isBlank();
        }
    }
}
