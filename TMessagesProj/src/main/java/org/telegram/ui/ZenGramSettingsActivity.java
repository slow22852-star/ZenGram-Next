package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.InputStream;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import android.os.Handler;
import android.os.Looper;

public class ZenGramSettingsActivity extends BaseFragment {

    private static final int FILE_SCAN_REQUEST = 7401;
    private SharedPreferences preferences;
    private LinearLayout root;
    private TextView scanResult;
    private final ExecutorService scanExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ZenGramSettingsActivity() {
        super();
    }

    @Override
    public View createView(Context context) {
        preferences = context.getSharedPreferences("zengram_settings", Context.MODE_PRIVATE);
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("ZenGram");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(0xFFF3F6FA);
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(32));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));

        addHero(context);
        addSectionTitle(context, "БЕЗОПАСНОСТЬ");
        LinearLayout security = addCard(context);
        addSwitch(security, "Защита ZenGram", "Управление локальными проверками и предупреждениями.", "security_enabled", true);
        addSwitch(security, "Проверять вложения", "Показывать напоминание перед открытием неизвестных файлов.", "warn_files", true);
        addAction(security, "Выбрать файл для проверки", "Локальный анализ структуры и SHA-256", v -> chooseFile());
        scanResult = new TextView(context);
        scanResult.setText("Проверка выполняется в фоне, показывает прогресс и поддерживает отмену. Это локальный анализ, а не гарантия отсутствия вредоносного кода.");
        scanResult.setTextSize(12);
        scanResult.setTextColor(0xFF9EADBD);
        scanResult.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(14));
        security.addView(scanResult, LayoutHelper.createLinear(-1, -2));

        addSectionTitle(context, "РЕЖИМ ПРИЗРАКА");
        LinearLayout ghost = addCard(context);
        addSwitch(ghost, "Режим призрака", "Включает локальные функции ZenGram, отмеченные ниже.", "ghost_enabled", false);
        addDivider(ghost, context);
        addSwitch(ghost, "Архив удалённых сообщений", "Сохраняет полученные сообщения до удаления из локальной истории. Хранится на устройстве.", "ghost_deleted", false);
        addAction(ghost, "Открыть архив", "Последние сохранённые сообщения на этом устройстве", v -> showDeletedArchive());
        addDivider(ghost, context);
        addSwitch(ghost, "Скрывать статус сети", "Не отправлять online-пакеты и повторно выставлять офлайн после успешной отправки сообщения.", "ghost_online", false);
        addDivider(ghost, context);
        addSwitch(ghost, "Не отправлять отметку прочтения", "Блокирует подтверждения прочтения и прослушивания в поддерживаемых обычных чатах.", "ghost_read", false);
        addDivider(ghost, context);
        addSwitch(ghost, "Не отправлять индикатор набора", "Отключает отправку статуса «печатает…» и действий записи.", "ghost_typing", false);
        addDivider(ghost, context);
        addSwitch(ghost, "Не отправлять статусы загрузки", "Скрывает индикаторы отправки фото, видео и файлов.", "ghost_upload", false);
        addAction(ghost, "Скрыть статус онлайн", "Открыть серверное правило видимости Telegram", v -> presentFragment(new PrivacyControlActivity(org.telegram.messenger.ContactsController.PRIVACY_RULES_TYPE_LASTSEEN)));
        addInfo(context, "Статус онлайн настраивается серверным правилом конфиденциальности. Открой его и выбери «Никто»; локальный переключатель не может подменить это правило.");

        addSectionTitle(context, "ВНЕШНИЙ ВИД");
        LinearLayout appearance = addCard(context);
        addSwitch(appearance, "Визуальные функции Premium", "Локальные эффекты и оформление; серверный Premium не активируется.", "premium_visual", true);
        addAction(appearance, "Эмодзи возле моего имени", "Выбери смайлик — он будет виден только в ZenGram.", v -> chooseVisualNameEmoji(context));

        addSectionTitle(context, "СТИЛЬ ОБЩЕНИЯ");
        LinearLayout style = addCard(context);
        addInfoToCard(style, context, "Выбор сохраняется локально. Он не переписывает автоматически отправляемые сообщения.");
        addChoice(style, context, "Деловой", "Формальная и аккуратная манера.", "business");
        addDivider(style, context);
        addChoice(style, context, "Обычный", "Стандартный стиль по умолчанию.", "normal");
        addDivider(style, context);
        addChoice(style, context, "Фембой", "Лёгкая игривая манера общения.", "femboy");

        addSectionTitle(context, "СЕТЬ");
        LinearLayout network = addCard(context);
        addAction(network, "Настройки прокси", "Управление подключением и сетевым маршрутом", v -> presentFragment(new ProxySettingsActivity()));
        addInfo(context, "Прокси меняет сетевой маршрут, но не гарантирует анонимность или сокрытие всех данных о местоположении.");

        fragmentView = scroll;
        return fragmentView;
    }

    private void addHero(Context context) {
        LinearLayout hero = new LinearLayout(context);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(AndroidUtilities.dp(18), AndroidUtilities.dp(18), AndroidUtilities.dp(18), AndroidUtilities.dp(18));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFDFEDFF, 0xFFF2F7FD, 0xFFFFFFFF});
        bg.setCornerRadius(AndroidUtilities.dp(20));
        hero.setBackground(bg);
        TextView title = new TextView(context);
        title.setText("ZenGram");
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFF172B43);
        hero.addView(title);
        TextView subtitle = new TextView(context);
        subtitle.setText("Центр управления приватностью и оформлением");
        subtitle.setTextSize(13);
        subtitle.setTextColor(0xFF63758A);
        LinearLayout.LayoutParams lp = LayoutHelper.createLinear(-1, -2);
        lp.topMargin = AndroidUtilities.dp(5);
        hero.addView(subtitle, lp);
        root.addView(hero, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 8));
    }

    private LinearLayout addCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClipToOutline(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(AndroidUtilities.dp(16));
        card.setBackground(bg);
        root.addView(card, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 8));
        return card;
    }

    private void addSectionTitle(Context context, String text) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextSize(11);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setLetterSpacing(0.08f);
        label.setTextColor(0xFF3976B8);
        label.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(18), AndroidUtilities.dp(4), AndroidUtilities.dp(9));
        root.addView(label, LayoutHelper.createLinear(-1, -2));
    }

    private void addSwitch(LinearLayout parent, String title, String subtitle, String key, boolean defaultValue) {
        Context context = getParentActivity();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(15), AndroidUtilities.dp(13), AndroidUtilities.dp(14), AndroidUtilities.dp(13));
        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(context);
        name.setText(title);
        name.setTextSize(15);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        name.setTextColor(0xFF1D2C3D);
        TextView description = new TextView(context);
        description.setText(subtitle);
        description.setTextSize(11);
        description.setLineSpacing(AndroidUtilities.dp(1), 1.0f);
        description.setTextColor(0xFF68798C);
        labels.addView(name);
        LinearLayout.LayoutParams descLp = LayoutHelper.createLinear(-1, -2);
        descLp.topMargin = AndroidUtilities.dp(3);
        labels.addView(description, descLp);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch toggle = new Switch(context);
        toggle.setChecked(preferences.getBoolean(key, defaultValue));
        toggle.setOnCheckedChangeListener((button, checked) -> {
            SharedPreferences.Editor editor = preferences.edit().putBoolean(key, checked);
            if ("ghost_enabled".equals(key)) {
                // AyuGram-style master switch: activate the complete Ghost Mode profile,
                // while keeping every individual switch editable afterwards.
                editor.putBoolean("ghost_deleted", checked)
                        .putBoolean("ghost_online", checked)
                        .putBoolean("ghost_offline_after_send", checked)
                        .putBoolean("ghost_read", checked)
                        .putBoolean("ghost_typing", checked)
                        .putBoolean("ghost_upload", checked);
            }
            if ("ghost_online".equals(key)) {
                editor.putBoolean("ghost_offline_after_send", checked);
            }
            editor.apply();
            if ("premium_visual".equals(key)) {
                refreshVisualName();
            }
            if ("ghost_online".equals(key) || "ghost_enabled".equals(key)) {
                try {
                    MessagesController.getInstance(UserConfig.selectedAccount).refreshZenGramOnlineStatus();
                } catch (Exception statusError) {
                    org.telegram.messenger.FileLog.e("ZenGram: failed to refresh online status", statusError);
                }
            }
            if ("ghost_enabled".equals(key)) {
                // Refresh dependent switches when the master profile changes.
                if (fragmentView != null) {
                    fragmentView.post(() -> {
                        if (getParentActivity() != null) {
                            finishFragment();
                            presentFragment(new ZenGramSettingsActivity());
                        }
                    });
                }
            }
        });
        row.addView(toggle, LayoutHelper.createLinear(-2, -2, Gravity.CENTER_VERTICAL, 8, 0, 0, 0));
        row.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
        parent.addView(row, LayoutHelper.createLinear(-1, -2));
    }

    private void chooseVisualNameEmoji(Context context) {
        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setTextSize(28);
        input.setGravity(Gravity.CENTER);
        input.setHint("🙂");
        input.setText(preferences.getString("visual_name_emoji", ""));
        new android.app.AlertDialog.Builder(context)
                .setTitle("Эмодзи возле имени")
                .setMessage("Это локальное оформление ZenGram. Настоящее имя Telegram и серверный Premium не меняются.")
                .setView(input)
                .setNegativeButton("Отмена", null)
                .setNeutralButton("Убрать", (dialog, which) -> {
                    preferences.edit().putString("visual_name_emoji", "").apply();
                    refreshVisualName();
                    Toast.makeText(context, "Эмодзи убрано", Toast.LENGTH_SHORT).show();
                })
                .setPositiveButton("Сохранить", (dialog, which) -> {
                    String emoji = input.getText() == null ? "" : input.getText().toString().trim();
                    if (emoji.length() > 16) {
                        Toast.makeText(context, "Выбери один смайлик", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    preferences.edit().putString("visual_name_emoji", emoji).apply();
                    refreshVisualName();
                    Toast.makeText(context, emoji.isEmpty() ? "Эмодзи очищено" : "Эмодзи сохранено", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void refreshVisualName() {
        try {
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(
                    NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_NAME);
        } catch (Exception ignored) {
        }
    }

    private void addChoice(LinearLayout parent, Context context, String title, String subtitle, String value) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(15), AndroidUtilities.dp(12), AndroidUtilities.dp(15), AndroidUtilities.dp(12));
        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(context);
        name.setText(title);
        name.setTextSize(15);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        name.setTextColor(0xFF1D2C3D);
        TextView desc = new TextView(context);
        desc.setText(subtitle);
        desc.setTextSize(11);
        desc.setTextColor(0xFF68798C);
        labels.addView(name);
        labels.addView(desc);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView selected = new TextView(context);
        selected.setText(preferences.getString("chat_style", "normal").equals(value) ? "✓" : "");
        selected.setTextSize(20);
        selected.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        selected.setTextColor(0xFF287DD1);
        row.addView(selected);
        row.setOnClickListener(v -> {
            preferences.edit().putString("chat_style", value).apply();
            Toast.makeText(context, "Стиль: " + title, Toast.LENGTH_SHORT).show();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                if (child.getTag() instanceof String) {
                    LinearLayout line = (LinearLayout) child;
                    TextView mark = (TextView) line.getChildAt(1);
                    mark.setText(((String) child.getTag()).equals(value) ? "✓" : "");
                }
            }
        });
        row.setTag(value);
        parent.addView(row, LayoutHelper.createLinear(-1, -2));
    }

    private void addAction(LinearLayout parent, String title, String subtitle, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(getParentActivity());
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(AndroidUtilities.dp(15), AndroidUtilities.dp(13), AndroidUtilities.dp(15), AndroidUtilities.dp(13));
        TextView name = new TextView(getParentActivity());
        name.setText(title + "  ›");
        name.setTextSize(15);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        name.setTextColor(0xFF287DD1);
        TextView desc = new TextView(getParentActivity());
        desc.setText(subtitle);
        desc.setTextSize(11);
        desc.setTextColor(0xFF9AAABD);
        row.addView(name);
        row.addView(desc);
        row.setBackgroundResource(android.R.drawable.list_selector_background);
        row.setOnClickListener(listener);
        parent.addView(row, LayoutHelper.createLinear(-1, -2));
    }

    private void addInfo(Context context, String text) {
        TextView info = new TextView(context);
        info.setText(text);
        info.setTextSize(11);
        info.setTextColor(0xFF68798C);
        info.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(2), AndroidUtilities.dp(4), AndroidUtilities.dp(12));
        root.addView(info, LayoutHelper.createLinear(-1, -2));
    }

    private void addInfoToCard(LinearLayout parent, Context context, String text) {
        TextView info = new TextView(context);
        info.setText(text);
        info.setTextSize(11);
        info.setTextColor(0xFF9AAABD);
        info.setPadding(AndroidUtilities.dp(15), AndroidUtilities.dp(13), AndroidUtilities.dp(15), AndroidUtilities.dp(8));
        parent.addView(info, LayoutHelper.createLinear(-1, -2));
    }

    private void addDivider(LinearLayout parent, Context context) {
        View divider = new View(context);
        divider.setBackgroundColor(0xFFE8EDF3);
        parent.addView(divider, LayoutHelper.createLinear(-1, 1));
    }

    private void showDeletedArchive() {
        if (!preferences.getBoolean("ghost_deleted", false)) {
            new android.app.AlertDialog.Builder(getParentActivity())
                    .setTitle("Архив выключен")
                    .setMessage("Включи «Архив удалённых сообщений». ZenGram будет сохранять полученные сообщения и сведения о вложениях до удаления из локальной истории.")
                    .setPositiveButton("Понятно", null)
                    .show();
            return;
        }
        try {
            JSONArray archive = new JSONArray(preferences.getString("deleted_messages_archive", "[]"));
            if (archive.length() == 0) {
                new android.app.AlertDialog.Builder(getParentActivity())
                        .setTitle("Архив пуст")
                        .setMessage("Здесь появятся сообщения, которые ZenGram успел сохранить до получения события удаления.")
                        .setPositiveButton("ОК", null)
                        .show();
                return;
            }
            StringBuilder text = new StringBuilder();
            SimpleDateFormat format = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
            for (int i = archive.length() - 1; i >= 0; i--) {
                JSONObject item = archive.getJSONObject(i);
                long deletedAt = item.optLong("deleted_at", 0);
                text.append("Удалено · ").append(deletedAt > 0 ? format.format(new Date(deletedAt)) : "дата неизвестна")
                        .append("\n").append(item.optString("text", ""))
                        .append(item.optString("media", "").isEmpty() ? "" : "\nВложение: " + item.optString("media"))
                        .append(item.optString("media_name", "").isEmpty() ? "" : "\nИмя файла: " + item.optString("media_name"))
                        .append(item.optString("media_mime", "").isEmpty() ? "" : "\nТип: " + item.optString("media_mime"))
                        .append(item.optLong("media_size", 0) <= 0 ? "" : "\nРазмер: " + android.text.format.Formatter.formatShortFileSize(getParentActivity(), item.optLong("media_size", 0)))
                        .append("\nДиалог: ").append(item.optLong("dialog_id", 0))
                        .append(" · ID: ").append(item.optInt("message_id", 0))
                        .append("\n\n");
            }
            new android.app.AlertDialog.Builder(getParentActivity())
                    .setTitle("Архив удалённых сообщений")
                    .setMessage(text.toString().trim())
                    .setNeutralButton("Очистить", (dialog, which) -> {
                        preferences.edit().putString("deleted_messages_archive", "[]").apply();
                        Toast.makeText(getParentActivity(), "Архив очищен", Toast.LENGTH_SHORT).show();
                    })
                    .setPositiveButton("Закрыть", null)
                    .show();
        } catch (Exception e) {
            Toast.makeText(getParentActivity(), "Не удалось открыть архив", Toast.LENGTH_SHORT).show();
        }
    }

    private void chooseFile() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, FILE_SCAN_REQUEST);
        } catch (Exception e) {
            Toast.makeText(getParentActivity(), "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != FILE_SCAN_REQUEST || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            getParentActivity().getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }
        startAsyncScan(uri, getFileName(uri));
    }

    private void startAsyncScan(Uri uri, String name) {
        final Context context = getParentActivity();
        if (context == null) return;
        final java.util.concurrent.atomic.AtomicBoolean cancelled = new java.util.concurrent.atomic.AtomicBoolean(false);
        final LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(18), AndroidUtilities.dp(20), AndroidUtilities.dp(12));
        TextView status = new TextView(context);
        status.setText("Подготовка анализа…");
        status.setTextSize(14);
        status.setTextColor(0xFF26384C);
        panel.addView(status, LayoutHelper.createLinear(-1, -2));
        ProgressBar progress = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgress(0);
        LinearLayout.LayoutParams progressParams = LayoutHelper.createLinear(-1, 8);
        progressParams.topMargin = AndroidUtilities.dp(14);
        panel.addView(progress, progressParams);
        TextView percent = new TextView(context);
        percent.setText("0%");
        percent.setTextSize(12);
        percent.setTextColor(0xFF718197);
        LinearLayout.LayoutParams percentParams = LayoutHelper.createLinear(-1, -2);
        percentParams.topMargin = AndroidUtilities.dp(8);
        panel.addView(percent, percentParams);
        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(context)
                .setTitle("ZenGram Security")
                .setView(panel)
                .setNegativeButton("Отменить", (d, which) -> cancelled.set(true))
                .setOnCancelListener(d -> cancelled.set(true))
                .create();
        dialog.show();
        scanExecutor.execute(() -> {
            String report;
            try (InputStream input = context.getContentResolver().openInputStream(uri)) {
                if (input == null) throw new Exception("Не удалось открыть файл");
                long totalSize = getFileSize(uri);
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[32 * 1024];
                byte[] first = new byte[16];
                int firstCount = 0;
                long total = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    if (cancelled.get()) return;
                    digest.update(buffer, 0, read);
                    if (firstCount < first.length) {
                        int copy = Math.min(read, first.length - firstCount);
                        System.arraycopy(buffer, 0, first, firstCount, copy);
                        firstCount += copy;
                    }
                    total += read;
                    if (total > 250L * 1024L * 1024L) throw new Exception("Файл превышает лимит проверки 250 МБ");
                    final long scanned = total;
                    final int value = totalSize > 0 ? (int) Math.min(99, total * 100 / totalSize) : (int) Math.min(95, total / (1024 * 1024));
                    mainHandler.post(() -> {
                        if (!dialog.isShowing() || cancelled.get()) return;
                        progress.setProgress(value);
                        percent.setText(value + "%");
                        status.setText("Анализ содержимого · " + formatSize(scanned));
                    });
                }
                StringBuilder hash = new StringBuilder();
                for (byte b : digest.digest()) hash.append(String.format(Locale.US, "%02x", b));
                String signature = detectSignature(first, firstCount);
                String lower = name.toLowerCase(Locale.US);
                boolean risky = lower.endsWith(".apk") || lower.endsWith(".exe") || lower.endsWith(".dll")
                        || lower.endsWith(".bat") || lower.endsWith(".cmd") || lower.endsWith(".scr")
                        || lower.endsWith(".js") || lower.endsWith(".vbs") || lower.endsWith(".sh");
                report = "Проверка завершена\nФайл: " + name + "\nРазмер: " + formatSize(total)
                        + "\nТип по сигнатуре: " + signature
                        + "\nРасширение: " + (risky ? "потенциально исполняемый формат" : "без очевидного риска по расширению")
                        + "\nSHA-256: " + hash
                        + "\n\nОграничения: проверены размер, хеш и начальная сигнатура. Код не запускается; антивирусная эвристика и проверка репутации не выполнялись. Не открывай неизвестные файлы.";
            } catch (Exception e) {
                report = "Проверка не завершена: " + e.getMessage();
            }
            final String result = report;
            mainHandler.post(() -> {
                if (cancelled.get() || getParentActivity() == null || getParentActivity().isFinishing()) return;
                if (dialog.isShowing()) dialog.dismiss();
                scanResult.setText(result);
                new android.app.AlertDialog.Builder(context)
                        .setTitle(result.startsWith("Проверка завершена") ? "Отчёт ZenGram Security" : "Ошибка проверки")
                        .setMessage(result)
                        .setPositiveButton("Закрыть", null)
                        .show();
            });
        });
    }

    private long getFileSize(Uri uri) {
        Cursor cursor = null;
        try {
            cursor = getParentActivity().getContentResolver().query(uri, new String[]{OpenableColumns.SIZE}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (index >= 0 && !cursor.isNull(index)) return cursor.getLong(index);
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        return -1;
    }

    private String detectSignature(byte[] bytes, int count) {
        if (count >= 2 && bytes[0] == 'M' && bytes[1] == 'Z') return "Windows PE / DOS executable";
        if (count >= 4 && bytes[0] == 0x7f && bytes[1] == 'E' && bytes[2] == 'L' && bytes[3] == 'F') return "ELF executable";
        if (count >= 4 && bytes[0] == 'P' && bytes[1] == 'K') return "ZIP / APK / Office container";
        if (count >= 4 && bytes[0] == (byte) 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') return "PNG image";
        if (count >= 3 && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8 && bytes[2] == (byte) 0xff) return "JPEG image";
        if (count >= 5 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F') return "PDF document";
        return "неизвестная / текстовая сигнатура";
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1024 * 1024) return String.format(Locale.getDefault(), "%.1f КБ", bytes / 1024.0);
        return String.format(Locale.getDefault(), "%.1f МБ", bytes / (1024.0 * 1024.0));
    }

    private String getFileName(Uri uri) {
        String result = uri.getLastPathSegment() == null ? "Файл" : uri.getLastPathSegment();
        Cursor cursor = null;
        try {
            cursor = getParentActivity().getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) result = cursor.getString(index);
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        return result;
    }
}
