package com.ngl.api.submission;

/**
 * A video link we accepted.
 *
 * @param platform  youtube, instagram, tiktok or facebook: the values allowed in entries.video_host
 * @param id        the video id, or for a short link the short code
 * @param shortLink true for vm.tiktok.com, vt.tiktok.com and fb.watch links, whose code is not the
 *                  video id; false for youtu.be, whose path holds the real video id
 */
public record VideoLink(String platform, String id, boolean shortLink) {
}
