package org.telegram.ui.Components;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ZenGramFileScanDialog {
    private ZenGramFileScanDialog() { }

    public static void show(Context context, File file) {
        if (context == null || file == null || !file.isFile() || !file.canRead()) {
            new AlertDialog.Builder(context)
                    .setTitle("ZenGram Security")
                    .setMessage("Файл ещё не загружен или недоступен. Сначала открой или загрузи вложение, затем повтори проверку.")
                    .setPositiveButton("ОК", null).show();
            return;
        }
        final Handler main = new Handler(Looper.getMainLooper());
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(16), AndroidUtilities.dp(20), AndroidUtilities.dp(12));
        TextView status = new TextView(context);
        status.setText("Подготовка проверки…");
        status.setTextSize(14);
        status.setTextColor(0xFF26384C);
        content.addView(status);
        ProgressBar bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, AndroidUtilities.dp(8));
        bp.topMargin = AndroidUtilities.dp(14);
        content.addView(bar, bp);
        TextView percent = new TextView(context);
        percent.setText("0%");
        percent.setTextSize(12);
        percent.setTextColor(0xFF718197);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
        pp.topMargin = AndroidUtilities.dp(8);
        content.addView(percent, pp);
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("ZenGram Security")
                .setView(content)
                .setNegativeButton("Отменить", (d, w) -> cancelled.set(true))
                .setOnCancelListener(d -> cancelled.set(true))
                .create();
        dialog.show();
        new Thread(() -> {
            String report;
            try (FileInputStream input = new FileInputStream(file)) {
                long length = file.length();
                if (length > 250L * 1024L * 1024L) throw new Exception("Файл больше лимита 250 МБ");
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[32 * 1024];
                byte[] header = new byte[16];
                int headerCount = 0;
                long scanned = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    if (cancelled.get()) return;
                    digest.update(buffer, 0, read);
                    if (headerCount < header.length) {
                        int copy = Math.min(read, header.length - headerCount);
                        System.arraycopy(buffer, 0, header, headerCount, copy);
                        headerCount += copy;
                    }
                    scanned += read;
                    int value = length > 0 ? (int) Math.min(99, scanned * 100 / length) : 0;
                    final long current = scanned;
                    main.post(() -> {
                        if (!dialog.isShowing() || cancelled.get()) return;
                        bar.setProgress(value);
                        percent.setText(value + "%");
                        status.setText("Проверено " + formatSize(current) + " из " + formatSize(length));
                    });
                }
                StringBuilder hash = new StringBuilder();
                for (byte b : digest.digest()) hash.append(String.format(Locale.US, "%02x", b));
                String signature = signature(header, headerCount);
                String name = file.getName().toLowerCase(Locale.US);
                boolean executable = name.endsWith(".apk") || name.endsWith(".exe") || name.endsWith(".dll")
                        || name.endsWith(".bat") || name.endsWith(".cmd") || name.endsWith(".scr")
                        || name.endsWith(".js") || name.endsWith(".vbs") || name.endsWith(".sh");
                report = "Проверка завершена\nФайл: " + file.getName()
                        + "\nРазмер: " + formatSize(length)
                        + "\nСигнатура: " + signature
                        + "\nРасширение: " + (executable ? "исполняемый / потенциально рискованный формат" : "нет очевидно исполняемого расширения")
                        + "\nSHA-256: " + hash
                        + "\n\nПроверены доступность, размер, SHA-256 и начальная сигнатура. Код не запускался. Это локальный анализ структуры, а не полноценный антивирус: эвристическая проверка и сверка с базой угроз не выполняются.";
            } catch (Exception e) {
                report = "Проверка не завершена: " + e.getMessage();
            }
            final String result = report;
            main.post(() -> {
                if (cancelled.get()) return;
                if (dialog.isShowing()) dialog.dismiss();
                new AlertDialog.Builder(context).setTitle("Отчёт ZenGram Security")
                        .setMessage(result).setPositiveButton("Закрыть", null).show();
            });
        }, "ZenGram-FileScan").start();
    }

    private static String signature(byte[] b, int n) {
        if (n >= 2 && b[0] == 'M' && b[1] == 'Z') return "Windows PE / DOS executable";
        if (n >= 4 && b[0] == 0x7f && b[1] == 'E' && b[2] == 'L' && b[3] == 'F') return "ELF executable";
        if (n >= 4 && b[0] == 'P' && b[1] == 'K') return "ZIP / APK / Office container";
        if (n >= 4 && b[0] == (byte) 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "PNG image";
        if (n >= 3 && b[0] == (byte) 0xff && b[1] == (byte) 0xd8 && b[2] == (byte) 0xff) return "JPEG image";
        if (n >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F') return "PDF document";
        return "unknown / text";
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1024 * 1024) return String.format(Locale.getDefault(), "%.1f КБ", bytes / 1024.0);
        return String.format(Locale.getDefault(), "%.1f МБ", bytes / (1024.0 * 1024.0));
    }
}
