package com.example.appbctn.model;

public class ChatMessage {
    public static final int TYPE_AI = 0;
    public static final int TYPE_USER = 1;

    private String text;
    private String time;
    private int type;

    public ChatMessage(String text, String time, int type) {
        this.text = text;
        this.time = time;
        this.type = type;
    }

    public String getText() { return text; }
    public String getTime() { return time; }
    public int getType() { return type; }
}
