package com.acplatform.organization.anagrafica;

import com.acplatform.common.BaseEntity;
import com.acplatform.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * A user-submitted proposal to add, edit or remove a Region/Diocese/Parish
 * record. Pending proposals are reviewed by super-admins; on APPROVAL the
 * service layer applies the change (and, for CREATE proposals, may auto-grant
 * the proposer an AMMINISTRATORE role on the new entity).
 *
 * <p>{@code payload} is JSON. For CREATE/UPDATE it contains the proposed
 * field values; for DELETE it may carry a justification or be empty.
 * Mapped here as a String to keep the Hibernate side simple - parsing
 * happens at the service boundary.</p>
 */
@Entity
@Table(name = "entity_proposal")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EntityProposal extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposed_by", nullable = false)
    private AppUser proposedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 16)
    private ProposalEntityType entityType;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation", nullable = false, length = 16)
    private ProposalOperation operation;

    /** Null for CREATE; required for UPDATE/DELETE. */
    @Column(name = "target_id")
    private UUID targetId;

    /**
     * Proposed payload as JSON. Persisted as JSONB on the DB side via
     * {@code columnDefinition}; the application code handles
     * (de)serialisation.
     */
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private ProposalStatus status;

    @Column(name = "review_note", columnDefinition = "text")
    private String reviewNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private AppUser reviewedBy;

    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;
}
