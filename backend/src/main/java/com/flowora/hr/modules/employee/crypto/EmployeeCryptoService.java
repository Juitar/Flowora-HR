package com.flowora.hr.modules.employee.crypto;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class EmployeeCryptoService {
    private static final int IV_LENGTH = 16;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public EmployeeCryptoService(EmployeeCryptoProperties properties) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(properties.secretKey().getBytes(StandardCharsets.UTF_8));
            this.key = new SecretKeySpec(digest, "AES");
        } catch (Exception exception) {
            throw new BusinessException(EmployeeErrorCode.CRYPTO_FAILURE, "员工敏感数据密钥配置无效");
        }
    }

    public String encrypt(String plain) {
        if (plain == null || plain.isBlank()) return plain;
        try {
            byte[] iv = new byte[IV_LENGTH]; random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length); System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception exception) { throw new BusinessException(EmployeeErrorCode.CRYPTO_FAILURE, "员工敏感数据加密失败"); }
    }

    public String decrypt(String encoded) {
        if (encoded == null || encoded.isBlank()) return encoded;
        try {
            byte[] combined = Base64.getDecoder().decode(encoded);
            byte[] iv = java.util.Arrays.copyOfRange(combined, 0, IV_LENGTH);
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, key, new IvParameterSpec(iv));
            return new String(cipher.doFinal(java.util.Arrays.copyOfRange(combined, IV_LENGTH, combined.length)), StandardCharsets.UTF_8);
        } catch (Exception exception) { throw new BusinessException(EmployeeErrorCode.CRYPTO_FAILURE, "员工敏感数据解密失败"); }
    }
}
