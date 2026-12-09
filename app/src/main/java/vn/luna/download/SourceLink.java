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
    private static final Set<String> DOUYIN = Set.of("douyin.com", "www.douyin.com", "v.douyin.com", "m.douyin.com", "www.iesdouyin.com", "m.iesdouyin.com");
    private static final Set<String> X = Set.of("x.com", "www.x.com", "mobile.x.com", "twitter.com", "www.twitter.com", "mobile.twitter.com");
    private static final Set<String> DAILYMOTION = Set.of("dailymotion.com", "www.dailymotion.com", "m.dailymotion.com", "dai.ly");
    private static final Set<String> BILIBILI = Set.of("bilibili.com", "www.bilibili.com", "m.bilibili.com");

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
                } else if (DOUYIN.contains(host)) {
                    if (!path.matches(host.equals("v.douyin.com") ? "/[A-Za-z0-9_-]+/?" : "/(?:share/)?video/[0-9]+/?")) continue;
                    platform = "Douyin";
                } else if (X.contains(host)) {
                    if (!path.matches("/(?:(?:i/web|[A-Za-z0-9_]+)/status|statuses)/[0-9]+(?:/video/[0-9]+)?/?")) continue;
                    platform = "X";
                } else if (DAILYMOTION.contains(host)) {
                    if (!path.matches(host.equals("dai.ly") ? "/[A-Za-z0-9]+/?" : "/(?:embed/)?video/[A-Za-z0-9]+(?:_[^/]+)?/?")) continue;
                    platform = "Dailymotion";
                } else if (BILIBILI.contains(host)) {
                    if (!path.matches("/video/(?:BV[0-9A-Za-z]+|av[0-9]+)/?")) continue;
                    platform = "Bilibili";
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
