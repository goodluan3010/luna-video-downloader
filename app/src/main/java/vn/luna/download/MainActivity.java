package vn.luna.download;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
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

import java.util.List;

public final class MainActivity extends Activity {
    private static final String AUTHOR_FACEBOOK = "https://www.facebook.com/luan.minh.735/";
    private static final int BACKGROUND = Color.rgb(11, 23, 19);
    private static final int PANEL = Color.rgb(21, 40, 32);
    private static final int INK = Color.rgb(245, 252, 247);
    private static final int MUTED = Color.rgb(183, 207, 194);
    private static final int GREEN = Color.rgb(116, 236, 155);
    private static final int PICK_VIDEO = 1;
    private final Handler handler = new Handler(Looper.getMainLooper());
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
    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            render();
            handler.postDelayed(this, 400);
        }
    };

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
        header.addView(logo, new LinearLayout.LayoutParams(dp(54), dp(54)));
        TextView title = label("Luna Download", 26, INK);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-2, -2);
        titleParams.setMarginStart(dp(12));
        header.addView(title, titleParams);
        add(page, header, 0);
        add(page, label("YouTube · TikTok · Facebook · Instagram", 13, MUTED), 12);

        LinearLayout card = column();
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(shape(PANEL, 18));
        add(page, card, 24);
        TextView field = label("Link video", 15, INK);
        field.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        add(card, field, 0);
        link = new EditText(this);
        link.setId(View.generateViewId());
        field.setLabelFor(link.getId());
        link.setTextColor(INK);
        link.setHintTextColor(MUTED);
        link.setTextSize(15);
        link.setHint("Dán link video công khai");
        link.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        link.setSingleLine(true);
        link.setPadding(dp(12), dp(10), dp(12), dp(10));
        link.setBackground(shape(BACKGROUND, 10));
        add(card, link, 9);

        LinearLayout actions = new LinearLayout(this);
        paste = button("Dán link", false);
        Button addToQueue = button("Thêm vào hàng đợi", true);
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
        queueTitle = label("Hàng đợi", 16, INK);
        queueTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        queueHeader.addView(queueTitle, new LinearLayout.LayoutParams(0, -2, 1));
        Button folder = smallButton("Mở thư mục chứa");
        queueHeader.addView(folder, new LinearLayout.LayoutParams(-2, dp(44)));
        add(queueCard, queueHeader, 0);
        download = button("Tải hàng đợi", true);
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
        author.setOnClickListener(view -> openWebLink(AUTHOR_FACEBOOK));
        LinearLayout.LayoutParams authorParams = new LinearLayout.LayoutParams(-2, dp(44));
        authorParams.gravity = Gravity.CENTER_HORIZONTAL;
        authorParams.topMargin = dp(14);
        page.addView(author, authorParams);

        paste.setOnClickListener(view -> pasteLink());
        addToQueue.setOnClickListener(view -> enqueue());
        download.setOnClickListener(view -> {
            DownloadService.begin(this);
            render();
        });
        folder.setOnClickListener(view -> openFolder());
        if (savedInstanceState == null) receiveLink(getIntent());
        else link.setText(savedInstanceState.getString("link", ""));
        page.requestFocus();
        render();
    }

    private void pasteLink() {
        ClipboardManager clipboard = getSystemService(ClipboardManager.class);
        var clip = clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            link.setError("Chưa có link trong bộ nhớ tạm.");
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
            link.setError("Cần link video YouTube, TikTok, Facebook hoặc Instagram hợp lệ.");
            return;
        }
        if (!queue.add(source)) {
            link.setError("Link này đã có trong hàng đợi.");
            return;
        }
        link.setError(null);
        link.setText("");
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(link.getWindowToken(), 0);
        render();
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
                Toast.makeText(this, "Xem tệp trong Downloads/Luna Download.", Toast.LENGTH_LONG).show();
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
            Toast.makeText(this, "Video đã lưu trong Downloads/Luna Download.", Toast.LENGTH_LONG).show();
        }
    }

    private void showLinkMenu(View anchor, DownloadQueue.Item entry) {
        SourceLink source = entry.link();
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Sao chép link").setOnMenuItemClickListener(item -> {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Link video", source.url()));
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(this, "Đã sao chép link.", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        menu.getMenu().add("Mở link video").setOnMenuItemClickListener(item -> {
            openWebLink(source.url());
            return true;
        });
        menu.getMenu().add("Xóa khỏi hàng đợi").setEnabled(entry.status() != DownloadQueue.Status.RUNNING)
                .setOnMenuItemClickListener(item -> {
                    queue.remove(entry);
                    render();
                    return true;
                });
        menu.show();
    }

    private void openWebLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, "Thiết bị chưa có ứng dụng để mở link này.", Toast.LENGTH_SHORT).show();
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
        download.setText(running ? "Đang tải hàng đợi…" : "Tải hàng đợi");
        String text = current.message();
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
        queueTitle.setText(items.isEmpty() ? "Hàng đợi" : "Hàng đợi (" + items.size() + ")");
        queueRows.removeAllViews();
        if (items.isEmpty()) {
            add(queueRows, label("Chưa có video trong hàng đợi.", 13, MUTED), 4);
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
                            AccessibilityNodeInfo.ACTION_LONG_CLICK, "Tùy chọn link video"));
                }
            });
            add(copy, source, 2);
            String detail = switch (item.status()) {
                case WAITING -> "Chờ tải";
                case RUNNING -> "Đang tải";
                case SAVED -> "Đã lưu";
                case FAILED -> item.message();
            };
            TextView sub = label(detail, 12, item.status() == DownloadQueue.Status.SAVED ? GREEN : MUTED);
            sub.setMaxLines(2);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            add(copy, sub, 2);
            Button action = switch (item.status()) {
                case WAITING -> smallButton("Xóa");
                case SAVED -> smallButton("Mở video");
                case FAILED -> smallButton("Thử lại");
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
                    render();
                });
            }
            add(queueRows, row, 6);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(refresh);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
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
