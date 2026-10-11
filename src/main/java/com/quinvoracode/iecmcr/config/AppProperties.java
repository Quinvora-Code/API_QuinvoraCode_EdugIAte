package com.quinvoracode.iecmcr.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String timezone,
        Seed seed,
        Institution institution,
        Cors cors,
        Jwt jwt,
        Security security,
        Storage storage,
        Attendance attendance,
        Pagination pagination
) {

    public record Seed(boolean demoData) {
    }

    public record Institution(String code, String name, String shortName) {
    }

    public record Cors(
            List<String> allowedOrigins,
            List<String> allowedMethods,
            List<String> allowedHeaders,
            List<String> exposedHeaders,
            boolean allowCredentials,
            long maxAge
    ) {
    }

    public record Jwt(
            String issuer,
            String secret,
            long accessTokenMinutes,
            long refreshTokenDays,
            long clockSkewSeconds
    ) {
    }

    public record Security(
            String defaultPassword,
            int maxFailedAttempts,
            int lockDurationMinutes,
            @DefaultValue("10") int bcryptStrength
    ) {
    }

    public record Storage(
            String provider,
            String root,
            long maxFileSizeMb,
            List<String> allowedExtensions,
            List<String> allowedImageExtensions,
            long maxImageSizeMb,
            R2 r2
    ) {

        public long maxFileSizeBytes() {
            return maxFileSizeMb * 1024L * 1024L;
        }

        public long maxImageSizeBytes() {
            return maxImageSizeMb * 1024L * 1024L;
        }

        public record R2(String accountId, String accessKeyId, String secretAccessKey, String bucket) {

            public String endpoint() {
                return "https://" + accountId + ".r2.cloudflarestorage.com";
            }
        }
    }

    public record Attendance(int defaultGraceMinutes, int defaultEditWindowMinutes, int defaultPostWindowEdits) {
    }

    public record Pagination(int defaultPageSize, int maxPageSize) {
    }
}
