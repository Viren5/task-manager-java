package com.taskflow.backend.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum NotificationType {
    TASK_ASSIGNED("task-assigned"),
    TASK_UPDATED("task-updated"),
    TASK_COMPLETED("task-completed"),
    TASK_COMMENT("task-comment"),
    TASK_DUE_SOON("task-due-soon"),
    TASK_DELETED("task-deleted");

    private final String value;

    NotificationType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static NotificationType fromValue(String value) {
        for (NotificationType type : values()) {
            if (type.value.equalsIgnoreCase(value)) return type;
        }
        throw new IllegalArgumentException("Unknown notification type: " + value);
    }
}
