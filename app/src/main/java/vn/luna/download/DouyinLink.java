package vn.luna.download;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;

final class DouyinLink {
    static SourceLink resolve(SourceLink source) throws IOException {
        if (!source.platform().equals("Douyin")) return source;
        URI uri = URI.create(source.url());
        for (int hops = 0; hops < 4 && "v.douyin.com".equalsIgnoreCase(uri.getHost()); hops++) {
            HttpURLConnection request = (HttpURLConnection) uri.toURL().openConnection();
            try {
                request.setInstanceFollowRedirects(false);
                request.setConnectTimeout(8000);
                request.setReadTimeout(8000);
                int status = request.getResponseCode();
                String location = request.getHeaderField("Location");
                if (status < 300 || status >= 400 || location == null) {
                    throw new DownloadIssue.Failure(DownloadIssue.DOUYIN_LINK);
                }
                try {
                    uri = uri.resolve(location);
                } catch (IllegalArgumentException invalidLocation) {
                    throw new DownloadIssue.Failure(DownloadIssue.DOUYIN_LINK);
                }
                SourceLink target = SourceLink.parse(uri.toASCIIString());
                if (!"https".equalsIgnoreCase(uri.getScheme()) || target == null || !target.platform().equals("Douyin")) {
                    throw new DownloadIssue.Failure(DownloadIssue.DOUYIN_LINK);
                }
            } finally {
                request.disconnect();
            }
        }
        if ("v.douyin.com".equalsIgnoreCase(uri.getHost())) throw new DownloadIssue.Failure(DownloadIssue.DOUYIN_LINK);
        String path = uri.getPath().replaceFirst("^/share/", "/");
        return new SourceLink("https://www.douyin.com" + path, source.platform());
    }
}
