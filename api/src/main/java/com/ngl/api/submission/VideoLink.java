package com.ngl.api.submission;

/**
 * A video link we accepted.
 *
 * @param host the platform's main host (youtube.com, instagram.com, tiktok.com, facebook.com), or
 *             for a short link the short-link host (vm.tiktok.com, vt.tiktok.com, fb.watch), in which
 *             case {@code id} is the short code, not the video id
 * @param id   the video id or short code
 */
public record VideoLink(String host, String id) {
}
