package com.androidstudio.mediremind.utils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single shared background executor for all database / alarm work.
 *
 * Previously every call site created its own {@code Executors.newSingleThreadExecutor()}
 * and never shut it down, leaking one thread per call. A single serial executor also
 * makes "check-then-insert" log writes race-free between receivers and activities.
 */
public final class AppExecutors {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "mediremind-io");
        t.setDaemon(true);
        return t;
    });

    private AppExecutors() {}

    public static ExecutorService io() {
        return IO;
    }
}
