package com.universe.models;

import java.io.Serializable;

/**
 * Model class for a Discussion Post. Implements Serializable to pass via Intent.
 */
public class Post implements Serializable {
    private String title;
    private String description;
    private String author;

    public Post(String title, String description, String author) {
        this.title = title;
        this.description = description;
        this.author = author;
    }

    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getAuthor() { return author; }
}
