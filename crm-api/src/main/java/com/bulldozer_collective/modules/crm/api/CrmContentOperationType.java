package com.bulldozer_collective.modules.crm.api;

/** What a {@link CrmContentOperation} does at its path, as in JSON Patch (RFC 6902). */
public enum CrmContentOperationType {
    /** Sets a key of an object, or inserts into an array at an index ({@code -}: at the end). */
    CRM_CONTENT_OPERATION_TYPE_ADD,
    /** Replaces the value at an existing path. */
    CRM_CONTENT_OPERATION_TYPE_REPLACE,
    /** Removes the value at an existing path. */
    CRM_CONTENT_OPERATION_TYPE_REMOVE
}
