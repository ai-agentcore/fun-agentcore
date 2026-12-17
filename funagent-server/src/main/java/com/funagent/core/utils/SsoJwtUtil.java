package com.funagent.core.utils;

import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import org.springframework.util.StringUtils;

/**
 * SSO IdP 返回的 JWT（id_token）验签与解析，使用 auth_config 中的 X.509 证书。
 */
public final class SsoJwtUtil {

    private SsoJwtUtil() {}

    /**
     * 从 PEM 格式的 X.509 证书字符串解析出 RSA 公钥。
     * 支持 "-----BEGIN CERTIFICATE-----" 或裸 Base64。
     */
    public static RSAPublicKey getRsaPublicKeyFromX509Pem(String x509Pem) throws Exception {
        if (!StringUtils.hasText(x509Pem)) {
            throw new IllegalArgumentException("X.509 certificate is empty");
        }
        String trimmed = x509Pem.trim();
        String base64;
        if (trimmed.contains("-----BEGIN CERTIFICATE-----")) {
            base64 = trimmed
                    .replace("-----BEGIN CERTIFICATE-----", "")
                    .replace("-----END CERTIFICATE-----", "")
                    .replaceAll("\\s+", "");
        } else {
            base64 = trimmed.replaceAll("\\s+", "");
        }
        byte[] der = Base64.getDecoder().decode(base64);
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        X509Certificate cert = (X509Certificate) cf.generateCertificate(new java.io.ByteArrayInputStream(der));
        return (RSAPublicKey) cert.getPublicKey();
    }

    /**
     * 校验 id_token 签名并返回声明。使用 IdP 的 RSA 公钥（来自 auth_config.x509_certificate）。
     */
    public static JWTClaimsSet verifyAndGetClaims(String idToken, String x509CertificatePem) throws Exception {
        RSAPublicKey publicKey = getRsaPublicKeyFromX509Pem(x509CertificatePem);
        SignedJWT signedJWT = SignedJWT.parse(idToken);
        if (!signedJWT.verify(new RSASSAVerifier(publicKey))) {
            throw new SecurityException("JWT signature verification failed");
        }
        return signedJWT.getJWTClaimsSet();
    }

    /**
     * 从 JWT 声明中取用户唯一标识：优先 sub，其次 email，再 preferred_username。
     */
    public static String getSubjectOrEmail(JWTClaimsSet claims) {
        if (claims == null) return null;
        String sub = claims.getSubject();
        if (StringUtils.hasText(sub)) return sub;
        Object email = claims.getClaim("email");
        if (email != null && StringUtils.hasText(email.toString())) return email.toString();
        Object preferred = claims.getClaim("preferred_username");
        if (preferred != null && StringUtils.hasText(preferred.toString())) return preferred.toString();
        return null;
    }

    /**
     * 从 JWT 声明中取邮箱（email 或 preferred_username 若含 @）。
     */
    public static String getEmail(JWTClaimsSet claims) {
        if (claims == null) return null;
        Object email = claims.getClaim("email");
        if (email != null && StringUtils.hasText(email.toString())) return email.toString().trim();
        Object preferred = claims.getClaim("preferred_username");
        if (preferred != null) {
            String s = preferred.toString().trim();
            if (s.contains("@")) return s;
        }
        return null;
    }

    /**
     * 从 JWT 声明（profile scope）中取 name 字段。
     */
    public static String getName(JWTClaimsSet claims) {
        if (claims == null) return null;
        Object name = claims.getClaim("name");
        if (name != null && StringUtils.hasText(name.toString())) {
            return name.toString().trim();
        }
        return null;
    }

    /**
     * 从 JWT 声明中取用户显示姓名。
     * 优先级：name → given_name + family_name → preferred_username。
     * 需要 IdP 在 id_token 中返回 profile 相关 claim（通常 scope 含 profile 时会有）。
     */
    public static String getDisplayName(JWTClaimsSet claims) {
        if (claims == null) return null;
        Object name = claims.getClaim("name");
        if (name != null && StringUtils.hasText(name.toString())) {
            return name.toString().trim();
        }
        Object given = claims.getClaim("given_name");
        Object family = claims.getClaim("family_name");
        if (given != null || family != null) {
            String g = given != null ? given.toString().trim() : "";
            String f = family != null ? family.toString().trim() : "";
            String combined = (g + " " + f).trim();
            if (StringUtils.hasText(combined)) return combined;
        }
        Object preferred = claims.getClaim("preferred_username");
        if (preferred != null && StringUtils.hasText(preferred.toString())) {
            return preferred.toString().trim();
        }
        return null;
    }

    /**
     * 从 JWT 声明中取用户组（列表）。
     * 常见 claim 名：groups、group、member_of、roles（部分 IdP 将组放在 roles 中）。
     * 值为字符串（空格/逗号分隔）或字符串数组。
     */
    public static List<String> getGroups(JWTClaimsSet claims) {
        if (claims == null) return Collections.emptyList();
        for (String claimName : new String[]{"groups", "group", "member_of", "roles"}) {
            Object obj = claims.getClaim(claimName);
            if (obj == null) continue;
            List<String> result = new ArrayList<>();
            if (obj instanceof String) {
                for (String part : ((String) obj).split("[,\\s]+")) {
                    if (StringUtils.hasText(part)) result.add(part.trim());
                }
            } else if (obj instanceof List) {
                for (Object item : (List<?>) obj) {
                    if (item != null && StringUtils.hasText(item.toString())) {
                        result.add(item.toString().trim());
                    }
                }
            }
            if (!result.isEmpty()) return result;
        }
        return Collections.emptyList();
    }

    /**
     * 从 JWT 声明中解析 scope。
     * IdP 可能将 scope 放在 id_token 的 "scope" claim 中，格式为：
     * - 字符串：空格分隔，如 "openid email profile"
     * - 数组：如 ["openid","email"]
     *
     * @param claims JWT 的 JWTClaimsSet，可为 null
     * @return scope 列表，无则返回空列表
     */
    public static List<String> getScope(JWTClaimsSet claims) {
        if (claims == null) {
            return Collections.emptyList();
        }
        Object scopeObj = claims.getClaim("scope");
        if (scopeObj == null) {
            return Collections.emptyList();
        }
        if (scopeObj instanceof String) {
            String s = ((String) scopeObj).trim();
            if (!StringUtils.hasText(s)) {
                return Collections.emptyList();
            }
            List<String> list = new ArrayList<>();
            for (String part : s.split("\\s+")) {
                if (StringUtils.hasText(part)) {
                    list.add(part.trim());
                }
            }
            return list;
        }
        if (scopeObj instanceof List) {
            List<String> list = new ArrayList<>();
            for (Object item : (List<?>) scopeObj) {
                if (item != null && StringUtils.hasText(item.toString())) {
                    list.add(item.toString().trim());
                }
            }
            return list;
        }
        return Collections.emptyList();
    }
}
