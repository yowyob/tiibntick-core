package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import org.springframework.http.codec.multipart.FilePart;
import reactor.core.publisher.Mono;

/**
 * Outbound port for file storage operations.
 * Decouples the application layer from the filesystem/cloud storage.
 */
public interface FileStoragePort {

    /**
     * Prefixes of the identity documents (ID card, taxpayer card, commercial register, identity photo). They are kept
     * in a private zone and only handed out to their owner or to staff (audit 2026-12-25, F2); every other prefix is a
     * picture meant to be shown to the other party (profile photo, vehicle, relay point, parcel).
     */
    java.util.Set<String> PRIVATE_PREFIXES =
            java.util.Set.of("cni_recto", "cni_verso", "nui", "identite", "commercial_register");

    /** Public path under which a private file is served (authenticated route). */
    String PRIVATE_URL_BASE = "api/v1/gofp/files/private/";

    /** A stored file read back: its bytes and the content type deduced from its content, never from a client name. */
    record StoredFile(byte[] bytes, String contentType) { }

    /** A file of the public zone, by its generated name; empty when absent or not public. */
    default Mono<StoredFile> openPublic(String filename) {
        return Mono.error(new UnsupportedOperationException("openPublic not supported by " + getClass()));
    }

    /** A file of the private zone (or a legacy identity file still in the public folder), by its generated name. */
    default Mono<StoredFile> openPrivate(String filename) {
        return Mono.error(new UnsupportedOperationException("openPrivate not supported by " + getClass()));
    }

    /**
     * Saves a base64-encoded image and returns its path. A refused or unwritable image is an error (415 / 413 / 500),
     * never an empty path.
     *
     * @param base64Image the base64 encoded image
     * @param prefix      filename prefix
     * @return the relative path of the saved file
     */
    Mono<String> saveBase64Image(String base64Image, String prefix);

    /**
     * Saves a multipart file and returns its path. Only JPEG, PNG, WebP and PDF are accepted, recognised by their
     * content, within {@code tnt.gofp.upload.max-bytes}; the name is generated, the client's extension is ignored.
     *
     * @param filePart the multipart file
     * @param prefix   filename prefix
     * @return the relative path of the saved file
     */
    Mono<String> saveFilePart(FilePart filePart, String prefix);

    /**
     * Deletes a file by path.
     *
     * @param filePath the path of the file to delete
     * @return true if deleted, false otherwise
     */
    Mono<Boolean> deleteFile(String filePath);

    /**
     * Lot C-54 — saves already validated bytes under {@code prefix_<uuid>.<extension>} and returns
     * the relative path, or an empty string when the write fails (like the other methods).
     */
    default Mono<String> saveBytes(byte[] bytes, String prefix, String extension) {
        return Mono.error(new UnsupportedOperationException("saveBytes not supported by " + getClass()));
    }
}
