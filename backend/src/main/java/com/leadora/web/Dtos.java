package com.leadora.web;

import com.leadora.domain.FollowUp;
import com.leadora.domain.Lead;
import com.leadora.domain.LeadStatus;
import com.leadora.domain.BusinessVerificationStatus;
import com.leadora.domain.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Dtos {
    private Dtos() {}

    // ---- auth / users
    public record RegisterRequest(@NotBlank String organizationName, @NotBlank String name,
                                  @NotBlank @Email String email, @NotBlank @Size(min = 8) String password,
                                  @Size(min = 3, max = 3) String currency, @Size(max = 100) String timeZone) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record CreateUserRequest(@NotBlank String name, @NotBlank @Email String email,
                                    @NotBlank @Size(min = 8) String password, String role) {}
    public record UpdateUserRequest(@NotBlank String name, @NotBlank @Email String email, @NotBlank String role) {}
    public record UpdateOrganizationRequest(@NotBlank @Size(max = 200) String name) {}
    public record OrganizationDto(String name) {}
    public record UserPreferencesRequest(@NotBlank @Size(min = 3, max = 3) String currency,
                                         @NotBlank @Size(max = 100) String timeZone) {}
    public record PasswordResetRequest(@NotBlank @Email String email) {}
    public record PasswordResetConfirmRequest(@NotBlank String token, @NotBlank @Size(min = 8) String password) {}
    public record UserDto(UUID id, String name, String email, String role, String currency, String timeZone) {
        public static UserDto from(User u) {
            return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole().name(), u.getCurrency(), u.getTimeZone());
        }
    }
    public record AuthResponse(String token, UserDto user, String organizationName, boolean platformAdmin) {}
    public record PlatformAdminDto(String name, String email, String company, String role) {}

    // ---- leads
    public record LeadRequest(@NotBlank String name, String company, @Email String email, String phone,
                              String source, String sourceUrl,
                              Boolean emailOptIn, Boolean whatsappOptIn,
                              BigDecimal value, String notes, LeadStatus status) {}
    public record StatusRequest(@NotNull LeadStatus status) {}
    public record VerificationRequest(@NotNull BusinessVerificationStatus status, String notes) {}
    public record LeadDto(UUID id, String name, String company, String email, String phone, String source, String sourceUrl,
                          BusinessVerificationStatus verificationStatus, Instant verifiedAt, UUID verifiedBy,
                          String verificationNotes, boolean emailOptIn, Instant emailOptInAt,
                          boolean whatsappOptIn, Instant whatsappOptInAt,
                          LeadStatus status, BigDecimal value, String notes, Instant createdAt, Instant updatedAt) {
        public static LeadDto from(Lead l) {
            return new LeadDto(l.getId(), l.getName(), l.getCompany(), l.getEmail(), l.getPhone(), l.getSource(), l.getSourceUrl(),
                    l.getVerificationStatus(), l.getVerifiedAt(), l.getVerifiedBy(), l.getVerificationNotes(),
                    l.isEmailOptIn(), l.getEmailOptInAt(), l.isWhatsappOptIn(), l.getWhatsappOptInAt(),
                    l.getStatus(), l.getValue(), l.getNotes(), l.getCreatedAt(), l.getUpdatedAt());
        }
    }
    public record LeadScoreDto(int score, String category, List<String> factors, String explanation) {}
    public record PageDto<T>(List<T> items, long total, int page, int size) {}
    public record ImportResult(int imported, int skipped, List<String> errors) {}

    // ---- follow-ups
    public record FollowUpRequest(@NotNull UUID leadId, @NotBlank String title, @NotNull Instant dueAt) {}
    public record FollowUpDto(UUID id, UUID leadId, String leadName, String title, Instant dueAt,
                              boolean completed, Instant completedAt) {
        public static FollowUpDto from(FollowUp f, String leadName) {
            return new FollowUpDto(f.getId(), f.getLeadId(), leadName, f.getTitle(), f.getDueAt(),
                    f.isCompleted(), f.getCompletedAt());
        }
    }

    public record NotificationDto(UUID id, UUID followUpId, String title, Instant createdAt, Instant readAt) {
        public static NotificationDto from(com.leadora.domain.InAppNotification n) {
            return new NotificationDto(n.getId(), n.getFollowUpId(), n.getTitle(), n.getCreatedAt(), n.getReadAt());
        }
    }

    public record MessageRequest(@NotBlank String channel, @Size(max = 5000) @NotBlank String message,
                                 String templateName, String templateLanguage) {}
    public record MessageDto(UUID id, String channel, String status, String providerMessageId,
                             String errorCode, Instant createdAt) {
        public static MessageDto from(com.leadora.domain.OutboundMessage m) {
            return new MessageDto(m.getId(), m.getChannel(), m.getStatus(), m.getProviderMessageId(),
                    m.getErrorCode(), m.getCreatedAt());
        }
    }
    public record MessagingConfigDto(boolean emailConfigured, boolean whatsappConfigured) {}

    // ---- dashboard
    public record DashboardDto(long totalLeads, Map<String, Long> byStatus, double conversionRate,
                               long pendingFollowUps, long overdueFollowUps, long dueToday,
                               BigDecimal pipelineValue, BigDecimal convertedValue) {}
}
