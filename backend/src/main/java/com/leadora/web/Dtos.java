package com.leadora.web;

import com.leadora.domain.FollowUp;
import com.leadora.domain.Lead;
import com.leadora.domain.LeadStatus;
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
                                  @NotBlank @Email String email, @NotBlank @Size(min = 8) String password) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record CreateUserRequest(@NotBlank String name, @NotBlank @Email String email,
                                    @NotBlank @Size(min = 8) String password, String role) {}
    public record UserDto(UUID id, String name, String email, String role) {
        public static UserDto from(User u) { return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole().name()); }
    }
    public record AuthResponse(String token, UserDto user, String organizationName) {}

    // ---- leads
    public record LeadRequest(@NotBlank String name, String company, @Email String email, String phone,
                              String source, BigDecimal value, String notes, LeadStatus status) {}
    public record StatusRequest(@NotNull LeadStatus status) {}
    public record LeadDto(UUID id, String name, String company, String email, String phone, String source,
                          LeadStatus status, BigDecimal value, String notes, Instant createdAt, Instant updatedAt) {
        public static LeadDto from(Lead l) {
            return new LeadDto(l.getId(), l.getName(), l.getCompany(), l.getEmail(), l.getPhone(), l.getSource(),
                    l.getStatus(), l.getValue(), l.getNotes(), l.getCreatedAt(), l.getUpdatedAt());
        }
    }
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

    // ---- dashboard
    public record DashboardDto(long totalLeads, Map<String, Long> byStatus, double conversionRate,
                               long pendingFollowUps, long overdueFollowUps, long dueToday,
                               BigDecimal pipelineValue, BigDecimal convertedValue) {}
}
