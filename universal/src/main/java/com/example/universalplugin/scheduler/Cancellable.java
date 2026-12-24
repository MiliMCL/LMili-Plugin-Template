package com.example.universalplugin.scheduler;

/** Platform-neutral handle for a scheduled task. */
public interface Cancellable {
    void cancel();

    boolean isCancelled();
}
