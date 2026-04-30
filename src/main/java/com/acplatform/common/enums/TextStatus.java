package com.acplatform.common.enums;

/**
 * Lifecycle of an AI-eligible text field. The DRAFT to APPROVED
 * transition is the trigger for promoting content to the RAG corpus.
 */
public enum TextStatus {
    DRAFT,
    APPROVED
}
