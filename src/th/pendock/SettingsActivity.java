package th.pendock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class SettingsActivity extends Activity {
    private static final int IMPORT_OFFLINE_MODEL = 41;
    private static final String SUPPORT_EMAIL = "gigabeat.is@gmail.com";
    private static final String KOFI_URL = "https://ko-fi.com/gigabeat89";
    private Appearance.Palette colors;
    private final ExecutorService updates = Executors.newSingleThreadExecutor();
    private final ExecutorService offlineModels = Executors.newSingleThreadExecutor();
    private LinearLayout offlineModelCard;
    private boolean installingOfflineModel;
    private TextView checkUpdateButton;
    private TextView updateStatus;
    private boolean checkingUpdate;
    private String installedVersion = "";
    private File pendingInstallApk;
    private AlertDialog downloadDialog;
    private AtomicBoolean activeDownloadCancel;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Appearance.localize(base));
    }

    @Override protected void onCreate(Bundle state) {
        setTheme(Appearance.isDark(this) ? R.style.AppThemeDark : R.style.AppTheme);
        super.onCreate(state);
        colors = Ui.colors(this);
        getWindow().setStatusBarColor(colors.background);
        getWindow().setNavigationBarColor(colors.background);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(colors.background);
        FrameLayout shell = new FrameLayout(this);
        scroll.addView(shell, new ScrollView.LayoutParams(-1, -2));
        LinearLayout page = Ui.column(this);
        int width = Math.min(getResources().getConfiguration().screenWidthDp, 780);
        shell.addView(page, new FrameLayout.LayoutParams(Ui.dp(this, width), -2, Gravity.CENTER_HORIZONTAL));
        int padding = Ui.dp(this, 18);
        page.setPadding(padding, padding, padding, padding * 2);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        int touchTarget = Ui.dp(this, 48);
        header.addView(Ui.iconAction(this, R.drawable.ic_back, R.string.back, this::finish),
                new LinearLayout.LayoutParams(touchTarget, touchTarget));
        TextView title = Ui.text(this, getString(R.string.settings), 23, colors.text, true);
        title.setPadding(Ui.dp(this, 12), 0, 0, 0);
        title.setAccessibilityHeading(true);
        header.addView(title);
        page.addView(header);
        add(page, aboutCard(), 14);

        LinearLayout preferences = card();
        addDropdown(preferences, R.string.theme, Appearance.THEME, Appearance.theme(this),
                new String[] {getString(R.string.theme_system), getString(R.string.theme_light), getString(R.string.theme_dark)},
                new String[] {Appearance.SYSTEM, Appearance.LIGHT, Appearance.DARK});
        View divider = new View(this);
        divider.setBackgroundColor(colors.border);
        preferences.addView(divider, new LinearLayout.LayoutParams(-1, Ui.dp(this, 1)));
        addDropdown(preferences, R.string.language, Appearance.LANGUAGE, Appearance.languagePref(this),
                new String[] {getString(R.string.theme_system), "ภาษาไทย", "English"},
                new String[] {Appearance.SYSTEM, "th", "en"});
        add(page, preferences, 14);
        add(page, ocrModelsCard(), 14);
        offlineModelCard = card();
        renderOfflineModelCard();
        add(page, offlineModelCard, 14);
        add(page, termsCard(), 14);
        add(page, diagnosticsCard(), 14);
        add(page, supportCard(Ui.dp(this, width) - 2 * padding), 14);
        add(page, contactCard(), 14);
        setContentView(scroll);
    }

    private LinearLayout aboutCard() {
        LinearLayout about = card();
        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher_ring);
        int size = Ui.dp(this, 56);
        brand.addView(logo, new LinearLayout.LayoutParams(size, size));
        LinearLayout label = Ui.column(this);
        label.setPadding(Ui.dp(this, 12), 0, 0, 0);
        label.addView(Ui.text(this, "PenDock", 20, colors.text, true));
        try {
            installedVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            label.addView(Ui.text(this, getString(R.string.app_version, installedVersion), 13, colors.muted, false));
        } catch (PackageManager.NameNotFoundException ignored) { }
        brand.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        about.addView(brand);
        add(about, Ui.text(this, getString(R.string.app_description), 14, colors.muted, false), 12);
        updateStatus = Ui.text(this, "", 13, colors.muted, false);
        updateStatus.setVisibility(View.GONE);
        add(about, updateStatus, 10);
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView guideButton = Ui.action(this, getString(R.string.user_guide), false,
                () -> startActivity(new Intent(this, GuideActivity.class)));
        actions.addView(guideButton, new LinearLayout.LayoutParams(-2, -2));
        checkUpdateButton = Ui.action(this, getString(R.string.check_updates), false, this::checkForUpdates);
        LinearLayout.LayoutParams updateParams = new LinearLayout.LayoutParams(-2, -2);
        updateParams.setMarginStart(Ui.dp(this, 8));
        actions.addView(checkUpdateButton, updateParams);
        add(about, actions, 12);
        return about;
    }

    private void checkForUpdates() {
        if (checkingUpdate || updates.isShutdown()) return;
        checkingUpdate = true;
        checkUpdateButton.setEnabled(false);
        checkUpdateButton.setText(R.string.checking_updates);
        updateStatus.setVisibility(View.GONE);
        String current = installedVersion;
        updates.execute(() -> {
            try {
                UpdateChecker.Release latest = UpdateChecker.fetchLatest(current);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    finishUpdateCheck();
                    if (UpdateChecker.isNewer(latest.version, current)) {
                        showUpdateDialog(latest);
                    } else {
                        updateStatus.setTextColor(colors.pick(0xff1b624e, 0xffa0e1c8));
                        updateStatus.setText(getString(R.string.update_up_to_date,
                                current.isEmpty() ? latest.version : current));
                        updateStatus.setVisibility(View.VISIBLE);
                    }
                });
            } catch (IOException | RuntimeException failure) {
                android.util.Log.w("PenDock", "Update check failed", failure);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    finishUpdateCheck();
                    updateStatus.setTextColor(colors.pick(0xffad293c, 0xffff9eaa));
                    updateStatus.setText(R.string.update_check_failed);
                    updateStatus.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void finishUpdateCheck() {
        checkingUpdate = false;
        checkUpdateButton.setEnabled(true);
        checkUpdateButton.setText(R.string.check_updates);
    }

    private void showUpdateDialog(UpdateChecker.Release release) {
        String current = installedVersion.isEmpty() ? "—" : installedVersion;
        StringBuilder message = new StringBuilder(
                getString(R.string.update_available_summary, current, release.version));
        if (!release.notes.isEmpty()) {
            message.append("\n\n").append(release.notes);
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.update_available_title)
                .setMessage(message.toString())
                .setNegativeButton(R.string.close, null);
        if (release.apkUrl != null) {
            dialog.setPositiveButton(R.string.update_install_apk, (d, which) -> startApkDownload(release));
            dialog.setNeutralButton(R.string.update_open_github, (d, which) -> openUrl(release.pageUrl));
        } else {
            dialog.setPositiveButton(R.string.update_open_github, (d, which) -> openUrl(release.pageUrl));
        }
        dialog.show();
    }

    private void startApkDownload(UpdateChecker.Release release) {
        if (updates.isShutdown()) return;
        if (activeDownloadCancel != null) activeDownloadCancel.set(true);
        if (downloadDialog != null && downloadDialog.isShowing()) downloadDialog.dismiss();

        AtomicBoolean cancelled = new AtomicBoolean(false);
        activeDownloadCancel = cancelled;

        LinearLayout box = Ui.column(this);
        int pad = Ui.dp(this, 22);
        box.setPadding(pad, Ui.dp(this, 16), pad, Ui.dp(this, 8));
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(true);
        bar.setMax(100);
        box.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        TextView status = Ui.text(this, getString(R.string.update_downloading_starting), 13, colors.muted, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = Ui.dp(this, 8);
        box.addView(status, sp);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(getString(R.string.update_downloading_title, release.version))
                .setView(box)
                .setCancelable(false)
                .setNegativeButton(android.R.string.cancel, (d, which) -> cancelled.set(true))
                .create();
        downloadDialog = dialog;
        dialog.show();

        String current = installedVersion;
        updates.execute(() -> {
            try {
                File apk = UpdateChecker.downloadApk(this, release, current, cancelled, (done, total) ->
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed() || cancelled.get()) return;
                            if (total > 0) {
                                int pct = (int) Math.min(100L, (done * 100L) / total);
                                bar.setIndeterminate(false);
                                bar.setProgress(pct);
                                status.setText(String.format(Locale.US, "%d%%  (%.1f / %.1f MB)",
                                        pct, done / 1048576.0, total / 1048576.0));
                            } else {
                                status.setText(String.format(Locale.US, "%.1f MB", done / 1048576.0));
                            }
                        }));
                runOnUiThread(() -> {
                    if (downloadDialog == dialog && dialog.isShowing()) dialog.dismiss();
                    if (isFinishing() || isDestroyed() || cancelled.get()) return;
                    launchApkInstall(apk);
                });
            } catch (IOException | RuntimeException err) {
                android.util.Log.w("PenDock", "APK download failed", err);
                runOnUiThread(() -> {
                    if (downloadDialog == dialog && dialog.isShowing()) dialog.dismiss();
                    if (isFinishing() || isDestroyed() || cancelled.get()) return;
                    updateStatus.setTextColor(colors.pick(0xffad293c, 0xffff9eaa));
                    updateStatus.setText(R.string.update_download_failed);
                    updateStatus.setVisibility(View.VISIBLE);
                    Toast.makeText(this, R.string.update_download_failed, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void launchApkInstall(File apkFile) {
        if (apkFile == null || !apkFile.isFile()) return;
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            pendingInstallApk = apkFile;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.update_install_permission_title)
                    .setMessage(R.string.update_install_permission_detail)
                    .setNegativeButton(R.string.close, (d, which) -> pendingInstallApk = null)
                    .setPositiveButton(R.string.update_install_permission_action, (d, which) -> {
                        try {
                            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + getPackageName())));
                        } catch (ActivityNotFoundException unavailable) {
                            pendingInstallApk = null;
                            Toast.makeText(this, R.string.update_install_failed, Toast.LENGTH_LONG).show();
                        }
                    })
                    .show();
            return;
        }
        pendingInstallApk = null;
        Uri contentUri = CircleShareProvider.uriFor(this, apkFile.getName());
        Intent install = new Intent(Intent.ACTION_VIEW);
        install.setDataAndType(contentUri, "application/vnd.android.package-archive");
        install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(install);
        } catch (ActivityNotFoundException | SecurityException err) {
            android.util.Log.w("PenDock", "Failed to start APK installer", err);
            Toast.makeText(this, R.string.update_install_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(this, R.string.browser_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingInstallApk != null && pendingInstallApk.isFile()
                && (Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls())) {
            File apk = pendingInstallApk;
            pendingInstallApk = null;
            launchApkInstall(apk);
        }
    }

    @Override protected void onDestroy() {
        if (activeDownloadCancel != null) activeDownloadCancel.set(true);
        if (downloadDialog != null && downloadDialog.isShowing()) downloadDialog.dismiss();
        updates.shutdownNow();
        offlineModels.shutdownNow();
        super.onDestroy();
    }

    private void addDropdown(LinearLayout preferences, int title, String key, String current,
            String[] labels, String[] values) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(this, 57));
        TextView label = Ui.text(this, getString(title), 16, colors.text, true);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        Spinner spinner = new Spinner(this, Spinner.MODE_DROPDOWN);
        spinner.setContentDescription(getString(title));
        spinner.setPopupBackgroundDrawable(Ui.border(this, colors.surface, 12, colors.border));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int selected = java.util.Arrays.asList(values).indexOf(current);
        spinner.setSelection(Math.max(0, selected));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == Math.max(0, selected)) return;
                Appearance.preferences(SettingsActivity.this).edit().putString(key, values[position]).apply();
                recreate();
            }

            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        int width = getResources().getConfiguration().screenWidthDp;
        row.addView(spinner, new LinearLayout.LayoutParams(Ui.dp(this, width < 400 ? 140 : 190), Ui.dp(this, 48)));
        preferences.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void renderOfflineModelCard() {
        LinearLayout card = offlineModelCard;
        card.removeAllViews();
        card.addView(heading(R.string.offline_translation_title));
        add(card, Ui.text(this, getString(R.string.offline_translation_description), 13, colors.muted, false), 6);

        boolean ready = OfflineTranslationPack.isReady(this);
        Switch enabled = new Switch(this);
        enabled.setText(R.string.offline_translation_enable);
        enabled.setTextColor(colors.text);
        enabled.setMinHeight(Ui.dp(this, 48));
        enabled.setEnabled(!installingOfflineModel);
        enabled.setChecked(ready && OfflineTranslationPack.enabled(this));
        enabled.setOnCheckedChangeListener((button, checked) -> {
            if (checked && !OfflineTranslationPack.isReady(this)) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.offline_translation_title)
                        .setMessage(R.string.offline_translation_download_prompt)
                        .setPositiveButton(R.string.ocr_download, (dialog, which) -> installOfflineModel(null))
                        .setNegativeButton(R.string.close, null)
                        .show();
                button.setChecked(false);
                return;
            }
            OfflineTranslationPack.setEnabled(this, checked);
        });
        add(card, enabled, 6);

        if (ready) {
            TextView defaultDirection = Ui.text(this, getString(R.string.offline_translation_direction),
                    14, colors.text, false);
            Spinner directions = new Spinner(this, Spinner.MODE_DROPDOWN);
            directions.setContentDescription(defaultDirection.getText());
            OfflineTranslationPack.Direction[] choices = OfflineTranslationPack.Direction.values();
            String[] labels = new String[choices.length];
            for (int i = 0; i < choices.length; i++) labels[i] = choices[i].label;
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            directions.setAdapter(adapter);
            directions.setSelection(OfflineTranslationPack.direction(this).ordinal());
            directions.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    OfflineTranslationPack.setDirection(SettingsActivity.this, choices[position]);
                }
                @Override public void onNothingSelected(AdapterView<?> parent) { }
            });
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(defaultDirection, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(directions, new LinearLayout.LayoutParams(-2, Ui.dp(this, 48)));
            add(card, row, 4);
        } else if (installingOfflineModel) {
            ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            progress.setIndeterminate(true);
            add(card, progress, 8);
            add(card, Ui.text(this, getString(R.string.offline_translation_installing), 13, colors.muted, false), 4);
        } else {
            add(card, Ui.action(this, getString(R.string.offline_translation_import), false, this::chooseOfflineModel), 6);
        }
        add(card, Ui.text(this, getString(R.string.offline_translation_import_guide), 13, colors.muted, false), 8);
        add(card, Ui.action(this, getString(R.string.offline_translation_releases), false, this::openModelRelease), 6);
    }

    private void chooseOfflineModel() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("*/*");
        try {
            startActivityForResult(picker, IMPORT_OFFLINE_MODEL);
        } catch (ActivityNotFoundException error) {
            Toast.makeText(this, R.string.offline_translation_import_error, Toast.LENGTH_LONG).show();
        }
    }

    private void openModelRelease() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(OfflineTranslationPack.RELEASE)));
        } catch (ActivityNotFoundException error) {
            Toast.makeText(this, OfflineTranslationPack.RELEASE, Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMPORT_OFFLINE_MODEL && resultCode == RESULT_OK && data != null && data.getData() != null) {
            installOfflineModel(data.getData());
        }
    }

    private void installOfflineModel(Uri document) {
        if (installingOfflineModel || offlineModels.isShutdown()) return;
        installingOfflineModel = true;
        renderOfflineModelCard();
        offlineModels.execute(() -> {
            boolean installed = false;
            try {
                if (document == null) {
                    OfflineTranslationPack.download(this);
                } else {
                    try (InputStream input = getContentResolver().openInputStream(document)) {
                        if (input == null) throw new IOException("Could not open language pack");
                        OfflineTranslationPack.install(this, input);
                    }
                }
                OfflineTranslationPack.setEnabled(this, true);
                installed = true;
            } catch (IOException | SecurityException error) {
                android.util.Log.w("PenDock", "Offline translation pack setup failed", error);
            }
            final boolean success = installed;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                installingOfflineModel = false;
                renderOfflineModelCard();
                Toast.makeText(this, success ? R.string.offline_translation_ready
                        : R.string.offline_translation_import_error, Toast.LENGTH_LONG).show();
            });
        });
    }

    private LinearLayout ocrModelsCard() {
        LinearLayout card = card();
        card.addView(heading(R.string.ocr_models_title));
        add(card, Ui.text(this, getString(R.string.ocr_models_intro), 13, colors.muted, false), 6);

        // Default target language dropdown
        LinearLayout langRow = new LinearLayout(this);
        langRow.setGravity(Gravity.CENTER_VERTICAL);
        langRow.setMinimumHeight(Ui.dp(this, 52));
        langRow.addView(Ui.text(this, getString(R.string.ocr_target_language), 15, colors.text, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        Spinner targetSpinner = new Spinner(this, Spinner.MODE_DROPDOWN);
        targetSpinner.setPopupBackgroundDrawable(Ui.border(this, colors.surface, 12, colors.border));
        Locale displayLocale = getResources().getConfiguration().getLocales().get(0);
        String[] languageNames = new String[GoogleTranslator.TARGET_CODES.length];
        for (int i = 0; i < languageNames.length; i++) {
            languageNames[i] = GoogleTranslator.languageName(GoogleTranslator.TARGET_CODES[i], displayLocale);
        }
        ArrayAdapter<String> targetAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, languageNames);
        targetAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        targetSpinner.setAdapter(targetAdapter);
        String curTarget = OcrModelManager.targetLang(this);
        int selIdx = Math.max(0, java.util.Arrays.asList(GoogleTranslator.TARGET_CODES).indexOf(curTarget));
        targetSpinner.setSelection(selIdx);
        targetSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                OcrModelManager.setTargetLang(SettingsActivity.this, GoogleTranslator.TARGET_CODES[position]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        langRow.addView(targetSpinner, new LinearLayout.LayoutParams(Ui.dp(this, 130), Ui.dp(this, 44)));
        add(card, langRow, 8);

        TextView storageLabel = Ui.text(this, "", 12, colors.muted, false);
        add(card, storageLabel, 4);

        LinearLayout list = Ui.column(this);
        add(card, list, 8);

        Runnable[] rebuild = new Runnable[1];
        boolean[] busy = {false};
        rebuild[0] = () -> {
            long totalBytes = OcrModelManager.totalInstalledBytes(this);
            storageLabel.setText(getString(R.string.ocr_storage_used, OcrModelManager.formatMb(totalBytes)));
            storageLabel.setVisibility(totalBytes > 0 ? View.VISIBLE : View.GONE);
            list.removeAllViews();
            for (OcrModelManager.Pack pack : OcrModelManager.Pack.values()) {
                if (pack != pack.model) continue;
                boolean ready = OcrModelManager.isPackReady(this, pack);
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
                row.setBackground(Ui.border(this, colors.rail, 12, colors.border));

                LinearLayout info = Ui.column(this);
                String title;
                if (pack == OcrModelManager.Pack.MS) {
                    java.util.StringJoiner names = new java.util.StringJoiner(", ");
                    for (OcrModelManager.Pack language : OcrModelManager.Pack.values()) {
                        if (language.model == pack) {
                            names.add(GoogleTranslator.languageName(language.languageCode(), displayLocale));
                        }
                    }
                    title = getString(pack.labelRes, names.toString());
                } else {
                    title = getString(pack.labelRes);
                }
                info.addView(Ui.text(this, title, 14, colors.text, true));
                long bytes = ready ? OcrModelManager.packInstalledBytes(this, pack)
                        : OcrModelManager.estimatedDownloadBytes(this, pack);
                TextView detail = Ui.text(this,
                        (ready ? getString(R.string.ocr_installed) + " · " : "")
                                + OcrModelManager.formatMb(bytes),
                        12, colors.muted, false);
                info.addView(detail);
                row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));

                TextView btn = Ui.action(this,
                        getString(ready ? R.string.ocr_delete : R.string.ocr_download), !ready, () -> { });
                btn.setOnClickListener(v -> {
                    if (busy[0] || updates.isShutdown()) return;
                    busy[0] = true;
                    btn.setEnabled(false);
                    btn.setText(ready ? getString(R.string.ocr_deleting) : getString(R.string.ocr_downloading, 0));
                    updates.execute(() -> {
                        try {
                            // Honour the displayed action even if another window just installed the pack.
                            if (ready) {
                                OcrModelManager.deletePack(this, pack);
                            } else {
                                OcrModelManager.downloadPack(this, pack, (pct, done, total) ->
                                    runOnUiThread(() -> {
                                        if (!isFinishing() && !isDestroyed()) {
                                            btn.setText(getString(R.string.ocr_downloading, pct));
                                        }
                                    }));
                            }
                            runOnUiThread(() -> {
                                busy[0] = false;
                                if (!isFinishing() && !isDestroyed()) rebuild[0].run();
                            });
                        } catch (Exception err) {
                            android.util.Log.w("PenDock", "OCR model update failed", err);
                            runOnUiThread(() -> {
                                busy[0] = false;
                                if (!isFinishing() && !isDestroyed()) {
                                    Toast.makeText(this, ready ? R.string.ocr_delete_failed
                                            : R.string.ocr_download_failed, Toast.LENGTH_LONG).show();
                                    rebuild[0].run();
                                }
                            });
                        }
                    });
                });
                row.addView(btn, new LinearLayout.LayoutParams(-2, -2));

                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                if (list.getChildCount() > 0) rp.topMargin = Ui.dp(this, 8);
                list.addView(row, rp);
            }
        };
        rebuild[0].run();
        return card;
    }

    private LinearLayout termsCard() {
        LinearLayout terms = card();
        terms.addView(heading(R.string.terms_title));
        term(terms, R.string.terms_use, R.string.terms_use_detail);
        term(terms, R.string.terms_license, R.string.terms_license_detail);
        term(terms, R.string.terms_compatibility, R.string.terms_compatibility_detail);
        term(terms, R.string.terms_data, R.string.terms_data_detail);
        add(terms, Ui.text(this, getString(R.string.terms_contact_detail), 14, colors.muted, false), 10);
        TextView notices = Ui.action(this, getString(R.string.license_action), false, this::showLicense);
        notices.setBackground(Ui.pressable(this, colors.surface, 12, colors.surface));
        add(terms, notices, 9);
        return terms;
    }

    private void showLicense() {
        StringBuilder license = new StringBuilder();
        try (InputStreamReader reader = new InputStreamReader(
                getResources().openRawResource(R.raw.pendock_license), StandardCharsets.UTF_8)) {
            char[] buffer = new char[1024];
            int length;
            while ((length = reader.read(buffer)) != -1) {
                license.append(buffer, 0, length);
            }
        } catch (IOException unavailable) {
            Toast.makeText(this, R.string.license_unavailable, Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle(R.string.license_action)
                .setMessage(license.toString().trim()).setPositiveButton(R.string.close, null).show();
    }

    private LinearLayout diagnosticsCard() {
        LinearLayout box = card();
        box.addView(heading(R.string.diag_title));
        add(box, Ui.text(this, getString(R.string.diag_detail), 13, colors.muted, false), 6);
        add(box, Ui.action(this, getString(R.string.diag_open), false, this::showDiagnosticsDialog), 12);
        return box;
    }

    private void showDiagnosticsDialog() {
        java.util.List<String> probeEvents = new java.util.ArrayList<>();
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US);

        LinearLayout panel = Ui.column(this);
        int pad = Ui.dp(this, 18);
        panel.setPadding(pad, pad, pad, pad);
        panel.setBackground(Ui.shape(this, colors.background, 18));

        panel.addView(Ui.text(this, getString(R.string.diag_title), 19, colors.text, true));

        TextView probeBanner = Ui.text(this, getString(R.string.diag_probe_waiting), 13, colors.accent, true);
        probeBanner.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        probeBanner.setBackground(Ui.border(this, colors.accentWash, 12, colors.accent));
        LinearLayout.LayoutParams bannerP = new LinearLayout.LayoutParams(-1, -2);
        bannerP.topMargin = Ui.dp(this, 10);
        panel.addView(probeBanner, bannerP);

        ScrollView logScroll = new ScrollView(this);
        logScroll.setBackground(Ui.border(this, colors.surface, 12, colors.border));
        logScroll.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        TextView logText = Ui.text(this, "", 11, colors.text, false);
        logText.setTypeface(android.graphics.Typeface.MONOSPACE);
        logText.setTextIsSelectable(true);
        logScroll.addView(logText, new ScrollView.LayoutParams(-1, -2));
        LinearLayout.LayoutParams scrollP = new LinearLayout.LayoutParams(-1, 0, 1);
        scrollP.topMargin = Ui.dp(this, 10);
        panel.addView(logScroll, scrollP);

        Runnable refreshLog = () -> {
            String report = DiagLog.buildReport(SettingsActivity.this, probeEvents);
            logText.setText(report);
        };
        refreshLog.run();

        java.util.function.Consumer<String> recordProbe = summary -> runOnUiThread(() -> {
            String stamp = fmt.format(new java.util.Date()) + " " + summary;
            probeEvents.add(stamp);
            if (probeEvents.size() > 30) probeEvents.remove(0);
            probeBanner.setText(getString(R.string.diag_probe_detected, summary));
            probeBanner.setTextColor(colors.pick(0xff1b624e, 0xffa0e1c8));
            probeBanner.setBackground(Ui.border(this,
                    colors.pick(0xffe2f1e9, 0xff23443e), 12,
                    colors.pick(0xff1b624e, 0xffa0e1c8)));
            refreshLog.run();
        });

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        LinearLayout.LayoutParams footP = new LinearLayout.LayoutParams(-1, -2);
        footP.topMargin = Ui.dp(this, 12);

        TextView copyBtn = Ui.action(this, getString(R.string.diag_copy), false, () -> {
            String report = DiagLog.buildReport(SettingsActivity.this, probeEvents);
            android.content.ClipboardManager cm = getSystemService(android.content.ClipboardManager.class);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("PenDock Diagnostics", report));
                Toast.makeText(this, R.string.diag_copied, Toast.LENGTH_SHORT).show();
            }
        });
        footer.addView(copyBtn, new LinearLayout.LayoutParams(-2, -2));

        TextView shareBtn = Ui.action(this, getString(R.string.diag_share), false, () -> {
            String report = DiagLog.buildReport(SettingsActivity.this, probeEvents);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_EMAIL, new String[] {SUPPORT_EMAIL});
            send.putExtra(Intent.EXTRA_SUBJECT, "PenDock Diagnostics (" + android.os.Build.MODEL + ")");
            send.putExtra(Intent.EXTRA_TEXT, report);
            try {
                startActivity(Intent.createChooser(send, getString(R.string.diag_share)));
            } catch (ActivityNotFoundException ignored) { }
        });
        LinearLayout.LayoutParams shareP = new LinearLayout.LayoutParams(-2, -2);
        shareP.setMarginStart(Ui.dp(this, 8));
        footer.addView(shareBtn, shareP);

        TextView emailBtn = Ui.action(this, getString(R.string.diag_email), true, () -> {
            String report = DiagLog.buildReport(SettingsActivity.this, probeEvents);
            String subject = "PenDock Diagnostics (" + android.os.Build.MODEL + ")";
            Uri mailUri = Uri.parse("mailto:" + SUPPORT_EMAIL
                    + "?subject=" + Uri.encode(subject)
                    + "&body=" + Uri.encode(report));
            Intent mail = new Intent(Intent.ACTION_SENDTO, mailUri);
            try {
                startActivity(mail);
            } catch (ActivityNotFoundException noMailApp) {
                Intent fallback = new Intent(Intent.ACTION_SEND);
                fallback.setType("message/rfc822");
                fallback.putExtra(Intent.EXTRA_EMAIL, new String[] {SUPPORT_EMAIL});
                fallback.putExtra(Intent.EXTRA_SUBJECT, subject);
                fallback.putExtra(Intent.EXTRA_TEXT, report);
                try {
                    startActivity(Intent.createChooser(fallback, getString(R.string.diag_email)));
                } catch (ActivityNotFoundException ignored) {
                    Toast.makeText(this, R.string.email_unavailable, Toast.LENGTH_LONG).show();
                }
            }
        });
        LinearLayout.LayoutParams emailP = new LinearLayout.LayoutParams(-2, -2);
        emailP.setMarginStart(Ui.dp(this, 8));
        footer.addView(emailBtn, emailP);

        android.app.Dialog dialog = new android.app.Dialog(this) {
            @Override public boolean dispatchKeyEvent(android.view.KeyEvent event) {
                if (event != null && event.getAction() == android.view.KeyEvent.ACTION_DOWN
                        && event.getKeyCode() != android.view.KeyEvent.KEYCODE_BACK) {
                    recordProbe.accept("KeyEvent code=" + event.getKeyCode()
                            + " (" + android.view.KeyEvent.keyCodeToString(event.getKeyCode()) + ")");
                }
                return super.dispatchKeyEvent(event);
            }

            @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent ev) {
                if (ev != null && PenInput.isButtonPress(ev)) {
                    recordProbe.accept("MotionEvent STYLUS_BUTTON btn=" + ev.getActionButton());
                }
                return super.dispatchGenericMotionEvent(ev);
            }
        };

        TextView closeBtn = Ui.action(this, getString(R.string.close), false, dialog::dismiss);
        LinearLayout.LayoutParams closeP = new LinearLayout.LayoutParams(-2, -2);
        closeP.setMarginStart(Ui.dp(this, 8));
        footer.addView(closeBtn, closeP);
        panel.addView(footer, footP);

        // Register a live probe receiver WITHOUT INJECT_EVENTS permission filter to detect any stylus broadcast
        android.content.BroadcastReceiver probeReceiver = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context ctx, Intent intent) {
                if (intent == null) return;
                recordProbe.accept("Broadcast " + intent.getAction());
            }
        };
        android.content.IntentFilter filter = new android.content.IntentFilter();
        filter.addAction("com.huawei.stylus.action.BUTTON_DOUBLE_PRESSED");
        filter.addAction("com.huawei.stylus.action.BUTTON_PRESSED");
        filter.addAction("com.huawei.stylus.action.DOUBLE_TAP");
        filter.addAction("huawei.intent.action.STYLUS_DOUBLE_CLICK");
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(probeReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(probeReceiver, filter);
        }

        dialog.setOnDismissListener(d -> {
            try { unregisterReceiver(probeReceiver); } catch (IllegalArgumentException ignored) { }
        });
        dialog.setContentView(panel);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int sw = getResources().getDisplayMetrics().widthPixels;
            int sh = getResources().getDisplayMetrics().heightPixels;
            dialog.getWindow().setLayout(
                    Math.min(Ui.dp(this, 560), sw - Ui.dp(this, 32)),
                    Math.min(Ui.dp(this, 620), sh * 4 / 5));
        }
        dialog.show();
    }

    private LinearLayout supportCard(int cardWidth) {
        LinearLayout support = card();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView cup = new ImageView(this);
        cup.setImageResource(R.drawable.ic_coffee);
        cup.setScaleType(ImageView.ScaleType.CENTER);
        cup.setColorFilter(colors.pick(0xff995014, 0xffffc271));
        cup.setBackground(Ui.shape(this, colors.pick(0xfffff1d9, 0xff433323), 24));
        int size = Ui.dp(this, 48);
        header.addView(cup, new LinearLayout.LayoutParams(size, size));

        LinearLayout label = Ui.column(this);
        label.setPaddingRelative(Ui.dp(this, 14), 0, 0, 0);
        label.addView(heading(R.string.support_title));
        add(label, Ui.text(this, getString(R.string.support_detail), 14, colors.muted, false), 3);
        header.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        support.addView(header);

        View qr = supportButton(R.string.support_thai_qr, R.drawable.ic_qr_code, this::showPromptPayQrDialog);
        View kofi = supportButton(R.string.support_kofi, R.drawable.ic_external_link, this::openKofi);
        LinearLayout actions = new LinearLayout(this);
        // Leave room for the longer localized label, including large system fonts.
        qr.measure(0, 0);
        kofi.measure(0, 0);
        int width = cardWidth - support.getPaddingLeft() - support.getPaddingRight();
        int gap = Ui.dp(this, 12);
        if (2 * Math.max(qr.getMeasuredWidth(), kofi.getMeasuredWidth()) + gap > width) {
            actions.setOrientation(LinearLayout.VERTICAL);
            add(actions, qr, 0);
            add(actions, kofi, 10);
        } else {
            actions.addView(qr, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, -2, 1);
            second.setMarginStart(gap);
            actions.addView(kofi, second);
        }
        add(support, actions, 16);
        return support;
    }

    private View supportButton(int label, int icon, Runnable callback) {
        FrameLayout button = new FrameLayout(this);
        int fill = colors.pick(0xfff3f6ff, 0xff252f49);
        button.setBackground(Ui.pressable(this, fill, 12, fill));
        button.setMinimumHeight(Ui.dp(this, 52));
        int x = Ui.dp(this, 14), y = Ui.dp(this, 8);
        button.setPadding(x, y, x, y);
        TextView text = Ui.text(this, getString(label), 15, colors.accent, true);
        text.setGravity(Gravity.CENTER);
        text.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        text.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(colors.accent));
        text.setCompoundDrawablePadding(Ui.dp(this, 10));
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        button.addView(text, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        button.setContentDescription(getString(label));
        Ui.bindAction(button, callback);
        return button;
    }

    private void openKofi() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(KOFI_URL)));
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(this, R.string.browser_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private void showPromptPayQrDialog() {
        android.app.Dialog dialog = new android.app.Dialog(this);
        int available = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 32);
        boolean wide = available >= Ui.dp(this, 644);
        int width = Math.min(available, Ui.dp(this, wide ? 644 : 380));
        int pad = Ui.dp(this, wide ? 22 : 18);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(pad, pad, pad, pad);

        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.support_promptpay_qr);
        qr.setAdjustViewBounds(true);
        qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qr.setBackground(Ui.shape(this, 0xffffffff, 13));
        qr.setClipToOutline(true);
        qr.setContentDescription(getString(R.string.support_thai_qr));
        int qrWidth = Math.min(Ui.dp(this, 304), width - 2 * pad);
        panel.addView(qr, new LinearLayout.LayoutParams(qrWidth, -2));

        LinearLayout details = Ui.column(this);
        if (wide) details.setPaddingRelative(Ui.dp(this, 26), 0, Ui.dp(this, 4), 0);
        else details.setPadding(0, Ui.dp(this, 18), 0, 0);
        details.addView(Ui.text(this, getString(R.string.support_title), 14, colors.accent, true));
        TextView title = heading(R.string.support_qr_title);
        title.setTextSize(22);
        add(details, title, 6);
        add(details, qrHint(R.string.support_qr_hint), 10);
        add(details, qrHint(R.string.support_qr_local), 14);
        add(details, Ui.action(this, getString(R.string.support_qr_save), true, this::savePromptPayQr), 24);
        TextView close = Ui.action(this, getString(R.string.close), false, dialog::dismiss);
        close.setBackground(Ui.pressable(this, colors.surface, 12, colors.surface));
        add(details, close, 4);
        panel.addView(details, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ui.shape(this, colors.surface, 22));
        scroll.setClipToOutline(true);
        scroll.addView(panel, new ScrollView.LayoutParams(-1, -2));
        dialog.setContentView(scroll);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private TextView qrHint(int label) {
        TextView hint = Ui.text(this, getString(label), 15, colors.muted, false);
        hint.setLineSpacing(Ui.dp(this, 3), 1);
        return hint;
    }

    private void savePromptPayQr() {
        offlineModels.execute(() -> {
            Uri uri = null;
            boolean ok = false;
            try {
                android.content.ContentValues values = new android.content.ContentValues();
                values.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "PenDock-PromptPay-QR.jpg");
                values.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                values.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PenDock");
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 1);
                uri = getContentResolver().insert(
                        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IOException("No media URI");
                try (InputStream in = getResources().openRawResource(R.drawable.support_promptpay_qr);
                        java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out == null) throw new IOException("No output stream");
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                }
                android.content.ContentValues ready = new android.content.ContentValues();
                ready.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0);
                ok = getContentResolver().update(uri, ready, null, null) > 0;
            } catch (IOException | RuntimeException failure) {
                android.util.Log.w("PenDock", "Could not save PromptPay QR", failure);
                if (uri != null) {
                    try { getContentResolver().delete(uri, null, null); }
                    catch (RuntimeException ignored) { }
                }
            }
            boolean saved = ok;
            runOnUiThread(() -> Toast.makeText(this,
                    saved ? R.string.support_qr_saved : R.string.support_qr_save_failed,
                    Toast.LENGTH_SHORT).show());
        });
    }

    private LinearLayout contactCard() {
        LinearLayout contact = card();
        contact.addView(heading(R.string.contact_developer));
        add(contact, Ui.text(this, getString(R.string.contact_detail), 14, colors.muted, false), 5);
        TextView email = Ui.text(this, SUPPORT_EMAIL, 14, colors.accent, false);
        email.setTextIsSelectable(true);
        add(contact, email, 6);
        add(contact, Ui.action(this, getString(R.string.contact_email), true, this::composeEmail), 10);
        return contact;
    }

    private void composeEmail() {
        Uri mail = Uri.parse("mailto:" + SUPPORT_EMAIL + "?subject=" + Uri.encode("PenDock"));
        try {
            startActivity(new Intent(Intent.ACTION_SENDTO, mail));
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(this, R.string.email_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private void term(LinearLayout terms, int title, int description) {
        add(terms, Ui.text(this, getString(title), 15, colors.text, true), 14);
        add(terms, Ui.text(this, getString(description), 14, colors.muted, false), 3);
    }

    private TextView heading(int text) {
        TextView heading = Ui.text(this, getString(text), 18, colors.text, true);
        heading.setAccessibilityHeading(true);
        return heading;
    }

    private LinearLayout card() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.border(this, colors.surface, 17, colors.border));
        int padding = Ui.dp(this, 18);
        card.setPadding(padding, padding, padding, padding);
        return card;
    }

    private void add(LinearLayout parent, View child, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        params.topMargin = Ui.dp(this, gap);
        parent.addView(child, params);
    }
}
