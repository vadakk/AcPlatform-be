package com.acplatform.common;

import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Visibility;

import java.util.Set;
import java.util.UUID;

/**
 * Immutable descriptor of a content record's permission-relevant fields.
 * Passed to {@link com.acplatform.user.PermissionService} to avoid coupling
 * the service to specific entity types (Meeting, Initiative share the same rules).
 *
 * @param creatorId       ID of the user who created the record
 * @param published       true when published_at IS NOT NULL
 * @param visibility      PUBBLICO or RISERVATO (details axis of the two-axis model)
 * @param level           organizational level of the record
 * @param parishId        non-null only when level = PARROCCHIALE
 * @param dioceseId       non-null only when level = DIOCESANO
 * @param regionId        non-null only when level = REGIONALE
 * @param collaboratorIds all collaborators regardless of access_role
 * @param editorIds       collaborators with access_role = EDITOR (subset of collaboratorIds)
 */
public record ContentRef(
        UUID creatorId,
        boolean published,
        Visibility visibility,
        Level level,
        UUID parishId,
        UUID dioceseId,
        UUID regionId,
        Set<UUID> collaboratorIds,
        Set<UUID> editorIds
) {}
