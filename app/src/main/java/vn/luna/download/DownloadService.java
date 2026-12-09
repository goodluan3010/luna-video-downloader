package vn.luna.download;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.media.MediaExtractor;
import android.net.Uri;
import android.os.Environment;
import android.os.IBinder;
import android.provider.MediaStore;
import android.util.Log;

import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class DownloadService extends Service {
    private static final String CHANNEL = "luna_transfers";
    private static final int NOTIFICATION_ID = 100;
    private static final int RESULT_ID = 101;
    static final String FOLDER = Environment.DIRECTORY_DOWNLOADS + "/Luna Download";
    private static volatile Progress state = new Progress(false, -1, "", 0);
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private boolean started;
    private DownloadQueue queue;
    private DownloadQueue.Item active;

    record Progress(boolean running, int percent, String platform, int messageId) {}
    private record Result(Uri file, String name, DownloadIssue issue) {}

    static Progress state() {
        return state;
    }

    private static void setState(Progress progress) {
        if (progress.equals(state)) return;
        state = progress;
        DownloadChanges.publish();
    }

    static boolean begin(Context context) {
        if (state.running() || !DownloadQueue.get(context).hasWaiting()) return false;
        setState(new Progress(true, -1, "", R.string.status_starting));
        try {
            Intent intent = new Intent(context, DownloadService.class);
            context.startForegroundService(intent);
            return true;
        } catch (RuntimeException error) {
            setState(new Progress(false, -1, "", R.string.status_start_failed));
            return false;
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (started) return START_NOT_STICKY;
        started = true;
        queue = DownloadQueue.get(this);
        NotificationManager notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                AppLanguage.localize(this).getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW));
        notifications.cancel(RESULT_ID);
        startForeground(NOTIFICATION_ID, notification(state, true));
        runNext();
        return START_NOT_STICKY;
    }

    private void runNext() {
        active = queue.takeNext();
        if (active == null) {
            finish();
            return;
        }
        DownloadQueue.Item item = active;
        update(new Progress(true, -1, item.link().platform(), R.string.status_reading));
        worker.execute(() -> {
            Result result = download(item);
            getMainExecutor().execute(() -> {
                if (active != item) return;
                queue.complete(item, result.file(), result.name(), result.issue());
                runNext();
            });
        });
    }

    private void update(Progress progress) {
        setState(progress);
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification(progress, true));
    }

    private Result download(DownloadQueue.Item item) {
        SourceLink link = item.link();
        File staging = null;
        try {
            SourceLink target = DouyinLink.resolve(FacebookShareLink.resolve(link));
            staging = Files.createTempDirectory(getCacheDir().toPath(), "luna-transfer-").toFile();
            YoutubeDL.getInstance().init(this);
            FFmpeg.getInstance().init(this);
            YoutubeDLRequest request = new YoutubeDLRequest(target.url());
            request.addOption("--ignore-config")
                    .addOption("--no-plugin-dirs")
                    .addOption("--no-playlist")
                    .addOption("--no-simulate")
                    .addOption("--abort-on-unavailable-fragments")
                    .addOption("--socket-timeout", 20)
                    .addOption("--retries", 2)
                    .addOption("--fragment-retries", 2)
                    .addOption("--newline")
                    .addOption("--match-filters", "!is_live")
                    .addOption("--use-extractors", "default,-generic")
                    .addOption("-f", "bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]")
                    .addOption("-S", "vcodec:h264,acodec:aac")
                    .addOption("--merge-output-format", "mp4")
                    .addOption("-o", new File(staging, "%(title).85B [%(id)s].%(ext)s").getAbsolutePath());
            AtomicInteger last = new AtomicInteger(-1);
            YoutubeDL.getInstance().execute(request, item.id(), (percent, eta, line) -> {
                if (percent >= 0 && Float.isFinite(percent)) {
                    int displayed = Math.min(99, (int) percent.floatValue());
                    if (last.getAndSet(displayed) != displayed) {
                        getMainExecutor().execute(() -> {
                            if (active == item) update(new Progress(true, displayed, link.platform(), R.string.status_downloading));
                        });
                    }
                }
                return kotlin.Unit.INSTANCE;
            });
            File[] outputs = staging.listFiles(file -> file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".mp4"));
            if (outputs == null || outputs.length != 1 || !hasVideo(outputs[0])) {
                throw new DownloadIssue.Failure(DownloadIssue.INCOMPLETE_MP4);
            }
            getMainExecutor().execute(() -> {
                if (active == item) update(new Progress(true, -1, link.platform(), R.string.status_saving));
            });
            Uri saved = publish(outputs[0]);
            return new Result(saved, outputs[0].getName(), DownloadIssue.NONE);
        } catch (Exception error) {
            Log.w("LunaDownload", "Transfer failed: " + error.getClass().getSimpleName());
            return new Result(null, "", friendly(error, link));
        } finally {
            if (staging != null) cleanStaging(staging);
        }
    }

    private static boolean hasVideo(File file) throws IOException {
        if (file.length() == 0) return false;
        MediaExtractor extractor = new MediaExtractor();
        try {
            extractor.setDataSource(file.getAbsolutePath());
            for (int index = 0; index < extractor.getTrackCount(); index++) {
                String type = extractor.getTrackFormat(index).getString("mime");
                if (type != null && type.startsWith("video/")) return true;
            }
            return false;
        } finally {
            extractor.release();
        }
    }

    private Uri publish(File file) throws IOException {
        ContentResolver resolver = getContentResolver();
        ContentValues details = new ContentValues();
        details.put(MediaStore.Downloads.DISPLAY_NAME, file.getName());
        details.put(MediaStore.Downloads.MIME_TYPE, "video/mp4");
        details.put(MediaStore.Downloads.RELATIVE_PATH, FOLDER);
        details.put(MediaStore.Downloads.IS_PENDING, 1);
        Uri uri = resolver.insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), details);
        if (uri == null) throw new DownloadIssue.Failure(DownloadIssue.CREATE_FILE);
        boolean published = false;
        try {
            try (OutputStream stream = resolver.openOutputStream(uri, "w")) {
                if (stream == null) throw new DownloadIssue.Failure(DownloadIssue.OPEN_DESTINATION);
                Files.copy(file.toPath(), stream);
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.Downloads.IS_PENDING, 0);
            if (resolver.update(uri, ready, null, null) != 1) throw new DownloadIssue.Failure(DownloadIssue.SAVE_FILE);
            published = true;
            return uri;
        } finally {
            if (!published) resolver.delete(uri, null, null);
        }
    }

    private static void cleanStaging(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) cleanStaging(child);
            }
        }
        if (!file.delete()) Log.d("LunaDownload", "Could not release temporary file");
    }

    private static DownloadIssue friendly(Exception error, SourceLink link) {
        if (error instanceof DownloadIssue.Failure known) return known.issue;
        String details = String.valueOf(error.getMessage()).toLowerCase(Locale.ROOT);
        if (link.platform().equals("Douyin") && (details.contains("fresh cookies") || details.contains("403"))) {
            return DownloadIssue.DOUYIN_ACCESS;
        }
        if (link.platform().equals("Instagram") && details.contains("empty media response")) return DownloadIssue.INSTAGRAM_EMPTY;
        if (details.contains("no space left") || details.contains("enospc")) return DownloadIssue.DISK_FULL;
        if (details.contains("403") || details.contains("429")) return DownloadIssue.RATE_LIMITED;
        if (details.contains("private") || details.contains("login") || details.contains("sign in")
                || details.contains("not available") || details.contains("unavailable video")) return DownloadIssue.ACCESS_RESTRICTED;
        if (details.contains("timeout") || details.contains("timed out") || details.contains("network")) return DownloadIssue.NETWORK;
        if (details.contains("requested format")) return DownloadIssue.FORMAT;
        if (details.contains("fragment")) return DownloadIssue.FRAGMENTS;
        return DownloadIssue.GENERAL;
    }

    private Notification notification(Progress progress, boolean ongoing) {
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent action = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(ongoing && !progress.platform().isEmpty() ? "Luna Download · " + progress.platform() : "Luna Download")
                .setContentText(progress.messageId() == 0 ? "" : AppLanguage.localize(this).getString(progress.messageId()))
                .setContentIntent(action)
                .setOnlyAlertOnce(true)
                .setOngoing(ongoing);
        if (ongoing) builder.setProgress(100, Math.max(0, progress.percent()), progress.percent() < 0);
        return builder.build();
    }

    private void finish() {
        stopForeground(STOP_FOREGROUND_REMOVE);
        Progress done = new Progress(false, -1, "", R.string.status_finished);
        getSystemService(NotificationManager.class).notify(RESULT_ID, notification(done, false));
        started = false;
        stopSelf();
        setState(new Progress(false, -1, "", 0));
    }

    @Override
    public void onTimeout(int startId, int fgsType) {
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (active != null) {
            DownloadQueue.Item interrupted = active;
            active = null;
            YoutubeDL.getInstance().destroyProcessById(interrupted.id());
            queue.requeue(interrupted);
            setState(new Progress(false, -1, "", R.string.status_paused));
        }
        worker.shutdownNow();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
