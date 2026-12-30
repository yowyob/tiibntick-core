package com.yowyob.tiibntick.core.linkback.domain.model;

/**
 * How much of a moving actor's position other people may see (D-241). Nobody is on the map by
 * default: the person turns sharing on, and chooses how precisely.
 */
public enum LocationSharing {
    /** Nobody but the person sees the position. */
    OFF,
    /** Others see the position rounded to a grid of a few hundred metres. */
    APPROXIMATE,
    /** Connected people see the exact position (a visitor still sees it rounded). */
    EXACT
}
