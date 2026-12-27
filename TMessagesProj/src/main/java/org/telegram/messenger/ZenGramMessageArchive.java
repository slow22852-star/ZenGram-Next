package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

public final class ZenGramMessageArchive {
    private static final String PREFS = "zengram_settings";
    private static final String KEY = "deleted_messages_archive";
    private static final String PENDING_KEY = "deleted_messages_pending";
    private static final int MAX_ITEMS = 500;
    private static final int MAX_PENDING = 1000;

    private ZenGramMessageArchive() {}

    private static SharedPreferences prefs() {
        Context context = ApplicationLoader.applicationContext;
        return context == null ? null : context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static JSONObject makeItem(long dialogId, TLRPC.Message message) throws Exception {
        if (message == null) return null;
        String body = message.message == null ? "" : message.message;
        String media = message.media == null ? "" : message.media.getClass().getSimpleName();
        String mediaName = "";
        String mediaMime = "";
        long mediaSize = 0;
        if (message.media != null && message.media.document != null) {
            TLRPC.Document document = message.media.document;
            mediaMime = document.mime_type == null ? "" : document.mime_type;
            mediaSize = document.size;
            if (document.attributes != null) {
                for (TLRPC.DocumentAttribute attribute : document.attributes) {
                    if (attribute instanceof TLRPC.TL_documentAttributeFilename) {
                        mediaName = ((TLRPC.TL_documentAttributeFilename) attribute).file_name;
                        break;
                    }
                }
            }
        }
        if (body.length() == 0 && media.length() == 0) return null;
        JSONObject item = new JSONObject();
        item.put("dialog_id", dialogId);
        item.put("message_id", message.id);
        item.put("sender_id", message.from_id == null ? 0 : MessageObject.getPeerId(message.from_id));
        item.put("date", message.date);
        item.put("text", body);
        item.put("media", media);
        item.put("media_name", mediaName);
        item.put("media_mime", mediaMime);
        item.put("media_size", mediaSize);
        return item;
    }

    public static void cacheMessages(long dialogId, ArrayList<MessageObject> messages) {
        SharedPreferences prefs = prefs();
        if (prefs == null || messages == null || messages.isEmpty()
                || !prefs.getBoolean("ghost_deleted", true)) return;
        try {
            JSONArray pending = new JSONArray(prefs.getString(PENDING_KEY, "[]"));
            for (MessageObject object : messages) {
                if (object == null || object.messageOwner == null) continue;
                JSONObject item = makeItem(dialogId, object.messageOwner);
                if (item == null) continue;
                boolean replaced = false;
                for (int i = 0; i < pending.length(); i++) {
                    JSONObject old = pending.optJSONObject(i);
                    if (old != null && old.optLong("dialog_id") == dialogId
                            && old.optInt("message_id") == object.getId()) {
                        pending.put(i, item);
                        replaced = true;
                        break;
                    }
                }
                if (!replaced) pending.put(item);
            }
            JSONArray trimmed = new JSONArray();
            int start = Math.max(0, pending.length() - MAX_PENDING);
            for (int i = start; i < pending.length(); i++) trimmed.put(pending.get(i));
            prefs.edit().putString(PENDING_KEY, trimmed.toString()).apply();
        } catch (Exception e) {
            FileLog.e("ZenGram archive cache failed", e);
        }
    }

    private static boolean appendDeleted(SharedPreferences prefs, JSONObject source) throws Exception {
        if (source == null) return false;
        JSONArray archive = new JSONArray(prefs.getString(KEY, "[]"));
        long dialogId = source.optLong("dialog_id");
        int messageId = source.optInt("message_id");
        for (int i = 0; i < archive.length(); i++) {
            JSONObject old = archive.optJSONObject(i);
            if (old != null && old.optLong("dialog_id") == dialogId
                    && old.optInt("message_id") == messageId) return true;
        }
        JSONObject item = new JSONObject(source.toString());
        item.put("deleted_at", System.currentTimeMillis());
        JSONArray updated = new JSONArray();
        updated.put(item);
        int start = Math.max(0, archive.length() - (MAX_ITEMS - 1));
        for (int i = start; i < archive.length(); i++) updated.put(archive.get(i));
        prefs.edit().putString(KEY, updated.toString()).apply();
        return true;
    }

    public static void saveCached(long dialogId, int messageId) {
        SharedPreferences prefs = prefs();
        if (prefs == null || !prefs.getBoolean("ghost_deleted", true)) return;
        try {
            JSONArray pending = new JSONArray(prefs.getString(PENDING_KEY, "[]"));
            JSONArray remaining = new JSONArray();
            for (int i = 0; i < pending.length(); i++) {
                JSONObject item = pending.optJSONObject(i);
                if (item != null && item.optLong("dialog_id") == dialogId
                        && item.optInt("message_id") == messageId) {
                    appendDeleted(prefs, item);
                } else if (item != null) {
                    remaining.put(item);
                }
            }
            prefs.edit().putString(PENDING_KEY, remaining.toString()).apply();
        } catch (Exception e) {
            FileLog.e("ZenGram cached archive save failed", e);
        }
    }

    public static void saveCachedAny(int messageId) {
        SharedPreferences prefs = prefs();
        if (prefs == null || !prefs.getBoolean("ghost_deleted", true)) return;
        try {
            JSONArray pending = new JSONArray(prefs.getString(PENDING_KEY, "[]"));
            JSONArray remaining = new JSONArray();
            for (int i = 0; i < pending.length(); i++) {
                JSONObject item = pending.optJSONObject(i);
                if (item != null && item.optInt("message_id") == messageId) {
                    appendDeleted(prefs, item);
                } else if (item != null) {
                    remaining.put(item);
                }
            }
            prefs.edit().putString(PENDING_KEY, remaining.toString()).apply();
        } catch (Exception e) {
            FileLog.e("ZenGram cached archive fallback failed", e);
        }
    }

    public static void save(long dialogId, TLRPC.Message message) {
        SharedPreferences prefs = prefs();
        if (prefs == null || !prefs.getBoolean("ghost_deleted", true)) return;
        try {
            JSONObject item = makeItem(dialogId, message);
            if (item != null) appendDeleted(prefs, item);
        } catch (Exception e) {
            FileLog.e("ZenGram archive save failed", e);
        }
    }
}
