package vn.luna.download;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String AUTHOR_FACEBOOK = "https://www.facebook.com/luan.minh.735/";
    private static final String FEEDBACK_URL = "https://github.com/goodluan3010/luna-video-downloader/issues";
    private static final String SUPPORT_ACCOUNT = "190004403669";
    private static final String SUPPORT_HOLDER = "HUYNH NGUYEN MINH LUAN";
    private static final String SUPPORT_PAYPAL = "khngoc92@gmail.com";
    private static final int BACKGROUND = Color.rgb(11, 23, 19);
    private static final int PANEL = Color.rgb(21, 40, 32);
    private static final int INK = Color.rgb(245, 252, 247);
    private static final int MUTED = Color.rgb(183, 207, 194);
    private static final int GREEN = Color.rgb(116, 236, 155);
    private static final int PICK_VIDEO = 1;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService updateWorker = Executors.newSingleThreadExecutor();
    private boolean checkingUpdates;
    private EditText link;
    private Button download;
    private Button paste;
    private TextView status;
    private ProgressBar progress;
    private LinearLayout queueRows;
    private TextView queueTitle;
    private DownloadQueue queue;
    private List<DownloadQueue.Item> displayedItems;
    private DownloadService.Progress displayed;
    private final Runnable renderTask = this::render;
    private final Runnable onDownloadChange = () -> {
        handler.removeCallbacks(renderTask);
        handler.post(renderTask);
    };

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AppLanguage.localize(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        queue = DownloadQueue.get(this);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets edges = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                view.setPadding(edges.left, edges.top, edges.right, edges.bottom);
            }
            return insets;
        });
        LinearLayout page = column();
        page.setPadding(dp(22), dp(28), dp(22), dp(24));
        page.setFocusableInTouchMode(true);
        scroll.addView(page);
        setContentView(scroll);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.luna_logo);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        header.addView(logo, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView title = label(getString(R.string.app_name), 20, INK);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
        titleParams.setMarginStart(dp(10));
        titleParams.setMarginEnd(dp(6));
        header.addView(title, titleParams);
        AppLanguage language = AppLanguage.current(this);
        Button languages = smallButton(language.badge + " ▾");
        languages.setContentDescription(getString(R.string.language_picker) + " · " + language.title);
        languages.setOnClickListener(this::showLanguageMenu);
        header.addView(languages, new LinearLayout.LayoutParams(-2, dp(44)));
        Button more = smallButton("⋮");
        more.setTextSize(24);
        more.setPadding(0, 0, 0, 0);
        more.setContentDescription(getString(R.string.more_options));
        more.setOnClickListener(this::showAppMenu);
        LinearLayout.LayoutParams moreParams = new LinearLayout.LayoutParams(dp(44), dp(44));
        moreParams.setMarginStart(dp(6));
        header.addView(more, moreParams);
        add(page, header, 0);

        LinearLayout card = column();
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(shape(PANEL, 18));
        add(page, card, 24);
        TextView field = label(getString(R.string.video_link), 15, INK);
        field.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        add(card, field, 0);
        link = new EditText(this);
        link.setId(View.generateViewId());
        field.setLabelFor(link.getId());
        link.setTextColor(INK);
        link.setHintTextColor(MUTED);
        link.setTextSize(15);
        link.setHint(R.string.link_hint);
        link.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        link.setSingleLine(true);
        link.setPadding(dp(12), dp(10), dp(12), dp(10));
        link.setBackground(shape(BACKGROUND, 10));
        add(card, link, 9);
        add(card, label(getString(R.string.supported_platforms), 12, MUTED), 8);

        LinearLayout actions = new LinearLayout(this);
        paste = button(getString(R.string.paste_link), false);
        paste.setPadding(dp(8), 0, dp(8), 0);
        Button addToQueue = button(getString(R.string.add_to_queue), true);
        actions.addView(paste, new LinearLayout.LayoutParams(0, dp(50), 1));
        LinearLayout.LayoutParams downloadParams = new LinearLayout.LayoutParams(0, dp(50), 2);
        downloadParams.setMarginStart(dp(10));
        actions.addView(addToQueue, downloadParams);
        add(card, actions, 12);

        LinearLayout queueCard = column();
        queueCard.setPadding(dp(16), dp(12), dp(16), dp(16));
        queueCard.setBackground(shape(PANEL, 18));
        add(page, queueCard, 14);
        LinearLayout queueHeader = new LinearLayout(this);
        queueHeader.setGravity(Gravity.CENTER_VERTICAL);
        queueTitle = label(getString(R.string.queue), 16, INK);
        queueTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        queueHeader.addView(queueTitle, new LinearLayout.LayoutParams(0, -2, 1));
        Button folder = smallButton(getString(R.string.open_folder));
        queueHeader.addView(folder, new LinearLayout.LayoutParams(-2, dp(44)));
        add(queueCard, queueHeader, 0);
        download = button(getString(R.string.download_queue), true);
        add(queueCard, download, 8);
        status = label("", 15, MUTED);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(queueCard, status, 10);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(ColorStateList.valueOf(GREEN));
        progress.setIndeterminateTintList(ColorStateList.valueOf(GREEN));
        add(queueCard, progress, 4);
        queueRows = column();
        add(queueCard, queueRows, 6);

        Button author = smallButton(getString(R.string.copyright_notice) + " · Facebook");
        author.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        author.setTextColor(MUTED);
        author.setOnClickListener(view -> openWebLink(AUTHOR_FACEBOOK));
        LinearLayout.LayoutParams authorParams = new LinearLayout.LayoutParams(-2, dp(44));
        authorParams.gravity = Gravity.CENTER_HORIZONTAL;
        authorParams.topMargin = dp(8);
        page.addView(author, authorParams);

        paste.setOnClickListener(view -> pasteLink());
        addToQueue.setOnClickListener(view -> enqueue());
        download.setOnClickListener(view -> DownloadService.begin(this));
        folder.setOnClickListener(view -> openFolder());
        if (savedInstanceState == null) receiveLink(getIntent());
        else link.setText(savedInstanceState.getString("link", ""));
        page.requestFocus();
    }

    private void showAppMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor, Gravity.END);
        menu.getMenu().add(checkingUpdates ? R.string.checking_updates : R.string.check_updates)
                .setEnabled(!checkingUpdates).setOnMenuItemClickListener(item -> {
                    checkUpdates();
                    return true;
                });
        menu.getMenu().add(R.string.support).setOnMenuItemClickListener(item -> {
            showSupport();
            return true;
        });
        menu.getMenu().add(R.string.feedback).setOnMenuItemClickListener(item -> {
            openWebLink(FEEDBACK_URL);
            return true;
        });
        menu.show();
    }

    private void checkUpdates() {
        checkingUpdates = true;
        Toast.makeText(this, R.string.checking_updates, Toast.LENGTH_SHORT).show();
        boolean arm64 = Build.SUPPORTED_ABIS.length > 0 && "arm64-v8a".equals(Build.SUPPORTED_ABIS[0]);
        updateWorker.execute(() -> {
            GitHubUpdates.Update update;
            try {
                update = GitHubUpdates.check(BuildConfig.VERSION_NAME, arm64);
            } catch (IOException | JSONException error) {
                runOnUiThread(() -> {
                    checkingUpdates = false;
                    if (!isFinishing() && !isDestroyed()) Toast.makeText(this, R.string.update_failed, Toast.LENGTH_LONG).show();
                });
                return;
            }
            runOnUiThread(() -> {
                checkingUpdates = false;
                if (isFinishing() || isDestroyed()) return;
                if (update == null) {
                    new AlertDialog.Builder(this)
                            .setTitle(R.string.check_updates)
                            .setMessage(getString(R.string.update_latest, BuildConfig.VERSION_NAME))
                            .setPositiveButton(R.string.close, null)
                            .show();
                    return;
                }
                showUpdate(update);
            });
        });
    }

    private void showUpdate(GitHubUpdates.Update update) {
        String versions = getString(R.string.update_versions, BuildConfig.VERSION_NAME, update.version());
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.update_available)
                .setNegativeButton(R.string.close, null);
        if (update.apkUrl() == null) {
            dialog.setMessage(versions + "\n\n" + getString(R.string.update_missing_apk))
                    .setPositiveButton(R.string.update_view_release, (view, action) -> openWebLink(update.releaseUrl()));
        } else {
            dialog.setMessage(versions)
                    .setPositiveButton(R.string.update_download, (view, action) -> openWebLink(update.apkUrl()));
        }
        dialog.show();
    }

    private void showSupport() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = column();
        content.setPadding(dp(20), dp(10), dp(20), dp(12));
        scroll.addView(content);

        TextView bank = label(getString(R.string.support_bank), 15, INK);
        bank.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        add(content, bank, 0);
        add(content, label(getString(R.string.support_bank_account, SUPPORT_ACCOUNT), 13, MUTED), 6);
        add(content, label(SUPPORT_HOLDER, 13, MUTED), 2);

        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.luna_support_vietqr);
        qr.setContentDescription(getString(R.string.support_qr));
        qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams qrParams = new LinearLayout.LayoutParams(-1, dp(208));
        qrParams.topMargin = dp(10);
        content.addView(qr, qrParams);

        TextView paypal = label("PayPal", 15, INK);
        paypal.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        add(content, paypal, 14);
        add(content, label(SUPPORT_PAYPAL, 14, MUTED), 4);
        Button copyEmail = smallButton(getString(R.string.support_copy_paypal));
        copyEmail.setOnClickListener(view -> {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("PayPal", SUPPORT_PAYPAL));
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(this, R.string.support_paypal_copied, Toast.LENGTH_SHORT).show();
            }
        });
        content.addView(copyEmail, new LinearLayout.LayoutParams(-2, dp(44)));

        new AlertDialog.Builder(this)
                .setTitle(R.string.support)
                .setView(scroll)
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private void showLanguageMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        AppLanguage selected = AppLanguage.current(this);
        for (AppLanguage choice : AppLanguage.values()) {
            menu.getMenu().add(1, choice.ordinal(), choice.ordinal(), choice.title)
                    .setCheckable(true).setChecked(choice == selected)
                    .setOnMenuItemClickListener(item -> {
                        if (choice != selected) {
                            choice.select(this);
                            recreate();
                        }
                        return true;
                    });
        }
        menu.getMenu().setGroupCheckable(1, true, true);
        menu.show();
    }

    private void pasteLink() {
        ClipboardManager clipboard = getSystemService(ClipboardManager.class);
        var clip = clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            link.setError(getString(R.string.clipboard_empty));
            return;
        }
        CharSequence shared = clip.getItemAt(0).coerceToText(this);
        if (shared != null) setLink(shared.toString());
    }

    private void setLink(String text) {
        SourceLink found = SourceLink.parse(text);
        link.setError(null);
        link.setText(found == null ? text : found.url());
        link.setSelection(link.length());
    }

    private void receiveLink(Intent intent) {
        if (!Intent.ACTION_SEND.equals(intent.getAction())) return;
        CharSequence shared = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (shared != null) setLink(shared.toString());
    }

    private void enqueue() {
        SourceLink source = SourceLink.parse(link.getText().toString());
        if (source == null) {
            link.setError(getString(R.string.invalid_link));
            return;
        }
        if (!queue.add(source)) {
            link.setError(getString(R.string.duplicate_link));
            return;
        }
        link.setError(null);
        link.setText("");
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(link.getWindowToken(), 0);
    }

    private void openFolder() {
        Uri folder = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents",
                "primary:" + DownloadService.FOLDER);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(folder, DocumentsContract.Document.MIME_TYPE_DIR));
        } catch (ActivityNotFoundException | SecurityException unsupported) {
            try {
                Intent files = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("video/mp4")
                        .putExtra(DocumentsContract.EXTRA_INITIAL_URI, folder);
                startActivityForResult(files, PICK_VIDEO);
            } catch (ActivityNotFoundException unavailable) {
                Toast.makeText(this, R.string.folder_fallback, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_VIDEO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            openVideo(data.getData());
        }
    }

    private void openVideo(Uri file) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(file, "video/mp4")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, R.string.player_fallback, Toast.LENGTH_LONG).show();
        }
    }

    private void showLinkMenu(View anchor, DownloadQueue.Item entry) {
        SourceLink source = entry.link();
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(R.string.copy_link).setOnMenuItemClickListener(item -> {
            getSystemService(ClipboardManager.class).setPrimaryClip(
                    ClipData.newPlainText(getString(R.string.video_link), source.url()));
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(this, R.string.copied_link, Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        menu.getMenu().add(R.string.open_link).setOnMenuItemClickListener(item -> {
            openWebLink(source.url());
            return true;
        });
        menu.getMenu().add(R.string.remove_from_queue).setEnabled(entry.status() != DownloadQueue.Status.RUNNING)
                .setOnMenuItemClickListener(item -> {
                    queue.remove(entry);
                    return true;
                });
        menu.show();
    }

    private void openWebLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, R.string.browser_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private void render() {
        var current = DownloadService.state();
        var items = queue.items();
        if (current.equals(displayed) && items == displayedItems) return;
        displayed = current;
        boolean running = current.running();
        boolean determinate = current.percent() >= 0;
        download.setEnabled(!running && queue.hasWaiting());
        download.setText(running ? R.string.downloading_queue : R.string.download_queue);
        String text = current.messageId() == 0 ? "" : getString(current.messageId());
        if (running && determinate) text += " " + current.percent() + "%";
        status.setText(text);
        status.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
        progress.setVisibility(running ? View.VISIBLE : View.GONE);
        progress.setIndeterminate(!determinate);
        if (determinate) progress.setProgress(current.percent());
        if (items != displayedItems) {
            displayedItems = items;
            renderRows(items);
        }
    }

    private void renderRows(List<DownloadQueue.Item> items) {
        queueTitle.setText(items.isEmpty() ? getString(R.string.queue) : getString(R.string.queue_count, items.size()));
        queueRows.removeAllViews();
        if (items.isEmpty()) {
            add(queueRows, label(getString(R.string.queue_empty), 13, MUTED), 4);
            return;
        }
        for (DownloadQueue.Item item : items) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout copy = column();
            row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            TextView title = label(item.name().isEmpty() ? item.link().platform() : item.name(), 14, INK);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            add(copy, title, 0);

            TextView source = label(item.link().url(), 12, GREEN);
            source.setSingleLine(true);
            source.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            copy.setOnLongClickListener(view -> {
                showLinkMenu(view, item);
                return true;
            });
            copy.setScreenReaderFocusable(true);
            copy.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View view, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(view, info);
                    info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                            AccessibilityNodeInfo.ACTION_LONG_CLICK, getString(R.string.link_options)));
                }
            });
            add(copy, source, 2);
            String detail = getString(switch (item.status()) {
                case WAITING -> R.string.queue_waiting;
                case RUNNING -> R.string.queue_running;
                case SAVED -> R.string.queue_saved;
                case FAILED -> item.issue().text;
            });
            TextView sub = label(detail, 12, item.status() == DownloadQueue.Status.SAVED ? GREEN : MUTED);
            sub.setMaxLines(2);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            add(copy, sub, 2);
            Button action = switch (item.status()) {
                case WAITING -> smallButton(getString(R.string.remove));
                case SAVED -> smallButton(getString(R.string.open_video));
                case FAILED -> smallButton(getString(R.string.retry));
                case RUNNING -> null;
            };
            if (action != null) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(44));
                params.setMarginStart(dp(8));
                row.addView(action, params);
                action.setOnClickListener(view -> {
                    switch (item.status()) {
                        case WAITING -> queue.remove(item);
                        case FAILED -> queue.retry(item);
                        case SAVED -> openVideo(Uri.parse(item.videoUri()));
                        default -> { }
                    }
                });
            }
            add(queueRows, row, 6);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        DownloadChanges.subscribe(onDownloadChange);
        render();
    }

    @Override
    protected void onPause() {
        DownloadChanges.unsubscribe(onDownloadChange);
        handler.removeCallbacks(renderTask);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        updateWorker.shutdownNow();
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        receiveLink(intent);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("link", link.getText().toString());
        super.onSaveInstanceState(outState);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void add(LinearLayout parent, View view, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(gap);
        parent.addView(view, params);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String text, boolean primary) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(ColorStateList.valueOf(primary ? BACKGROUND : INK));
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setMinHeight(dp(48));
        button.setBackground(shape(primary ? GREEN : Color.rgb(48, 75, 62), 10));
        button.setBackgroundTintList(new ColorStateList(
                new int[][] {{-android.R.attr.state_enabled}, {android.R.attr.state_pressed}, {}},
                new int[] {Color.rgb(100, 123, 111), primary ? Color.rgb(152, 244, 181) : Color.rgb(67, 99, 82),
                        primary ? GREEN : Color.rgb(48, 75, 62)}));
        return button;
    }

    private Button smallButton(String text) {
        Button button = button(text, false);
        button.setPadding(dp(10), 0, dp(10), 0);
        button.setTextSize(12);
        button.setMinHeight(dp(44));
        button.setMinimumHeight(dp(44));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        return button;
    }
}
