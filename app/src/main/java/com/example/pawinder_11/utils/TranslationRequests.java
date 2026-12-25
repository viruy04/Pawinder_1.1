package com.example.pawinder_11.utils;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

/** Share a pending request and cache only successful translations. */
final class TranslationRequests {
    interface Store {
        String read(String key);

        void write(String key, String value);
    }

    private final ConcurrentMap<String, String> cache = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, CompletableFuture<String>> pending =
            new ConcurrentHashMap<>();

    String cached(String key, Store store) {
        String value = cache.get(key);
        if (value == null && store != null) {
            value = store.read(key);
            if (value != null) cache.put(key, value);
        }
        return value;
    }

    void get(String key, Store store, Consumer<Consumer<String>> sender, Consumer<String> result) {
        String cached = cached(key, store);
        if (cached != null) {
            result.accept(cached);
            return;
        }
        CompletableFuture<String> fresh = new CompletableFuture<>();
        CompletableFuture<String> existing = pending.putIfAbsent(key, fresh);
        if (existing != null) {
            existing.thenAccept(result);
            return;
        }
        fresh.thenAccept(result);
        cached = cached(key, store);
        if (cached != null) {
            pending.remove(key, fresh);
            fresh.complete(cached);
            return;
        }
        sender.accept(value -> {
            if (value != null) {
                cache.put(key, value);
                if (store != null) store.write(key, value);
            }
            pending.remove(key, fresh);
            fresh.complete(value);
        });
    }
}
