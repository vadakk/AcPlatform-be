package com.acplatform.formative;

import com.acplatform.common.BaseEntity;
import com.acplatform.common.enums.ResourceKind;
import com.acplatform.common.enums.ResourceType;
import com.acplatform.file.StoredFile;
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

/**
 * Attachment or external source linked to a meeting.
 * `kind` separates teaching material (ATTACHMENT) from preparation
 * references (SOURCE); `type` discriminates between the FILE payload
 * (file_id set, url null) and the LINK payload (url set, file_id null).
 * The pairing is enforced by a CHECK constraint at the DB level.
 */
@Entity
@Table(name = "meeting_resource")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingResource extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meeting_id", nullable = false)
    private Meeting meeting;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 16)
    private ResourceKind kind;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    private ResourceType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id")
    private StoredFile file;

    @Column(name = "url", length = 2048)
    private String url;

    @Column(name = "title", length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;
}
