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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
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

public class ZenGramSettingsActivity extends BaseFragment {

    private static final int FILE_SCAN_REQUEST = 7401;
    private SharedPreferences preferences;
    private LinearLayout root;
    private TextView scanResult;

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
        scroll.setBackgroundColor(0xFF0D1520);
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(32));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));

        addHero(context);
        addSectionTitle(context, "ЗАЩИТА УСТРОЙСТВА");
        LinearLayout security = addCard(context);
        addSwitch(security, "Режим безопасности", "Основной переключатель защитных функций.", "security_enabled", true);
        addSwitch(security, "Проверять вложения", "Показывать напоминание перед открытием неизвестных файлов.", "warn_files", true);
        addAction(security, "Проверить файл", "Проверка имени, типа и SHA-256", v -> chooseFile());
        scanResult = new TextView(context);
        scanResult.setText("Выбери файл, чтобы выполнить локальную предварительную проверку. Это не полноценный антивирус.");
        scanResult.setTextSize(12);
        scanResult.setTextColor(0xFF9EADBD);
        scanResult.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(14));
        security.addView(scanResult, LayoutHelper.createLinear(-1, -2));

        addSectionTitle(context, "РЕЖИМ ПРИЗРАКА");
        LinearLayout ghost = addCard(context);
        addSwitch(ghost, "Режим призрака", "Включает локальные функции ZenGram, отмеченные ниже.", "ghost_enabled", false);
        addDivider(ghost, context);
        addSwitch(ghost, "Архив удалённых сообщений", "Сохраняет входящий текст локально до удаления из истории чата.", "ghost_deleted", false);
        addAction(ghost, "Открыть архив", "Последние сохранённые сообщения на этом устройстве", v -> showDeletedArchive());
        addDivider(ghost, context);
        addSwitch(ghost, "Не отправлять отметку прочтения", "ZenGram не отправляет обычное подтверждение прочтения, пока режим призрака включён.", "ghost_read", false);
        addDivider(ghost, context);
        addSwitch(ghost, "Не отправлять индикатор набора", "Отключает отправку статуса «печатает…» и действий записи.", "ghost_typing", false);
        addAction(ghost, "Скрыть статус онлайн", "Открыть серверное правило видимости Telegram", v -> presentFragment(new PrivacyControlActivity(org.telegram.messenger.ContactsController.PRIVACY_RULES_TYPE_LASTSEEN)));
        addInfo(context, "Статус онлайн настраивается серверным правилом конфиденциальности. Открой его и выбери «Никто»; локальный переключатель не может подменить это правило.");

        addSectionTitle(context, "ВНЕШНИЙ ВИД");
        LinearLayout appearance = addCard(context);
        addSwitch(appearance, "Визуальные функции Premium", "Только оформление интерфейса; серверный Premium не активируется.", "premium_visual", true);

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
                new int[]{0xFF293F59, 0xFF17283B, 0xFF17212E});
        bg.setCornerRadius(AndroidUtilities.dp(20));
        hero.setBackground(bg);
        TextView title = new TextView(context);
        title.setText("ZenGram");
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFFF4F7FB);
        hero.addView(title);
        TextView subtitle = new TextView(context);
        subtitle.setText("Центр управления приватностью и оформлением");
        subtitle.setTextSize(13);
        subtitle.setTextColor(0xFFB7C7D8);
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
        bg.setColor(0xFF182534);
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
        label.setTextColor(0xFF7FADE0);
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
        name.setTextColor(0xFFF0F4F8);
        TextView description = new TextView(context);
        description.setText(subtitle);
        description.setTextSize(11);
        description.setLineSpacing(AndroidUtilities.dp(1), 1.0f);
        description.setTextColor(0xFF9AAABD);
        labels.addView(name);
        LinearLayout.LayoutParams descLp = LayoutHelper.createLinear(-1, -2);
        descLp.topMargin = AndroidUtilities.dp(3);
        labels.addView(description, descLp);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch toggle = new Switch(context);
        toggle.setChecked(preferences.getBoolean(key, defaultValue));
        toggle.setOnCheckedChangeListener((button, checked) -> preferences.edit().putBoolean(key, checked).apply());
        row.addView(toggle, LayoutHelper.createLinear(-2, -2, Gravity.CENTER_VERTICAL, 8, 0, 0, 0));
        row.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
        parent.addView(row, LayoutHelper.createLinear(-1, -2));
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
        name.setTextColor(0xFFF0F4F8);
        TextView desc = new TextView(context);
        desc.setText(subtitle);
        desc.setTextSize(11);
        desc.setTextColor(0xFF9AAABD);
        labels.addView(name);
        labels.addView(desc);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView selected = new TextView(context);
        selected.setText(preferences.getString("chat_style", "normal").equals(value) ? "✓" : "");
        selected.setTextSize(20);
        selected.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        selected.setTextColor(0xFF62B6FF);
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
        name.setTextColor(0xFF70B8FF);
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
        info.setTextColor(0xFF9AAABD);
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
        divider.setBackgroundColor(0xFF293849);
        parent.addView(divider, LayoutHelper.createLinear(-1, 1));
    }

    private void showDeletedArchive() {
        if (!preferences.getBoolean("ghost_deleted", false)) {
            new android.app.AlertDialog.Builder(getParentActivity())
                    .setTitle("Архив выключен")
                    .setMessage("Включи «Архив удалённых сообщений». С этого момента ZenGram будет сохранять входящий текст, который успел получить до удаления.")
                    .setPositiveButton("Понятно", null)
                    .show();
            return;
        }
        try {
            JSONArray archive = new JSONArray(preferences.getString("deleted_messages_archive", "[]"));
            if (archive.length() == 0) {
                new android.app.AlertDialog.Builder(getParentActivity())
                        .setTitle("Архив пуст")
                        .setMessage("Новые входящие текстовые сообщения будут появляться здесь, если отправитель удалит их после доставки в ZenGram.")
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
                        .append("\nДиалог: ").append(item.optLong("dialog_id", 0))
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
        String name = getFileName(uri);
        String lower = name.toLowerCase(Locale.US);
        boolean riskyExtension = lower.endsWith(".apk") || lower.endsWith(".exe") || lower.endsWith(".dll")
                || lower.endsWith(".bat") || lower.endsWith(".cmd") || lower.endsWith(".scr")
                || lower.endsWith(".js") || lower.endsWith(".vbs") || lower.endsWith(".sh");
        String hash = "не удалось вычислить";
        String signature = "неизвестный тип";
        try (InputStream input = getParentActivity().getContentResolver().openInputStream(uri)) {
            if (input != null) {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[8192];
                int read;
                int total = 0;
                byte[] first = new byte[8];
                int firstCount = 0;
                while ((read = input.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                    if (firstCount < first.length) {
                        int copy = Math.min(read, first.length - firstCount);
                        System.arraycopy(buffer, 0, first, firstCount, copy);
                        firstCount += copy;
                    }
                    total += read;
                    if (total > 100 * 1024 * 1024) throw new Exception("Файл больше 100 МБ");
                }
                StringBuilder hex = new StringBuilder();
                for (byte b : digest.digest()) hex.append(String.format(Locale.US, "%02x", b));
                hash = hex.toString();
                if (firstCount >= 2 && first[0] == 'M' && first[1] == 'Z') signature = "Windows executable (MZ)";
                else if (firstCount >= 4 && first[0] == 0x7f && first[1] == 'E' && first[2] == 'L' && first[3] == 'F') signature = "ELF executable";
                else if (firstCount >= 4 && first[0] == 'P' && first[1] == 'K') signature = "ZIP/archive container";
                else if (firstCount >= 4 && first[0] == (byte) 0x89 && first[1] == 'P' && first[2] == 'N' && first[3] == 'G') signature = "PNG image";
            }
        } catch (Exception e) {
            scanResult.setText("Не удалось полностью проверить файл: " + e.getMessage());
            return;
        }
        String status = riskyExtension ? "ПОДОЗРИТЕЛЬНЫЙ ТИП ФАЙЛА" : "ЯВНЫХ ПРИЗНАКОВ ПО РАСШИРЕНИЮ НЕ НАЙДЕНО";
        scanResult.setText("Результат предварительной проверки\nФайл: " + name + "\nТип по сигнатуре: " + signature
                + "\nСтатус: " + status + "\nSHA-256: " + hash
                + "\n\nЭто не антивирусная проверка: отсутствие предупреждения не означает, что файл безопасен. Не открывай неизвестные вложения.");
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
