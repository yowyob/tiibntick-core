package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import jakarta.validation.constraints.Size;

import java.util.List;

/** Notifications to mark read; none (or an empty list) means every unread one. */
public record MarkReadRequest(@Size(max = 200) List<String> ids) {
}
