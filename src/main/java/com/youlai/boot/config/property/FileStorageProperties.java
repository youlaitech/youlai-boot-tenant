package com.youlai.boot.config.property;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 鏂囦欢瀛樺偍椤跺眰閰嶇疆锛氬瓨鍌ㄧ被鍨嬩笌涓婁紶闄愬埗銆? * <p>
 * minio / aliyun / local 瀛愭爲鐢卞悇鑷?{@code FileService} 瀹炵幇绫荤粦瀹氾紝
 * 姝ゅ浠呮壙杞?{@code type} 涓?{@code upload}銆? */
@Data
@Component
@ConfigurationProperties(prefix = "file-storage")
public class FileStorageProperties {

    /** 瀛樺偍绫诲瀷锛歮inio | aliyun | local */
    private String type;

    private Upload upload = new Upload();

    @Data
    public static class Upload {

        /** 鍗曟枃浠跺ぇ灏忎笂闄愶紝濡?50MB锛涘悓鏃朵綔涓?spring.servlet.multipart 鐨勪笂闄?*/
        private String maxFileSize;

        /** 鍏佽鐨勬枃浠舵墿灞曞悕鐧藉悕鍗曪紙缃┖琛ㄧず涓嶉檺鍒讹級 */
        private List<String> allowedExtensions;
    }

    /**
     * 鍏佽鎵╁睍鍚嶉泦鍚堬紙灏忓啓銆佷笉鍚偣锛夛紱绌洪泦鍚堣〃绀轰笉闄愬埗銆?     */
    public Set<String> getAllowedExtensions() {
        if (upload == null || upload.allowedExtensions == null) {
            return Collections.emptySet();
        }
        return upload.allowedExtensions.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.startsWith(".") ? s.substring(1) : s)
                .map(String::toLowerCase)
                .collect(Collectors.toUnmodifiableSet());
    }
}