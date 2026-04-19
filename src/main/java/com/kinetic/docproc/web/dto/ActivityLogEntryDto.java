package com.kinetic.docproc.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ActivityLogEntryDto {

    @JsonProperty("created_at")
    private String createdAt;

    private String level;

    private String message;

    public ActivityLogEntryDto() {}

    public ActivityLogEntryDto(String createdAt, String level, String message) {
        this.createdAt = createdAt;
        this.level = level;
        this.message = message;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
