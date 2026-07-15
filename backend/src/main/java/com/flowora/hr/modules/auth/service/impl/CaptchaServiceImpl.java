package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.service.CaptchaService;
import com.flowora.hr.modules.auth.vo.CaptchaVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class CaptchaServiceImpl implements CaptchaService {
    private static final String KEY_PREFIX = "auth:captcha:";
    private static final String CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 4;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final long ttlSeconds;

    public CaptchaServiceImpl(StringRedisTemplate redisTemplate,
                              @Value("${auth.captcha.ttl-seconds}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.ttlSeconds = ttlSeconds;
    }

    @Override
    public CaptchaVO generate() {
        String key = UUID.randomUUID().toString();
        String code = randomCode();
        redisTemplate.opsForValue().set(KEY_PREFIX + key, code, Duration.ofSeconds(ttlSeconds));
        return new CaptchaVO(key, renderImage(code), ttlSeconds);
    }

    @Override
    public void validateAndConsume(String captchaKey, String captchaCode) {
        String stored = redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + captchaKey);
        String supplied = captchaCode == null ? "" : captchaCode.trim().toUpperCase(Locale.ROOT);
        if (stored == null || !stored.equals(supplied)) {
            throw new BusinessException(AuthErrorCode.CAPTCHA_INVALID, "验证码错误或已过期", HttpStatus.BAD_REQUEST);
        }
    }

    private String randomCode() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            builder.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        return builder.toString();
    }

    private String renderImage(String code) {
        BufferedImage image = new BufferedImage(132, 44, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(244, 247, 252));
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            for (int i = 0; i < 6; i++) {
                graphics.setColor(new Color(120, 135, 180, 90));
                graphics.drawLine(RANDOM.nextInt(image.getWidth()), RANDOM.nextInt(image.getHeight()),
                        RANDOM.nextInt(image.getWidth()), RANDOM.nextInt(image.getHeight()));
            }
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
            graphics.setColor(new Color(48, 65, 110));
            graphics.drawString(code, 24, 32);
        } finally {
            graphics.dispose();
        }

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException exception) {
            throw new IllegalStateException("验证码图片生成失败", exception);
        }
    }
}
