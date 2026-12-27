package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;

public final class ZenGramMessageArchive {
    private static final String PREFS = "zengram_settings";
    private static final String KEY = "deleted_messages_archive";
    private static final int MAX_ITEMS = 500;

    private ZenGramMessageArchive() {}

    public static void save(long dialogId, TLRPC.Message message) {
        if (message == null || message.out) return;
        Context context = ApplicationLoader.applicationContext;
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean("ghost_enabled", false) || !prefs.getBoolean("ghost_deleted", false)) return;
        try {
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
            if (body.length() == 0 && media.length() == 0) return;

            JSONArray old = new JSONArray(prefs.getString(KEY, "[]"));
            for (int i = 0; i < old.length(); i++) {
                JSONObject item = old.optJSONObject(i);
                if (item != null && item.optLong("dialog_id") == dialogId
                        && item.optInt("message_id") == message.id) return;
            }

            JSONObject item = new JSONObject();
            item.put("dialog_id", dialogId);
            item.put("message_id", message.id);
            item.put("sender_id", message.from_id == null ? 0 : MessageObject.getPeerId(message.from_id));
            item.put("date", message.date);
            item.put("deleted_at", System.currentTimeMillis());
            item.put("text", body);
            item.put("media", media);
            item.put("media_name", mediaName);
            item.put("media_mime", mediaMime);
            item.put("media_size", mediaSize);
            JSONArray updated = new JSONArray();
            updated.put(item);
            int start = Math.max(0, old.length() - (MAX_ITEMS - 1));
            for (int i = start; i < old.length(); i++) updated.put(old.get(i));
            prefs.edit().putString(KEY, updated.toString()).apply();
        } catch (Exception e) {
            FileLog.e("ZenGram archive save failed", e);
        }
    }
}
