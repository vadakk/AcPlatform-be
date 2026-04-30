package com.acplatform.organization;

import com.acplatform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

@Entity
@Table(
    name = "parish",
    uniqueConstraints = @UniqueConstraint(name = "parish_name_uq", columnNames = {"diocese_id", "name"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Parish extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "diocese_id", nullable = false)
    private Diocese diocese;

    @Column(name = "name", nullable = false, length = 192)
    private String name;

    @Column(name = "city", length = 128)
    private String city;

    @Column(name = "address", length = 256)
    private String address;
}
