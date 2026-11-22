package com.campusbook.config;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private OpeningHours openingHours = new OpeningHours();
    private Booking booking = new Booking();
    private Upload upload = new Upload();
    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Admin admin = new Admin();

    public OpeningHours getOpeningHours() {
        return openingHours;
    }

    public void setOpeningHours(OpeningHours openingHours) {
        this.openingHours = openingHours;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public Upload getUpload() {
        return upload;
    }

    public void setUpload(Upload upload) {
        this.upload = upload;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }

    public Admin getAdmin() {
        return admin;
    }

    public void setAdmin(Admin admin) {
        this.admin = admin;
    }

    public static class OpeningHours {
        private List<DayOfWeek> days = List.of(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY
        );
        private LocalTime start = LocalTime.of(8, 0);
        private LocalTime end = LocalTime.of(20, 0);

        public List<DayOfWeek> getDays() {
            return days;
        }

        public void setDays(List<DayOfWeek> days) {
            this.days = days;
        }

        public LocalTime getStart() {
            return start;
        }

        public void setStart(LocalTime start) {
            this.start = start;
        }

        public LocalTime getEnd() {
            return end;
        }

        public void setEnd(LocalTime end) {
            this.end = end;
        }
    }

    public static class Booking {
        private int minDurationMinutes = 30;
        private int maxDurationMinutes = 240;
        private int maxDaysAhead = 30;
        private int maxActivePerUser = 3;
        private int cancelCutoffMinutes = 60;

        public int getMinDurationMinutes() {
            return minDurationMinutes;
        }

        public void setMinDurationMinutes(int minDurationMinutes) {
            this.minDurationMinutes = minDurationMinutes;
        }

        public int getMaxDurationMinutes() {
            return maxDurationMinutes;
        }

        public void setMaxDurationMinutes(int maxDurationMinutes) {
            this.maxDurationMinutes = maxDurationMinutes;
        }

        public int getMaxDaysAhead() {
            return maxDaysAhead;
        }

        public void setMaxDaysAhead(int maxDaysAhead) {
            this.maxDaysAhead = maxDaysAhead;
        }

        public int getMaxActivePerUser() {
            return maxActivePerUser;
        }

        public void setMaxActivePerUser(int maxActivePerUser) {
            this.maxActivePerUser = maxActivePerUser;
        }

        public int getCancelCutoffMinutes() {
            return cancelCutoffMinutes;
        }

        public void setCancelCutoffMinutes(int cancelCutoffMinutes) {
            this.cancelCutoffMinutes = cancelCutoffMinutes;
        }
    }

    public static class Upload {
        private String dir = "./uploads";
        private long maxSizeBytes = 2097152L;

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }

        public long getMaxSizeBytes() {
            return maxSizeBytes;
        }

        public void setMaxSizeBytes(long maxSizeBytes) {
            this.maxSizeBytes = maxSizeBytes;
        }
    }

    public static class Jwt {
        private String secret;
        private long expirationMinutes = 120;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpirationMinutes() {
            return expirationMinutes;
        }

        public void setExpirationMinutes(long expirationMinutes) {
            this.expirationMinutes = expirationMinutes;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:4200");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Admin {
        private String email;
        private String password;
        private String fullName = "CampusBook Admin";

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }
    }
}
