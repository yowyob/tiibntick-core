package com.yowyob.tiibntick.core.marketback.application.port.in.command;

import jakarta.validation.constraints.Size;

/**
 * The client confirms he received the parcel (D-383). The photo is optional: a media id or an address of a picture
 * already stored (at most 500 characters).
 */
public record ConfirmReceptionCommand(@Size(max = 500) String photoRef) {}
