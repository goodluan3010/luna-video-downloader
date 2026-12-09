package vn.luna.download;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

final class DownloadQueue {
    enum Status { WAITING, RUNNING, SAVED, FAILED }

    record Item(String id, SourceLink link, Status status, String name, DownloadIssue issue, String videoUri) {}

    private static DownloadQueue instance;
    private final SharedPreferences preferences;
    private final List<Item> items = new ArrayList<>();
    private List<Item> snapshot;

    static synchronized DownloadQueue get(Context context) {
        if (instance == null) instance = new DownloadQueue(context.getApplicationContext());
        return instance;
    }

    private DownloadQueue(Context context) {
        preferences = context.getSharedPreferences("luna_queue", Context.MODE_PRIVATE);
        String saved = preferences.getString("items", "[]");
        try {
            JSONArray array = new JSONArray(saved);
            for (int index = 0; index < array.length(); index++) {
                JSONObject entry = array.optJSONObject(index);
                if (entry == null) continue;
                SourceLink link = SourceLink.parse(entry.optString("url"));
                if (link == null) continue;
                Status status = switch (entry.optString("status")) {
                    case "SAVED" -> Status.SAVED;
                    case "FAILED" -> Status.FAILED;
                    default -> Status.WAITING;
                };
                DownloadIssue issue = status == Status.FAILED
                        ? DownloadIssue.fromSavedFailure(entry.optString("issue"), entry.optString("message"))
                        : DownloadIssue.NONE;
                items.add(new Item(entry.getString("id"), link, status, entry.optString("name"),
                        issue, entry.optString("file")));
            }
        } catch (JSONException error) {
            android.util.Log.w("LunaDownload", "Could not read the full download queue");
        }
        snapshot = Collections.unmodifiableList(new ArrayList<>(items));
    }

    synchronized List<Item> items() {
        return snapshot;
    }

    synchronized boolean add(SourceLink link) {
        for (Item item : items) {
            if (item.link().equals(link) && (item.status() == Status.WAITING || item.status() == Status.RUNNING)) {
                return false;
            }
        }
        items.add(new Item(UUID.randomUUID().toString(), link, Status.WAITING, "", DownloadIssue.NONE, ""));
        save();
        return true;
    }

    synchronized boolean hasWaiting() {
        return items.stream().anyMatch(item -> item.status() == Status.WAITING);
    }

    synchronized Item takeNext() {
        for (int index = 0; index < items.size(); index++) {
            Item item = items.get(index);
            if (item.status() == Status.WAITING) {
                Item running = new Item(item.id(), item.link(), Status.RUNNING, "", DownloadIssue.NONE, "");
                items.set(index, running);
                save();
                return running;
            }
        }
        return null;
    }

    synchronized void complete(Item active, Uri file, String name, DownloadIssue issue) {
        Status status = file == null ? Status.FAILED : Status.SAVED;
        replace(active.id(), Status.RUNNING, new Item(active.id(), active.link(), status, name, issue,
                file == null ? "" : file.toString()));
    }

    synchronized void requeue(Item item) {
        replace(item.id(), Status.RUNNING, new Item(item.id(), item.link(), Status.WAITING, "", DownloadIssue.NONE, ""));
    }

    synchronized void retry(Item item) {
        replace(item.id(), Status.FAILED, new Item(item.id(), item.link(), Status.WAITING, "", DownloadIssue.NONE, ""));
    }

    synchronized void remove(Item item) {
        if (items.removeIf(current -> current.id().equals(item.id()) && current.status() != Status.RUNNING)) save();
    }

    private void replace(String id, Status expected, Item replacement) {
        for (int index = 0; index < items.size(); index++) {
            Item current = items.get(index);
            if (current.id().equals(id) && current.status() == expected) {
                items.set(index, replacement);
                save();
                return;
            }
        }
    }

    private void save() {
        JSONArray array = new JSONArray();
        try {
            for (Item item : items) {
                array.put(new JSONObject().put("id", item.id()).put("url", item.link().url())
                        .put("status", item.status().name()).put("name", item.name())
                        .put("issue", item.issue().name()).put("file", item.videoUri()));
            }
        } catch (JSONException error) {
            throw new IllegalStateException("Cannot serialize download queue", error);
        }
        preferences.edit().putString("items", array.toString()).apply();
        snapshot = Collections.unmodifiableList(new ArrayList<>(items));
        DownloadChanges.publish();
    }
}
