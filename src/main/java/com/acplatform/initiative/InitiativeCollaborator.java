package com.acplatform.initiative;

import com.acplatform.common.BaseEntity;
import com.acplatform.common.enums.AccessRole;
import com.acplatform.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * User collaborating on an initiative with EDITOR or VIEWER access.
 * Scope is the whole initiative (no per-day or per-activity granularity).
 */
@Entity
@Table(
    name = "initiative_collaborator",
    uniqueConstraints = @UniqueConstraint(
        name = "initiative_collaborator_uq",
        columnNames = {"initiative_id", "user_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiativeCollaborator extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "initiative_id", nullable = false)
    private Initiative initiative;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(name = "access_role", nullable = false, length = 16)
    private AccessRole accessRole;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_by")
    private AppUser invitedBy;

    @Column(name = "accepted_at")
    private OffsetDateTime acceptedAt;
}
