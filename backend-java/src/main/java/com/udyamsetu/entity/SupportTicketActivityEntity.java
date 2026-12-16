package com.udyamsetu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "support_ticket_activities")
public class SupportTicketActivityEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "activity_number", nullable = false)
    private Integer activityNumber;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, unique = true, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_sequence_number", nullable = false)
    private SupportTicketEntity ticket;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "actor_user_id", length = 36, columnDefinition = "CHAR(36)")
    private UUID actorUserId;

    @Column(name = "actor_type", nullable = false, length = 8)
    private String actorType;

    @Column(name = "event_type", nullable = false, length = 24)
    private String eventType;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "from_status", length = 24)
    private String fromStatus;

    @Column(name = "to_status", length = 24)
    private String toStatus;

    @Column(name = "from_priority", length = 10)
    private String fromPriority;

    @Column(name = "to_priority", length = 10)
    private String toPriority;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Integer getActivityNumber() { return activityNumber; }
    public void setActivityNumber(Integer activityNumber) { this.activityNumber = activityNumber; }
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public SupportTicketEntity getTicket() { return ticket; }
    public void setTicket(SupportTicketEntity ticket) { this.ticket = ticket; }
    public UUID getActorUserId() { return actorUserId; }
    public void setActorUserId(UUID actorUserId) { this.actorUserId = actorUserId; }
    public String getActorType() { return actorType; }
    public void setActorType(String actorType) { this.actorType = actorType; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getFromStatus() { return fromStatus; }
    public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }
    public String getToStatus() { return toStatus; }
    public void setToStatus(String toStatus) { this.toStatus = toStatus; }
    public String getFromPriority() { return fromPriority; }
    public void setFromPriority(String fromPriority) { this.fromPriority = fromPriority; }
    public String getToPriority() { return toPriority; }
    public void setToPriority(String toPriority) { this.toPriority = toPriority; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
