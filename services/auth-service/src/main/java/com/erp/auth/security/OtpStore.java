// OtpStore: Redis-backed OTP codes with expiry, attempt counting and login rate limits.
package com.erp.auth.security;

import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.RateLimitException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class OtpStore {

    private static final String OTP_PREFIX = "erp:otp:";
    private static final String ATTEMPT_PREFIX = "erp:otp:att:";
    private static final String PHONE_RATE_PREFIX = "erp:rl:phone:";
    private static final String IP_RATE_PREFIX = "erp:rl:ip:";

    private final StringRedisTemplate redis;
    private final Duration ttl;
    private final int maxAttempts;
    private final int phoneRatePerHour;
    private final int ipRatePerHour;

    public OtpStore(StringRedisTemplate redis,
                    @Value("${erp.otp.ttl-seconds:120}") long ttlSeconds,
                    @Value("${erp.otp.max-attempts:5}") int maxAttempts,
                    @Value("${erp.otp.phone-rate-per-hour:5}") int phoneRatePerHour,
                    @Value("${erp.otp.ip-rate-per-hour:30}") int ipRatePerHour) {
        this.redis = redis;
        this.ttl = Duration.ofSeconds(ttlSeconds);
        this.maxAttempts = maxAttempts;
        this.phoneRatePerHour = phoneRatePerHour;
        this.ipRatePerHour = ipRatePerHour;
    }

    public void store(String phone, String code) {
        redis.opsForValue().set(OTP_PREFIX + phone, code, ttl);
        redis.delete(ATTEMPT_PREFIX + phone);
    }

    public void verify(String phone, String code) {
        String stored = redis.opsForValue().get(OTP_PREFIX + phone);
        if (stored == null) {
            throw new BadRequestException("no active OTP for this phone, request a new code");
        }
        if (!stored.equals(code)) {
            long attempts = incrementAttempts(phone);
            if (attempts >= maxAttempts) {
                redis.delete(OTP_PREFIX + phone);
                throw new BadRequestException("too many wrong attempts, request a new code");
            }
            throw new BadRequestException("invalid OTP code");
        }
        redis.delete(OTP_PREFIX + phone);
        redis.delete(ATTEMPT_PREFIX + phone);
    }

    public void checkLoginRate(String phone, String ip) {
        long phoneHits = incrementWithWindow(PHONE_RATE_PREFIX + phone);
        if (phoneHits > phoneRatePerHour) {
            throw new RateLimitException("too many OTP requests for this phone, try later");
        }
        long ipHits = incrementWithWindow(IP_RATE_PREFIX + ip);
        if (ipHits > ipRatePerHour) {
            throw new RateLimitException("too many OTP requests from this client, try later");
        }
    }

    private long incrementAttempts(String phone) {
        Long value = redis.opsForValue().increment(ATTEMPT_PREFIX + phone);
        redis.expire(ATTEMPT_PREFIX + phone, ttl);
        return value == null ? 0 : value;
    }

    private long incrementWithWindow(String key) {
        Long value = redis.opsForValue().increment(key);
        redis.expire(key, Duration.ofHours(1));
        return value == null ? 0 : value;
    }
}
