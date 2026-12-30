package com.sentinelx.dto;

import com.sentinelx.entity.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class InvestigationDtos {
    private InvestigationDtos() {
    }

    public record CreateInvestigationRequest(@NotBlank String alertReference, Priority priority, String assignee) {
    }

    public record AssignRequest(@NotBlank String assignee) {
    }

    public record NoteRequest(@NotBlank @Size(max = 2000) String note) {
    }

    public record PriorityRequest(@NotNull Priority priority) {
    }

    public record StatusRequest(@NotNull InvestigationStatus status, @Size(max = 1000) String comment) {
    }

    public record EventResponse(String type, String detail, String actor, Instant createdAt) {
    }

    public record InvestigationResponse(
            String reference, InvestigationStatus status, Priority priority, String assignee, String createdBy,
            Instant createdAt, Instant closedAt, String alertReference, String transactionReference,
            String accountNumber, int riskScore, List<InvestigationStatus> allowedTransitions,
            List<EventResponse> history) {
    }
}
