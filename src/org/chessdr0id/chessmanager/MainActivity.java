package org.chessdr0id.chessmanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private static final String INFO_PATH = "/system/chessdr0id/info.env";
    private static final String WALLPAPER_PATH = "/system/chessdr0id/wallpaper.jpg";
    private static final String WEBSITE = "https://chessdr0id.github.io/";

    private static final int COLOR_BG = 0xFF0B1210;
    private static final int COLOR_CARD = 0xFF14201B;
    private static final int COLOR_CARD_ALT = 0xFF1A2A23;
    private static final int COLOR_TEXT = 0xFFE8F0EA;
    private static final int COLOR_MUTED = 0xFF93A89C;
    private static final int COLOR_PRIMARY = 0xFFA8F06B;
    private static final int COLOR_ON_PRIMARY = 0xFF10200A;
    private static final int COLOR_STROKE = 0xFF2A3D34;
    private static final int COLOR_WARN = 0xFFFFB74D;
    private static final int COLOR_STATUS_BG = 0x332A3D34;
    private static final int COLOR_STATUS_OK_BG = 0x332A4A1C;
    private static final int COLOR_STATUS_WARN_BG = 0x33FFB74D;

    private final Map<String, String> info = new LinkedHashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(COLOR_BG);
        getWindow().setNavigationBarColor(COLOR_BG);
        loadInfo();
        setContentView(buildContent());
        checkRoot();
    }

    private View buildContent() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(COLOR_BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        scroll.addView(root);

        TextView eyebrow = text("CHESSDR0ID / SYSTEM APP", 11, COLOR_PRIMARY, "monospace", true);
        eyebrow.setLetterSpacing(0.12f);
        root.addView(eyebrow);

        TextView title = text("ChessManager", 34, COLOR_TEXT, "sans-serif-medium", true);
        title.setPadding(0, dp(6), 0, 0);
        root.addView(title);

        TextView subtitle = text(getString(R.string.app_tagline), 14, COLOR_MUTED, "sans-serif", false);
        subtitle.setPadding(0, dp(6), 0, 0);
        root.addView(subtitle);

        statusView = text(getString(R.string.status_checking), 12, COLOR_MUTED, "monospace", false);
        statusView.setPadding(dp(10), dp(6), dp(10), dp(6));
        statusView.setBackground(rounded(COLOR_STATUS_BG, dp(999), 0, 0));
        LinearLayout.LayoutParams statusParams =
            new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.setMargins(0, dp(16), 0, 0);
        root.addView(statusView, statusParams);

        root.addView(card("device", deviceRows()));
        root.addView(card("package", packageRows()));

        TextView actions = text("ACTIONS", 11, COLOR_PRIMARY, "monospace", true);
        actions.setLetterSpacing(0.12f);
        actions.setPadding(0, dp(24), 0, dp(2));
        root.addView(actions);

        root.addView(actionButton("Apply system wallpaper", true, this::applyWallpaper));
        root.addView(actionButton("Toggle ADB", false, this::toggleAdb));
        root.addView(actionButton("Toggle ADB over Wi-Fi", false, this::toggleAdbWifi));
        root.addView(actionButton("Reboot", false,
            () -> confirm("Reboot device?", "The device will reboot.", () -> runRoot("reboot", "rebooting…"))));
        root.addView(actionButton("Power off", false,
            () -> confirm("Power off device?", "The device will power off.", () -> runRoot("reboot -p", "powering off…"))));
        root.addView(actionButton("About ChessManager", false, this::showAbout));

        TextView footer = text("chessdr0id.github.io", 12, COLOR_PRIMARY, "monospace", false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(22), 0, 0);
        footer.setOnClickListener(view -> openWebsite());
        root.addView(footer);

        TextView footerNote = text("ChessManager is part of chessdr0id.", 11, COLOR_MUTED, "sans-serif", false);
        footerNote.setGravity(Gravity.CENTER);
        footerNote.setPadding(0, dp(4), 0, 0);
        root.addView(footerNote);

        return scroll;
    }

    private String[][] deviceRows() {
        return new String[][] {
            {"device", value("CHESSDROID_DEVICE_NAME", Build.MODEL)},
            {"codename", value("CHESSDROID_DEVICE", "unknown")},
            {"android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"},
            {"build", value("CHESSDROID_BUILD_ID", "unknown")},
            {"date", value("CHESSDROID_BUILD_DATE", "unknown")},
            {"wallpaper", new File(WALLPAPER_PATH).isFile() ? "bundled" : "missing"}
        };
    }

    private String[][] packageRows() {
        return new String[][] {
            {"version", value("CHESSDROID_VERSION", "unknown")},
            {"codename", value("CHESSDROID_CODENAME", "none")},
            {"arch", value("CHESSDROID_ARCH", "unknown")},
            {"sdk", value("CHESSDROID_MIN_SDK", "?") + " – " + value("CHESSDROID_MAX_SDK", "?")},
            {"theme", "1".equals(value("CHESSDROID_THEME", "0")) ? "enabled" : "disabled"},
            {"apps", value("CHESSDROID_EXTRA_APPS", "0")},
            {"overlays", value("CHESSDROID_OVERLAYS", "0")},
            {"f-droid", "1".equals(value("CHESSDROID_FDROID", "0")) ? "included" : "not included"}
        };
    }

    private LinearLayout card(String title, String[][] rows) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(14));
        card.setBackground(rounded(COLOR_CARD, dp(20), COLOR_STROKE, dp(1)));

        LinearLayout.LayoutParams cardParams =
            new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, dp(18), 0, 0);
        card.setLayoutParams(cardParams);

        TextView heading = text(title.toUpperCase(), 11, COLOR_PRIMARY, "monospace", true);
        heading.setLetterSpacing(0.08f);
        card.addView(heading);

        for (String[] row : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout.LayoutParams lineParams =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lineParams.setMargins(0, dp(10), 0, 0);
            line.setLayoutParams(lineParams);

            TextView label = text(row[0], 12, COLOR_MUTED, "sans-serif", false);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView value = text(row[1], 13, COLOR_TEXT, "sans-serif-medium", false);
            value.setGravity(Gravity.END);
            value.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);

            line.addView(label);
            line.addView(value);
            card.addView(line);
        }

        return card;
    }

    private Button actionButton(String label, boolean primary, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(primary ? COLOR_ON_PRIMARY : COLOR_TEXT);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setBackground(rounded(
            primary ? COLOR_PRIMARY : COLOR_CARD_ALT,
            dp(16),
            primary ? 0 : COLOR_STROKE,
            primary ? 0 : dp(1)));
        button.setPadding(dp(16), dp(12), dp(16), dp(12));
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setElevation(0);
        button.setStateListAnimator(null);
        button.setOnClickListener(view -> action.run());

        LinearLayout.LayoutParams buttonParams =
            new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonParams.setMargins(0, dp(8), 0, 0);
        button.setLayoutParams(buttonParams);

        return button;
    }

    private TextView text(String value, float size, int color, String family, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(family, bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setLineSpacing(dp(2), 1f);
        return view;
    }

    private GradientDrawable rounded(int fill, int radius, int strokeColor, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        if (strokeWidth > 0) {
            drawable.setStroke(strokeWidth, strokeColor);
        }
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void loadInfo() {
        info.clear();
        File file = new File(INFO_PATH);
        if (!file.isFile()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0 || line.startsWith("#")) {
                    continue;
                }
                int separator = line.indexOf('=');
                if (separator <= 0) {
                    continue;
                }
                info.put(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
            }
        } catch (Exception ignored) {
        }
    }

    private String value(String key, String fallback) {
        String result = info.get(key);
        return result == null || result.length() == 0 ? fallback : result;
    }

    private void checkRoot() {
        new Thread(() -> {
            final boolean root = exec(new String[] {"su", "-c", "id"}) != null;
            handler.post(() -> {
                if (root) {
                    setStatus(getString(R.string.status_root), COLOR_PRIMARY, COLOR_STATUS_OK_BG);
                } else {
                    setStatus(getString(R.string.status_no_root), COLOR_WARN, COLOR_STATUS_WARN_BG);
                }
            });
        }).start();
    }

    private void setStatus(String message, int color, int background) {
        if (statusView == null) {
            return;
        }
        statusView.setText(message);
        statusView.setTextColor(color);
        statusView.setBackground(rounded(background, dp(999), 0, 0));
    }

    private void applyWallpaper() {
        if (!new File(WALLPAPER_PATH).isFile()) {
            toast("wallpaper not found");
            return;
        }

        new Thread(() -> {
            try {
                Bitmap bitmap = BitmapFactory.decodeFile(WALLPAPER_PATH);
                if (bitmap == null) {
                    throw new Exception("decode failed");
                }
                WallpaperManager.getInstance(MainActivity.this).setBitmap(bitmap);
                handler.post(() -> toast("wallpaper applied"));
            } catch (Exception error) {
                handler.post(() -> toast("could not apply wallpaper"));
            }
        }).start();
    }

    private void toggleAdb() {
        new Thread(() -> {
            String current = exec(new String[] {"su", "-c", "settings get global adb_enabled"});
            if (current == null) {
                handler.post(() -> toast("root required"));
                return;
            }
            boolean enabled = "1".equals(current.trim());
            String result = exec(new String[] {
                "su", "-c", "settings put global adb_enabled " + (enabled ? "0" : "1")
            });
            handler.post(() -> toast(result == null
                ? "could not change ADB"
                : (enabled ? "ADB disabled" : "ADB enabled")));
        }).start();
    }

    private void toggleAdbWifi() {
        new Thread(() -> {
            String port = exec(new String[] {"su", "-c", "getprop service.adb.tcp.port"});
            if (port == null) {
                handler.post(() -> toast("root required"));
                return;
            }
            boolean enabled = "5555".equals(port.trim());
            String command = enabled
                ? "setprop service.adb.tcp.port -1; setprop persist.adb.tcp.port -1; stop adbd; start adbd"
                : "setprop service.adb.tcp.port 5555; setprop persist.adb.tcp.port 5555; stop adbd; start adbd";
            String result = exec(new String[] {"su", "-c", command});
            handler.post(() -> toast(result == null
                ? "could not change ADB over Wi-Fi"
                : (enabled ? "ADB over Wi-Fi disabled" : "ADB over Wi-Fi enabled on port 5555")));
        }).start();
    }

    private void runRoot(String command, String successMessage) {
        new Thread(() -> {
            String result = exec(new String[] {"su", "-c", command});
            handler.post(() -> toast(result == null ? "root required or command failed" : successMessage));
        }).start();
    }

    private String exec(String[] command) {
        Process process = null;
        BufferedReader reader = null;
        try {
            process = Runtime.getRuntime().exec(command);
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
            }
            int code = process.waitFor();
            return code == 0 ? output.toString().trim() : null;
        } catch (Exception error) {
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
            if (process != null) {
                process.destroy();
            }
        }
    }

    private void confirm(String title, String message, Runnable action) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue", (dialog, which) -> action.run())
            .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
            .setTitle("ChessManager")
            .setMessage("Version " + appVersion()
                + "\nchessdr0id " + value("CHESSDROID_VERSION", "unknown")
                + "\n\n" + WEBSITE)
            .setNegativeButton("Close", null)
            .setPositiveButton("Website", (dialog, which) -> openWebsite())
            .show();
    }

    private String appVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception error) {
            return "1.0";
        }
    }

    private void openWebsite() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(WEBSITE)));
        } catch (Exception error) {
            toast("no browser available");
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
