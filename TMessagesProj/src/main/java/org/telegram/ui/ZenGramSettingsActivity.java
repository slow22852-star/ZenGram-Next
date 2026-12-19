package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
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

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.InputStream;
import java.security.MessageDigest;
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
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));

        addHeader(context, "БЕЗОПАСНОСТЬ");
        addSwitch(context, "Режим безопасности", "Главный переключатель защиты ZenGram.", "security_enabled", true);
        addSwitch(context, "Проверять перед открытием", "Напоминать о проверке неизвестных вложений.", "warn_files", true);
        addButton(context, "Выбрать файл для проверки", v -> chooseFile());
        scanResult = new TextView(context);
        scanResult.setText("Проверка анализирует имя, тип и контрольную сумму файла. Это дополнительная проверка, не полноценный антивирус.");
        scanResult.setTextSize(13);
        scanResult.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        scanResult.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));
        scanResult.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        root.addView(scanResult, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 8));

        addHeader(context, "РЕЖИМ ПРИЗРАКА");
        addSwitch(context, "Режим призрака", "Включает выбранные ниже параметры приватности.", "ghost_enabled", false);
        addSwitch(context, "Предпочтение: скрыть прочтение", "Сохраняет локальную настройку. Само по себе не отключает серверные отметки прочтения.", "ghost_read", false);
        addSwitch(context, "Предпочтение: скрыть статус онлайн", "Для реального скрытия используй системные настройки конфиденциальности Telegram.", "ghost_online", false);
        addSwitch(context, "Предпочтение: скрыть набор текста", "Локальный переключатель; фактическое поведение зависит от протокола и пока не изменяется им.", "ghost_typing", false);
        addSwitch(context, "Визуальные функции Premium", "Локальное оформление без выдачи серверного Premium.", "premium_visual", true);
        addSwitch(context, "Архив удалённых сообщений", "Пока сохраняет только предпочтение. Перехват и архивирование удалённых сообщений ещё не реализованы.", "ghost_deleted", false);
        addButton(context, "Открыть системные настройки конфиденциальности", v -> presentSettingFragment(new PrivacySettingsActivity()));

        addHeader(context, "СТИЛЬ ОБЩЕНИЯ");
        addInfo(context, "Выбор сохраняется на устройстве. Он станет основой для оформления текстовых подсказок ZenGram; автоматическое изменение отправляемых сообщений пока не включено.");
        addChoice(context, "Деловой", "Формальная и аккуратная манера.", "business");
        addChoice(context, "Обычный", "Стандартный стиль по умолчанию.", "normal");
        addChoice(context, "Фембой", "Лёгкая игривая манера общения.", "femboy");

        addHeader(context, "ПРОКСИ");
        addInfo(context, "Прокси настраивается в Telegram: Настройки → Данные и память → Настройки прокси. Подключение через прокси меняет сетевой маршрут, но не гарантирует сокрытие всех данных о местоположении.");

        fragmentView = scroll;
        return fragmentView;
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

    private void addHeader(Context context, String title) {
        TextView view = new TextView(context);
        view.setText(title);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        view.setTextSize(13);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(20), AndroidUtilities.dp(4), AndroidUtilities.dp(8));
        root.addView(view, LayoutHelper.createLinear(-1, 38));
    }

    private void addInfo(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        view.setTextSize(13);
        view.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(12));
        view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        root.addView(view, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 8));
    }

    private void addButton(Context context, String title, View.OnClickListener listener) {
        Button button = new Button(context);
        button.setText(title);
        button.setOnClickListener(listener);
        root.addView(button, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 8));
    }

    private void addSwitch(Context context, String title, String subtitle, String key, boolean defaultValue) {
        LinearLayout row = new LinearLayout(getParentActivity());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(9), AndroidUtilities.dp(12), AndroidUtilities.dp(9));
        row.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        LinearLayout labels = new LinearLayout(getParentActivity());
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(getParentActivity());
        name.setText(title);
        name.setTextSize(16);
        name.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        TextView description = new TextView(getParentActivity());
        description.setText(subtitle);
        description.setTextSize(12);
        description.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        labels.addView(name);
        labels.addView(description);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch toggle = new Switch(getParentActivity());
        toggle.setChecked(preferences.getBoolean(key, defaultValue));
        toggle.setOnCheckedChangeListener((button, checked) -> preferences.edit().putBoolean(key, checked).apply());
        row.addView(toggle, LayoutHelper.createLinear(-2, -2, Gravity.CENTER_VERTICAL, 8, 0, 0, 0));
        row.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
        root.addView(row, LayoutHelper.createLinear(-1, -2));
        View divider = new View(getParentActivity());
        divider.setBackgroundColor(Theme.getColor(Theme.key_divider));
        root.addView(divider, LayoutHelper.createLinear(-1, 1));
    }

    private void addChoice(Context context, String title, String subtitle, String value) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        row.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(context);
        name.setText(title);
        name.setTextSize(16);
        name.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        TextView desc = new TextView(context);
        desc.setText(subtitle);
        desc.setTextSize(12);
        desc.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        labels.addView(name);
        labels.addView(desc);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView selected = new TextView(context);
        selected.setText(preferences.getString("chat_style", "normal").equals(value) ? "✓" : "");
        selected.setTextSize(20);
        selected.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        row.addView(selected);
        row.setOnClickListener(v -> {
            preferences.edit().putString("chat_style", value).apply();
            Toast.makeText(context, "Стиль: " + title, Toast.LENGTH_SHORT).show();
            if (root != null) {
                for (int i = 0; i < root.getChildCount(); i++) {
                    View child = root.getChildAt(i);
                    if (child instanceof LinearLayout && child.getTag() instanceof String) {
                        ((TextView) ((LinearLayout) child).getChildAt(1)).setText("");
                    }
                }
            }
            selected.setText("✓");
        });
        row.setTag(value);
        root.addView(row, LayoutHelper.createLinear(-1, -2));
        View divider = new View(context);
        divider.setBackgroundColor(Theme.getColor(Theme.key_divider));
        root.addView(divider, LayoutHelper.createLinear(-1, 1));
    }
}
