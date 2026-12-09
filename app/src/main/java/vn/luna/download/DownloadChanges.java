package vn.luna.download;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

final class DownloadChanges {
    private static final Set<Runnable> listeners = new CopyOnWriteArraySet<>();

    static void subscribe(Runnable listener) {
        listeners.add(listener);
    }

    static void unsubscribe(Runnable listener) {
        listeners.remove(listener);
    }

    static void publish() {
        for (Runnable listener : listeners) listener.run();
    }
}
