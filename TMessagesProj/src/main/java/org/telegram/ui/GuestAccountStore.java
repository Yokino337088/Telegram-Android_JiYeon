package org.telegram.ui;

import android.util.AtomicFile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

final class GuestAccountStore {
    static final String USERNAME_PATTERN = "[a-zA-Z][a-zA-Z0-9_]{0,31}";

    static final class Channel {
        final String title;
        final String username;

        Channel(String title, String username) {
            this.title = title;
            this.username = username;
        }
    }

    private static final class Holder {
        static final GuestAccountStore INSTANCE = new GuestAccountStore();
    }

    static GuestAccountStore getInstance() {
        return Holder.INSTANCE;
    }

    private final AtomicFile file = new AtomicFile(
            new File(ApplicationLoader.applicationContext.getNoBackupFilesDir(), "guest_account.json"));
    private boolean active;
    private ArrayList<Channel> favorites = new ArrayList<>();
    private ArrayList<Channel> history = new ArrayList<>();

    private GuestAccountStore() {
        try {
            JSONObject data = new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
            active = data.optBoolean("active");
            favorites = readChannels(data.optJSONArray("favorites"));
            history = readChannels(data.optJSONArray("history"));
        } catch (FileNotFoundException ignored) {
            // The local guest profile is created on first use.
        } catch (IOException | JSONException e) {
            FileLog.e(e);
        }
    }

    synchronized boolean isActive() {
        return active;
    }

    synchronized boolean setActive(boolean active) {
        return this.active == active || save(active, favorites, history);
    }

    synchronized ArrayList<Channel> getFavorites() {
        return new ArrayList<>(favorites);
    }

    synchronized ArrayList<Channel> getHistory() {
        return new ArrayList<>(history);
    }

    synchronized boolean isFavorite(String username) {
        return find(favorites, username) >= 0;
    }

    synchronized boolean toggleFavorite(Channel channel) {
        ArrayList<Channel> updated = new ArrayList<>(favorites);
        int position = find(updated, channel.username);
        if (position >= 0) {
            updated.remove(position);
        } else {
            updated.add(0, channel);
        }
        return save(active, updated, history);
    }

    synchronized boolean recordVisit(Channel channel) {
        ArrayList<Channel> updated = new ArrayList<>(history);
        int position = find(updated, channel.username);
        if (position == 0 && updated.get(0).title.equals(channel.title)) {
            return true;
        }
        if (position >= 0) {
            updated.remove(position);
        }
        updated.add(0, channel);
        return save(active, favorites, updated);
    }

    private boolean save(boolean active, ArrayList<Channel> favorites, ArrayList<Channel> history) {
        FileOutputStream output = null;
        try {
            JSONObject data = new JSONObject();
            data.put("active", active);
            data.put("favorites", writeChannels(favorites));
            data.put("history", writeChannels(history));
            output = file.startWrite();
            output.write(data.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(output);
        } catch (IOException | JSONException e) {
            if (output != null) {
                file.failWrite(output);
            }
            FileLog.e(e);
            return false;
        }
        this.active = active;
        this.favorites = favorites;
        this.history = history;
        return true;
    }

    private static ArrayList<Channel> readChannels(JSONArray entries) {
        ArrayList<Channel> channels = new ArrayList<>();
        if (entries == null) {
            return channels;
        }
        for (int i = 0; i < entries.length(); i++) {
            JSONObject entry = entries.optJSONObject(i);
            if (entry != null) {
                String username = entry.optString("username");
                if (username.matches(USERNAME_PATTERN) && find(channels, username) < 0) {
                    channels.add(new Channel(entry.optString("title", "@" + username), username));
                }
            }
        }
        return channels;
    }

    private static JSONArray writeChannels(ArrayList<Channel> channels) throws JSONException {
        JSONArray entries = new JSONArray();
        for (Channel channel : channels) {
            entries.put(new JSONObject().put("username", channel.username).put("title", channel.title));
        }
        return entries;
    }

    private static int find(ArrayList<Channel> channels, String username) {
        for (int i = 0; i < channels.size(); i++) {
            if (channels.get(i).username.equalsIgnoreCase(username)) {
                return i;
            }
        }
        return -1;
    }
}
