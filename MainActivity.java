package com.example.phantomstyle;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.security.MessageDigest;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.List;

public class MainActivity extends Activity {
    private static final long DAY = 24L * 60L * 60L * 1000L;
    private SharedPreferences prefs;
    private int[] th;
    private String pendingPkg = null;

    /** SHA-256 хэши одноразовых ключей (1 день каждый) и постоянного ключа INSURACE. */
    private static final String PERMANENT_HASH = "2ac55c92d4a6d361adb5ca4c27d7ddba1c7812be9e3c0b9f7e7bf89ce98e192a";
    private static final String[] KEY_HASHES = {
        "062cceb5eb9ec3e9c4441b6861a90b0ec9b905f5aef9245670ecdcc119450f91",
        "d3a4c9c1554e9b752704c868705a8253a30e7fa28f42938e5edbc4342267d84c",
        "71307e87c49d4c29fcfe13a89f6e0cc20a009ffdc544b2b3893178924c03279c",
        "598a091e08bf602fb1809807359693c6357bfdfabf089accd10dffdd56e52907",
        "6f3db822ee0516abb1f0d296cb44970ee2d2b80b102d9aba47ea1316a436f814",
        "31860f2f173e1158dc4402ac33ec39ffc3f522ccf610c3b8d8f513b1226ff6da",
        "a1f5b015ca3ce53eeed2111d8e58aa87a52a06610fa1068d19a195fe53e17b42",
        "01bc51585a07b308ecb6087f5f49cb988b9c8bf49f481f43cafe809e1cb2bf1e",
        "022b36707e1903627e277dae474ef58aeded1a5f0f51f3930446eb9dc38797d2",
        "8b59a81f82582d57477894e0ea56bc4dd635948d7b1061791666d64daa697429"
    };

