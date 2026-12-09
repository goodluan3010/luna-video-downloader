package vn.luna.download;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

final class GitHubUpdates {
    private static final String REPOSITORY = "goodluan3010/luna-video-downloader";
    private static final String API = "https://api.github.com/repos/" + REPOSITORY + "/releases?per_page=30";
    private static final String RELEASES = "https://github.com/" + REPOSITORY + "/releases";
    private static final int MAX_RESPONSE_CHARS = 1024 * 1024;
    private static final Pattern VERSION = Pattern.compile("v?([0-9]{1,9})\\.([0-9]{1,9})\\.([0-9]{1,9})");

    record Update(String version, String releaseUrl, String apkUrl) {}

    private record Version(int major, int minor, int patch) implements Comparable<Version> {
        static Version parse(String value) {
            var match = VERSION.matcher(value);
            if (!match.matches()) return null;
            return new Version(Integer.parseInt(match.group(1)), Integer.parseInt(match.group(2)),
                    Integer.parseInt(match.group(3)));
        }

        @Override
        public int compareTo(Version other) {
            int order = Integer.compare(major, other.major);
            if (order != 0) return order;
            order = Integer.compare(minor, other.minor);
            return order == 0 ? Integer.compare(patch, other.patch) : order;
        }
    }

    static Update check(String installed, boolean arm64) throws IOException, JSONException {
        HttpURLConnection connection = (HttpURLConnection) new URL(API).openConnection();
        try {
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "LunaDownload/" + installed);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("GitHub releases request failed");
            }
            try (var reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                StringBuilder response = new StringBuilder();
                char[] buffer = new char[4096];
                int count;
                while ((count = reader.read(buffer)) != -1) {
                    if (response.length() + count > MAX_RESPONSE_CHARS) throw new IOException("GitHub response too large");
                    response.append(buffer, 0, count);
                }
                return findUpdate(new JSONArray(response.toString()), installed, arm64);
            }
        } finally {
            connection.disconnect();
        }
    }

    static Update findUpdate(JSONArray releases, String installed, boolean arm64) {
        Version newest = Version.parse(installed);
        if (newest == null) throw new IllegalArgumentException("Invalid installed version");
        JSONObject candidate = null;
        String tag = "";
        for (int index = 0; index < releases.length(); index++) {
            JSONObject release = releases.optJSONObject(index);
            if (release == null || release.optBoolean("draft")) continue;
            String currentTag = release.optString("tag_name");
            Version version = Version.parse(currentTag);
            if (version != null && version.compareTo(newest) > 0) {
                newest = version;
                candidate = release;
                tag = currentTag;
            }
        }
        if (candidate == null) return null;
        String version = tag.startsWith("v") ? tag.substring(1) : tag;
        String apkPrefix = "Luna-Download-" + version;
        JSONArray assets = candidate.optJSONArray("assets");
        String apk = arm64 ? findApk(assets, tag, apkPrefix + "-arm64.apk") : null;
        if (apk == null) apk = findApk(assets, tag, apkPrefix + "-Android.apk");
        return new Update(version, RELEASES + "/tag/" + tag, apk);
    }

    private static String findApk(JSONArray assets, String tag, String name) {
        if (assets == null) return null;
        String expected = RELEASES + "/download/" + tag + "/" + name;
        for (int index = 0; index < assets.length(); index++) {
            JSONObject asset = assets.optJSONObject(index);
            if (asset != null && name.equals(asset.optString("name"))
                    && "uploaded".equals(asset.optString("state"))
                    && expected.equals(asset.optString("browser_download_url"))) return expected;
        }
        return null;
    }
}
