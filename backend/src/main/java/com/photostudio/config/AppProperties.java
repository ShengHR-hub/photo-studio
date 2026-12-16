package com.photostudio.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Upload upload = new Upload();
    private Booking booking = new Booking();

    @PostConstruct
    public void validate() {
        if (jwt.getSecret() == null || jwt.getSecret().length() < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret 未配置或短于 32 位。请先运行 scripts/setup-db.ps1 生成 backend/config/application-local.yml。");
        }
    }

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public Upload getUpload() {
        return upload;
    }

    public void setUpload(Upload upload) {
        this.upload = upload;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public static class Jwt {
        private String secret;
        private int expireHours = 12;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public int getExpireHours() {
            return expireHours;
        }

        public void setExpireHours(int expireHours) {
            this.expireHours = expireHours;
        }
    }

    public static class Upload {
        private String dir = "./uploads";
        private String allowedTypes = "jpg,jpeg,png,webp";

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }

        public String getAllowedTypes() {
            return allowedTypes;
        }

        public void setAllowedTypes(String allowedTypes) {
            this.allowedTypes = allowedTypes;
        }

        public List<String> allowedTypeList() {
            return Arrays.asList(allowedTypes.toLowerCase().split(","));
        }
    }

    public static class Booking {
        private String lockMode = "optimistic";
        private int bookableDays = 30;
        private int maxActiveOrders = 3;
        private int cancelLimitHours = 48;

        public String getLockMode() {
            return lockMode;
        }

        public void setLockMode(String lockMode) {
            this.lockMode = lockMode;
        }

        public int getBookableDays() {
            return bookableDays;
        }

        public void setBookableDays(int bookableDays) {
            this.bookableDays = bookableDays;
        }

        public int getMaxActiveOrders() {
            return maxActiveOrders;
        }

        public void setMaxActiveOrders(int maxActiveOrders) {
            this.maxActiveOrders = maxActiveOrders;
        }

        public int getCancelLimitHours() {
            return cancelLimitHours;
        }

        public void setCancelLimitHours(int cancelLimitHours) {
            this.cancelLimitHours = cancelLimitHours;
        }

        public boolean useForUpdate() {
            return "for-update".equalsIgnoreCase(lockMode);
        }
    }
}
