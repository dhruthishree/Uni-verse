package com.universe.models;

/**
 * Model class for a Chat Contact.
 */
public class ChatContact {
    private String name;
    private String lastMessage;

    public ChatContact(String name, String lastMessage) {
        this.name = name;
        this.lastMessage = lastMessage;
    }

    public String getName() { return name; }
    public String getLastMessage() { return lastMessage; }
}