    private static String sha(String s) {
        try {
            byte[] b = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /** 0 — неверный ключ, -1 — уже использован, иначе длительность в мс. */
    private long durationFor(String raw) {
        String hash = sha(raw.trim().toUpperCase(Locale.ROOT));
        if (hash.equals(PERMANENT_HASH)) return DAY;
        for (String k : KEY_HASHES) {
            if (k.equals(hash)) {
                Set<String> used = prefs.getStringSet("used", new HashSet<String>());
                return used.contains(hash) ? -1 : DAY;
            }
        }
        return 0;
    }

    private void markUsed(String raw) {
        String hash = sha(raw.trim().toUpperCase(Locale.ROOT));
        if (hash.equals(PERMANENT_HASH)) return;
        Set<String> used = new HashSet<String>(prefs.getStringSet("used", new HashSet<String>()));
        used.add(hash);
        prefs.edit().putStringSet("used", used).apply();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("license", MODE_PRIVATE);
        showHome();
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingPkg != null && (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this))) {
            String p = pendingPkg;
            pendingPkg = null;
            launchGame(p);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        int st = Themes.styleIndex(this);
        d.setColor(st == 2 ? Color.argb(200, Color.red(color), Color.green(color), Color.blue(color)) : color);
        d.setCornerRadius(dp(st == 1 ? 3 : (st == 2 ? radius + 6 : radius)));
        d.setStroke(st == 3 ? 4 : 1, th[Themes.ACCENT]);
        return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setPadding(0, dp(3), 0, dp(3));
        return v;
    }

    private LinearLayout base() {
        th = Themes.get(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(16));
        root.setBackgroundColor(th[Themes.BG]);
        return root;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setAllCaps(false);
        b.setTextColor(th[Themes.BTN]);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackground(shape(th[Themes.ACCENT], 14));
        return b;
    }

    private void card(LinearLayout parent, View child) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(shape(th[Themes.PANEL], 16));
        box.addView(child);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(10), 0, 0);
        parent.addView(box, lp);
    }

    private static final String TG = "@KREFAUND";

    private void openTelegram() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/KREFAUND")));
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть Telegram: " + TG, Toast.LENGTH_LONG).show();
        }
    }

    private void copyTelegram() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("telegram", TG));
        Toast.makeText(this, "Скопировано: " + TG, Toast.LENGTH_SHORT).show();
    }

    private void shopCard(LinearLayout root) {
        card(root, label("✦ ПОКУПКА КЛЮЧЕЙ", 15, th[Themes.ACCENT], true));
        card(root, label("Создатель в Telegram: " + TG
            + "\\nКлючи на 1 день. Пиши в личные сообщения.", 13, th[Themes.TEXT], false));

        Button open = button("ОТКРЫТЬ TELEGRAM  •  " + TG);
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTelegram(); }
        });
        card(root, open);

        Button copy = button("СКОПИРОВАТЬ TELEGRAM  •  " + TG);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { copyTelegram(); }
        });
        card(root, copy);
    }

    private boolean active() {
        return prefs.getLong("expires", 0) > System.currentTimeMillis();
    }

    private void showHome() {
        LinearLayout root = base();
        TextView title = label("INSURACE OXIDE", 25, th[Themes.TEXT], true);
        title.setLetterSpacing(0.06f);
        root.addView(title);
        root.addView(label("MOBILE CONTROL PANEL  •  BUILD 5.2", 10, th[Themes.MUTED], false));

        String info;
        if (active()) {
            long left = prefs.getLong("expires", 0) - System.currentTimeMillis();
            long h = left / 3600000L, m = (left / 60000L) % 60;
            info = "● ЛИЦЕНЗИЯ АКТИВНА\nКлюч: " + prefs.getString("key", "")
                + "\nДо: " + DateFormat.getDateTimeInstance().format(new Date(prefs.getLong("expires", 0)))
                + "\nОсталось: " + h + " ч " + m + " мин";
        } else {
            info = "● ТРЕБУЕТСЯ АКТИВАЦИЯ\nВведи ключ, чтобы открыть запуск.";
        }
        card(root, label(info, 14, active() ? th[Themes.ACCENT] : th[Themes.TEXT], true));

        Button launch = button("Запустить");
        launch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!active()) {
                    Toast.makeText(MainActivity.this, "Сначала активируй ключ", Toast.LENGTH_SHORT).show();
                    showLicense();
                } else {
                    showAppPicker();
                }
            }
        });
        card(root, launch);

        Button license = button("Ввести ключ");
        license.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showLicense(); }
        });
        card(root, license);

        Button theme = button("Тема лаунчера: " + Themes.NAMES[Themes.index(this)]);
        theme.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Themes.next(MainActivity.this);
                showHome();
            }
        });
        card(root, theme);

        Button styleBtn = button("Стиль интерфейса: " + Themes.STYLE_NAMES[Themes.styleIndex(this)]);
        styleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Themes.nextStyle(MainActivity.this);
                showHome();
            }
        });
        card(root, styleBtn);

        Button stop = button("Закрыть плавающее окно");
        stop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                stopService(new Intent(MainActivity.this, FloatingMenuService.class));
                Toast.makeText(MainActivity.this, "Плавающее окно закрыто", Toast.LENGTH_SHORT).show();
            }
        });
        card(root, stop);

        // Telegram purchase/contact actions are deliberately separated and anchored at the bottom.
        shopCard(root);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(th[Themes.BG]);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void showAppPicker() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(main, 0);
        final List<String[]> apps = new ArrayList<>();
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            apps.add(new String[]{ri.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, new Comparator<String[]>() {
            @Override public int compare(String[] a, String[] b) {
                return a[0].compareToIgnoreCase(b[0]);
            }
        });
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i)[0];
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Выбери игру")
            .setItems(names, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int i) {
                    launchGame(apps.get(i)[1]);
                }
            })
            .setNegativeButton("Отмена", null)
            .show();
    }

    private void launchGame(String pkg) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            pendingPkg = pkg;
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
            Toast.makeText(this, "Разреши «Поверх других приложений» и вернись назад", Toast.LENGTH_LONG).show();
            return;
        }
        Intent service = new Intent(this, FloatingMenuService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        Intent li = getPackageManager().getLaunchIntentForPackage(pkg);
        if (li != null) {
            startActivity(li);
        } else {
            Toast.makeText(this, "Не удалось открыть приложение", Toast.LENGTH_SHORT).show();
        }
    }

    private void showLicense() {
        LinearLayout root = base();
        root.addView(label("АКТИВАЦИЯ КЛЮЧА", 22, th[Themes.TEXT], true));
        root.addView(label("Введи ключ доступа.\nНет ключа? Покупка у создателя: " + TG + " (Telegram).", 13, th[Themes.MUTED], false));
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextColor(th[Themes.TEXT]);
        input.setHintTextColor(th[Themes.MUTED]);
        input.setHint("Ключ");
        input.setPadding(dp(12), dp(8), dp(12), dp(8));
        input.setBackground(shape(th[Themes.PANEL], 12));
        root.addView(input);

        Button activate = button("Активировать");
        activate.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String k = input.getText().toString().trim();
                long d = durationFor(k);
                if (d < 0) {
                    Toast.makeText(MainActivity.this, "Ключ уже использован на этом устройстве", Toast.LENGTH_SHORT).show();
                } else if (d > 0) {
                    long end = System.currentTimeMillis() + d;
                    markUsed(k);
                    prefs.edit().putString("key", k).putLong("expires", end).apply();
                    Toast.makeText(MainActivity.this, "Ключ активирован", Toast.LENGTH_SHORT).show();
                    showHome();
                } else {
                    Toast.makeText(MainActivity.this, "Неверный ключ", Toast.LENGTH_SHORT).show();
                }
            }
        });
        card(root, activate);
        shopCard(root);
        Button back = button("Назад");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showHome(); }
        });
        card(root, back);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(th[Themes.BG]);
        scroll.addView(root);
        setContentView(scroll);
    }
}
