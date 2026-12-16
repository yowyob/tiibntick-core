package com.yowyob.tiibntick.core.chat.application.service;

import java.time.Duration;
import java.util.List;

/** Limits of the chat ({@code tnt.chat.*}); every value has a sane default. */
public class ChatProperties {

    private int maxAttachments = 5;
    private long maxAttachmentBytes = 25L * 1024 * 1024;
    private List<String> allowedMimePrefixes = List.of("image/", "audio/", "video/", "application/pdf", "text/plain");
    private Duration editWindow = Duration.ofMinutes(15);
    private int maxMessagesPerMinute = 30;
    private int maxEmojiLength = 16;
    private int maxPageSize = 200;
    private int defaultPageSize = 50;

    public int getMaxAttachments() { return maxAttachments; }
    public void setMaxAttachments(int v) { this.maxAttachments = v; }
    public long getMaxAttachmentBytes() { return maxAttachmentBytes; }
    public void setMaxAttachmentBytes(long v) { this.maxAttachmentBytes = v; }
    public List<String> getAllowedMimePrefixes() { return allowedMimePrefixes; }
    public void setAllowedMimePrefixes(List<String> v) { this.allowedMimePrefixes = List.copyOf(v); }
    public Duration getEditWindow() { return editWindow; }
    public void setEditWindow(Duration v) { this.editWindow = v; }
    public int getMaxMessagesPerMinute() { return maxMessagesPerMinute; }
    public void setMaxMessagesPerMinute(int v) { this.maxMessagesPerMinute = v; }
    public int getMaxEmojiLength() { return maxEmojiLength; }
    public void setMaxEmojiLength(int v) { this.maxEmojiLength = v; }
    public int getMaxPageSize() { return maxPageSize; }
    public void setMaxPageSize(int v) { this.maxPageSize = v; }
    public int getDefaultPageSize() { return defaultPageSize; }
    public void setDefaultPageSize(int v) { this.defaultPageSize = v; }
}
