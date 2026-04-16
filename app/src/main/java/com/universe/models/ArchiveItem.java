package com.universe.models;

/**
 * Model class for an Archive Item (Study Material).
 */
public class ArchiveItem {
    private String title;
    private String description;

    public ArchiveItem(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() { return title; }
    public String getDescription() { return description; }
}
