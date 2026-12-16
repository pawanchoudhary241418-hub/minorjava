package com.udyamsetu.dto.support;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.udyamsetu.entity.SupportTicketActivityEntity;
import com.udyamsetu.entity.SupportTicketEntity;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SupportDtos {
    private SupportDtos() {}
    public record CreateRequest(@Size(min=3,max=160) String subject,
            @Pattern(regexp="account_login|business_recommendations|government_schemes|financial_planner|technical_problems|other") String category,
            @Size(min=10,max=5000) String description,
            @Pattern(regexp="low|medium|high") String priority) {}
    public record AdminUpdate(@Pattern(regexp="open|in_progress|waiting_for_user|resolved|closed") String status,
            @Pattern(regexp="low|medium|high") String priority,
            @Size(min=1,max=5000) String response) {
        @AssertTrue(message="Provide a status, priority, or support response")
        @JsonProperty(access=JsonProperty.Access.READ_ONLY)
        public boolean isValidUpdate() { return status!=null || priority!=null || (response!=null&&!response.isBlank()); }
    }
    public record Activity(UUID id,@JsonProperty("actor_type") String actorType,@JsonProperty("event_type") String eventType,
            String message,@JsonProperty("from_status") String fromStatus,@JsonProperty("to_status") String toStatus,
            @JsonProperty("from_priority") String fromPriority,@JsonProperty("to_priority") String toPriority,
            @JsonProperty("created_at") Instant createdAt) {
        public static Activity from(SupportTicketActivityEntity a) { return new Activity(a.getId(),a.getActorType(),a.getEventType(),
                a.getMessage(),a.getFromStatus(),a.getToStatus(),a.getFromPriority(),a.getToPriority(),a.getCreatedAt()); }
    }
    public record Ticket(UUID id,@JsonProperty("reference_number") String referenceNumber,String subject,String category,
            String description,String priority,String status,@JsonProperty("created_at") Instant createdAt,
            @JsonProperty("updated_at") Instant updatedAt,List<Activity> activities) {
        public static Ticket from(SupportTicketEntity t) { return new Ticket(t.getId(),t.getReferenceNumber(),t.getSubject(),
                t.getCategory(),t.getDescription(),t.getPriority(),t.getStatus(),t.getCreatedAt(),t.getUpdatedAt(),
                t.getActivities().stream().map(Activity::from).toList()); }
    }
    public record TicketPage(List<Ticket> items,long total,int limit,int offset) {}
    public record TicketListPage(List<Ticket> items,long total,int limit,int offset) {}
}
