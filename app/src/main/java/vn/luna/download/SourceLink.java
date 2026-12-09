package vn.luna.download;

import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record SourceLink(String url, String platform) {
    private static final Pattern LINK = Pattern.compile("https://[^\\s<>\"\\u200B]+", Pattern.CASE_INSENSITIVE);
    private static final Set<String> YOUTUBE = Set.of("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be", "www.youtu.be");
    private static final Set<String> TIKTOK = Set.of("tiktok.com", "www.tiktok.com", "m.tiktok.com", "vm.tiktok.com", "vt.tiktok.com");
    private static final Set<String> FACEBOOK = Set.of("facebook.com", "www.facebook.com", "m.facebook.com", "fb.watch", "web.facebook.com", "fb.com", "www.fb.com");
    private static final Set<String> INSTAGRAM = Set.of("instagram.com", "www.instagram.com", "m.instagram.com");

    boolean needsFacebookRedirect() {
        if (!platform.equals("Facebook")) return false;
        URI uri = URI.create(url);
        return uri.getHost().equalsIgnoreCase("fb.watch")
                || uri.getPath().equals("/share") || uri.getPath().startsWith("/share/");
    }

    static SourceLink parse(CharSequence text) {
        if (text == null) return null;
        Matcher matches = LINK.matcher(text);
        while (matches.find()) {
            try {
                String candidate = matches.group().replaceFirst("[)\\]}.!,;]+$", "");
                if (candidate.length() > 4096) continue;
                URI uri = URI.create(candidate);
                if (uri.getHost() == null || uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443)) continue;
                String host = uri.getHost().toLowerCase(Locale.ROOT);
                String path = uri.getPath();
                String platform;
                if (YOUTUBE.contains(host)) {
                    boolean shortHost = host.endsWith("youtu.be");
                    if (shortHost ? !path.matches("/[A-Za-z0-9_-]{11}/?")
                            : !(path.equals("/watch") && uri.getRawQuery() != null && uri.getRawQuery().matches("(?:.*&)?v=[A-Za-z0-9_-]{11}(?:&.*)?")
                            || path.matches("/(?:shorts|live)/[A-Za-z0-9_-]{11}/?"))) continue;
                    platform = "YouTube";
                } else if (TIKTOK.contains(host)) {
                    if (!(host.startsWith("vm.") || host.startsWith("vt.") || path.matches("/(?:@[^/]+/video/\\d+|t/[A-Za-z0-9_-]+)/?"))) continue;
                    platform = "TikTok";
                } else if (FACEBOOK.contains(host)) {
                    if (!(host.equals("fb.watch") || path.matches("/(?:(?:[^/]+/)?(?:reel|reels|videos)|share|watch)(?:/.*)?"))) continue;
                    platform = "Facebook";
                } else if (INSTAGRAM.contains(host)) {
                    if (!path.matches("/(?:[^/]+/)?(?:reel|reels|p|tv)/[A-Za-z0-9_-]+/?")) continue;
                    platform = "Instagram";
                } else {
                    continue;
                }
                return new SourceLink(uri.toASCIIString(), platform);
            } catch (IllegalArgumentException ignored) {
                // A share message may contain other text or malformed links.
            }
        }
        return null;
    }
}
