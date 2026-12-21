package com.yowyob.tiibntick.core.gofreelancer.domain.model.maps;

/** One vector tile as MAAS sent it; {@code bytes} is empty when there is nothing at that place. */
public record MapTile(byte[] bytes, String contentType) {
}
