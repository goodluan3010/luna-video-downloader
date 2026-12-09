package vn.luna.download;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

final class FacebookShareLink {
    private static final String UNRESOLVED = "Không mở được link chia sẻ Facebook. Hãy thử link trực tiếp của Reel công khai.";
    private static final int MAX_HEAD_CHARS = 96 * 1024;
    private static final Pattern HEAD_TAG = Pattern.compile("<(?:link|meta)\\b[^>]*>", Pattern.CASE_INSENSITIVE);

    private static String metaAttribute(String tag, String name) {
        var match = Pattern.compile("\\s" + name + "\\s*=\\s*([\"'])(.*?)\\1", Pattern.CASE_INSENSITIVE)
                .matcher(tag);
        return match.find() ? match.group(2) : "";
    }

    static SourceLink resolve(SourceLink link) throws IOException {
        if (!link.platform().equals("Facebook")) return link;
        for (int redirects = 0; redirects < 5 && link.needsFacebookRedirect(); redirects++) {
            URI current = URI.create(link.url());
            SourceLink redirected = redirectTarget(current, "HEAD");
            if (redirected == null) redirected = redirectTarget(current, "GET");
            if (redirected == null) throw new IOException(UNRESOLVED);
            link = redirected;
        }
        if (link.needsFacebookRedirect()) throw new IOException(UNRESOLVED);
        String path = URI.create(link.url()).getPath();
        if (path.matches("/reel/[0-9]+/?")) {
            return new SourceLink("https://www.facebook.com" + path, "Facebook");
        }
        return link;
    }

    private static SourceLink redirectTarget(URI current, String method) throws IOException {
        HttpURLConnection request = (HttpURLConnection) current.toURL().openConnection();
        try {
            request.setInstanceFollowRedirects(false);
            request.setRequestMethod(method);
            request.setRequestProperty("User-Agent", "LunaDownload");
            request.setConnectTimeout(8000);
            request.setReadTimeout(8000);
            int status = request.getResponseCode();
            switch (status) {
                case 301, 302, 303, 307, 308:
                    return facebookTarget(current, request.getHeaderField("Location"));
                case HttpURLConnection.HTTP_OK:
                    if ("GET".equals(method)) return canonicalTarget(current, request);
                    return null;
                default:
                    return null;
            }
        } finally {
            request.disconnect();
        }
    }

    private static SourceLink canonicalTarget(URI current, HttpURLConnection request) throws IOException {
        StringBuilder html = new StringBuilder();
        try (var body = new InputStreamReader(request.getInputStream(), StandardCharsets.UTF_8)) {
            char[] chunk = new char[4096];
            while (html.length() < MAX_HEAD_CHARS) {
                int count = body.read(chunk, 0, Math.min(chunk.length, MAX_HEAD_CHARS - html.length()));
                if (count < 0) break;
                html.append(chunk, 0, count);
                if (html.indexOf("</head>") >= 0) break;
            }
        }
        return canonicalTarget(current, html);
    }

    static SourceLink canonicalTarget(URI current, CharSequence html) {
        var tags = HEAD_TAG.matcher(html);
        while (tags.find()) {
            String tag = tags.group();
            String url = "";
            if ("canonical".equalsIgnoreCase(metaAttribute(tag, "rel"))) {
                url = metaAttribute(tag, "href");
            } else if ("og:url".equalsIgnoreCase(metaAttribute(tag, "property"))) {
                url = metaAttribute(tag, "content");
            }
            SourceLink target = facebookTarget(current, url.replace("&amp;", "&"));
            if (target != null && !target.needsFacebookRedirect()) return target;
        }
        return null;
    }

    private static SourceLink facebookTarget(URI current, String location) {
        if (location == null || location.isEmpty()) return null;
        try {
            URI destination = current.resolve(location);
            if (!"https".equalsIgnoreCase(destination.getScheme())) return null;
            SourceLink target = SourceLink.parse(destination.toASCIIString());
            return target != null && target.platform().equals("Facebook") ? target : null;
        } catch (IllegalArgumentException invalidRedirect) {
            return null;
        }
    }
}
