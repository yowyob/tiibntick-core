package com.yowyob.tiibntick.common.validation;

/**
 * The ceilings of the text a client may send (audit 2026-12-25, SEC-015). They are constants so that a DTO can write
 * {@code @Size(max = TntInputLimits.SHORT_TEXT)}; a value above its ceiling is a 400, not a database error (a value
 * longer than its column used to end as a "bad SQL grammar" 500) and not a blob in a text column.
 *
 * <p>The images that still arrive as base64 data URLs inside a JSON body ({@link #IMAGE_DATA_URL}) are bounded well
 * under the 10 MiB codec limit of the application.
 */
public final class TntInputLimits {

    /** A name, a code, a label, an identifier written by a person. */
    public static final int SHORT_TEXT = 255;
    /** An address line, a title, an e-mail address, a URL. */
    public static final int MEDIUM_TEXT = 1_000;
    /** A description, a comment, a message, a reason. */
    public static final int LONG_TEXT = 5_000;
    /** A document body written in the application (terms, policy text, a note with a lot of content). */
    public static final int DOCUMENT_TEXT = 50_000;
    /** An image sent inline as a base64 data URL (a profile photo, a signature, a proof photo): about 1.5 MiB of picture. */
    public static final int IMAGE_DATA_URL = 2_000_000;

    private TntInputLimits() {
    }
}
