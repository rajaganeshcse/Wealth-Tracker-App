package com.example.data.entity;

import java.io.Serializable;

public class NotificationItem implements Serializable {
    private String title;
    private String description;
    private String type; // "critical", "warning", "tip", "status"
    private String iconEmoji;

    public NotificationItem(String title, String description, String type, String iconEmoji) {
        this.title = title;
        this.description = description;
        this.type = type;
        this.iconEmoji = iconEmoji;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getType() {
        return type;
    }

    public String getIconEmoji() {
        return iconEmoji;
    }
}
