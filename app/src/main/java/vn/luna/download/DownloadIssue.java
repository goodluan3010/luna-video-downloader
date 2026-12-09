package vn.luna.download;

import java.io.IOException;

enum DownloadIssue {
    NONE(0, ""),
    INCOMPLETE_MP4(R.string.error_incomplete_mp4, "Không tìm thấy tệp MP4 hoàn chỉnh."),
    CREATE_FILE(R.string.error_create_file, "Android không tạo được tệp tải xuống."),
    OPEN_DESTINATION(R.string.error_open_destination, "Không mở được thư mục tải xuống."),
    SAVE_FILE(R.string.error_save_file, "Android không lưu được video."),
    FACEBOOK_SHARE(R.string.error_facebook_share, "Không mở được link chia sẻ Facebook. Hãy thử link trực tiếp của Reel công khai."),
    DOUYIN_LINK(R.string.error_douyin_link, ""),
    DOUYIN_ACCESS(R.string.error_douyin_access, ""),
    INSTAGRAM_EMPTY(R.string.error_instagram_empty, "Instagram chưa trả dữ liệu video. Hãy kiểm tra Reel có xem được khi chưa đăng nhập."),
    DISK_FULL(R.string.error_disk_full, "Điện thoại không còn đủ chỗ trống."),
    RATE_LIMITED(R.string.error_rate_limited, "Máy chủ tạm giới hạn lượt tải. Hãy thử lại sau."),
    ACCESS_RESTRICTED(R.string.error_access_restricted, "Video bị giới hạn hoặc yêu cầu đăng nhập."),
    NETWORK(R.string.error_network, "Kết nối bị gián đoạn. Hãy thử lại."),
    FORMAT(R.string.error_format, "Nguồn này hiện không cung cấp luồng MP4 phù hợp."),
    FRAGMENTS(R.string.error_fragments, "Máy chủ chưa gửi đủ phân đoạn để tạo video."),
    GENERAL(R.string.error_download_failed, "Không tải được video từ link này. Hãy thử link video công khai hoặc thử lại.");

    final int text;
    private final String legacyMessage;

    DownloadIssue(int text, String legacyMessage) {
        this.text = text;
        this.legacyMessage = legacyMessage;
    }

    static DownloadIssue fromSavedFailure(String code, String message) {
        for (DownloadIssue issue : values()) {
            if (issue != NONE && ((!code.isEmpty() && issue.name().equals(code))
                    || (code.isEmpty() && !message.isEmpty() && issue.legacyMessage.equals(message)))) return issue;
        }
        return GENERAL;
    }

    static final class Failure extends IOException {
        final DownloadIssue issue;

        Failure(DownloadIssue issue) {
            super(issue.name());
            this.issue = issue;
        }
    }
}
