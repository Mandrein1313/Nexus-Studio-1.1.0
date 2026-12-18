package com.nexusstudio.engine;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;

import com.getbase.floatingactionbutton.FloatingActionButton;
import com.getbase.floatingactionbutton.FloatingActionsMenu;
import com.google.android.material.navigation.NavigationView;

import java.io.File;
import java.util.ArrayList;

public class ProjectListActivity extends AppCompatActivity {
    private ArrayList<String> projects = new ArrayList<>();
    private DrawerLayout drawerLayout;
    private FloatingActionsMenu fabMenu;
    private FloatingActionButton fabCreate;
    private FloatingActionButton fabGithub;
    private FloatingActionButton fabImportZip;

    private ActivityResultLauncher<String[]> zipPickerLauncher;
    private AlertDialog importProgressDialog;
    private android.widget.ProgressBar importProgressBar;
    private TextView importPercentView;
    private TextView importStatusView;

    private LinearLayout projectRowsContainer;
    private TextView tvNoProjects;

    private final android.content.BroadcastReceiver cloneReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshProjectList();
            updateProjectEmptyState();
        }
    };

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(cloneReceiver);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // นำค่าภาษาที่บันทึกไว้มาใช้งานก่อนแสดงผล UI
        applySavedLanguage();

        super.onCreate(savedInstanceState);

        // ===== ติดตั้งระบบจับ Crash =====
        CrashHandler.install(this);

        // เลือกไฟล์ ZIP จากเครื่อง (Downloads / Files)
        zipPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        try {
                            getContentResolver().takePersistableUriPermission(
                                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {}
                        startImportZip(uri);
                    }
                }
        );

        // ตั้งค่าขอบหน้าจอสำหรับ Android 15+
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        getWindow().setStatusBarColor(Color.parseColor("#1A1B26"));
        getWindow().setNavigationBarColor(Color.parseColor("#0D0E14"));
        setContentView(R.layout.activity_project_list);

        // ผูก View Container สำหรับรายการโปรเจกต์
        projectRowsContainer = findViewById(R.id.projectRowsContainer);
        tvNoProjects = null;

        // Toolbar + DrawerLayout Setup พร้อมแก้ไข Status Bar ทับ Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);

        if (toolbar != null) {
            int statusBarHeight = 0;
            int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
            if (resId > 0) {
                statusBarHeight = getResources().getDimensionPixelSize(resId);
            }

            // เพิ่มความสูง Toolbar ให้รวม status bar
            ViewGroup.LayoutParams lp = toolbar.getLayoutParams();
            int actionBarH = (int) (56 * getResources().getDisplayMetrics().density);
            lp.height = actionBarH + statusBarHeight;
            toolbar.setLayoutParams(lp);

            // ดันเนื้อหาใน Toolbar ลงมาใต้ status bar
            toolbar.setPadding(
                    toolbar.getPaddingLeft(),
                    statusBarHeight,
                    toolbar.getPaddingRight(),
                    toolbar.getPaddingBottom()
            );

            setSupportActionBar(toolbar);
        }

        if (drawerLayout != null && toolbar != null) {
            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this, drawerLayout, toolbar,
                    android.R.string.ok, android.R.string.cancel);
            drawerLayout.addDrawerListener(toggle);
            toggle.syncState();
        }

        // ปุ่ม New project & Choose template & Import ZIP
        View btnNew = findViewById(R.id.btnNewProject);
        if (btnNew != null) {
            btnNew.setOnClickListener(v ->
                    startActivity(new Intent(this, NewProjectActivity.class)));
        }

        View btnChoose = findViewById(R.id.btnChooseTemplate);
        if (btnChoose != null) {
            btnChoose.setOnClickListener(v ->
                    startActivity(new Intent(this, NewProjectActivity.class)));
        }

        View btnCreateWeb = findViewById(R.id.btnCreateWeb);
        if (btnCreateWeb != null) {
            btnCreateWeb.setOnClickListener(v -> {
                Intent webIntent = new Intent(this, NewProjectActivity.class);
                webIntent.putExtra("open_template", "web");
                startActivity(webIntent);
            });
        }

        View btnCreateGame = findViewById(R.id.btnCreateGame);
        if (btnCreateGame != null) {
            btnCreateGame.setOnClickListener(v -> {
                Intent gameIntent = new Intent(this, NewProjectActivity.class);
                gameIntent.putExtra("open_template", "game");
                startActivity(gameIntent);
            });
        }


        // NavigationView เมนูซ้าย
        NavigationView navView = findViewById(R.id.nav_view);
        if (navView != null) {
            int statusBarHeight = 0;
            int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
            if (resId > 0) {
                statusBarHeight = getResources().getDimensionPixelSize(resId);
            }
            navView.setPadding(0, statusBarHeight, 0, 0);

            navView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_nexus_engine) {
                    startActivity(new Intent(this, NexusEngineActivity.class));
                } else if (id == R.id.nav_import_github) {
                    importFromGitHub();
                } else if (id == R.id.nav_import_zip) {
                    openZipPicker();
                } else if (id == R.id.nav_github_settings) {
                    showGitHubSettingsDialog();
                } else if (id == R.id.nav_ai_settings) {
                    startActivity(new Intent(this, AiSettingsActivity.class));
                } else if (id == R.id.nav_toggle_theme) {
                    toggleEditorThemePref();
                } else if (id == R.id.nav_language) {
                    showLanguageDialog();
                } else if (id == R.id.nav_crash_log) {
                    // ===== เปิดหน้า Crash Log =====
                    startActivity(new Intent(this, CrashLogActivity.class));
                } else if (id == R.id.nav_about) {
                    new AlertDialog.Builder(this)
                            .setTitle("Nexus Studio")
                            .setMessage("Mobile Android IDE\nเขียน แก้ บิลด์แอปได้จากมือถือ")
                            .setPositiveButton("ตกลง", null)
                            .show();
                }
                if (drawerLayout != null) drawerLayout.closeDrawers();
                return true;
            });
        }

        // ตรวจสอบสิทธิ์
        checkPermissions();

        // โหลดข้อมูลโปรเจกต์
        refreshProjectList();
        updateProjectEmptyState();

        // ลงทะเบียน BroadcastReceiver รับสถานะการ Clone
        IntentFilter filter = new IntentFilter(GitHubCloneService.ACTION_CLONE_COMPLETE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(cloneReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(cloneReceiver, filter);
        }
    }

    private void showLanguageDialog() {
        String[] options = {"English", "ไทย"};
        new AlertDialog.Builder(this)
                .setTitle("Language / ภาษา")
                .setItems(options, (d, which) -> {
                    String lang = (which == 0) ? "en" : "th";
                    setAppLanguage(lang);
                })
                .show();
    }

    private void applySavedLanguage() {
        String lang = getSharedPreferences("AppSettings", MODE_PRIVATE)
                .getString("app_lang", "");
        if (lang.isEmpty()) return;

        java.util.Locale locale = new java.util.Locale(lang);
        java.util.Locale.setDefault(locale);
        android.content.res.Configuration config = new android.content.res.Configuration();
        config.setLocale(locale);
        getResources().updateConfiguration(config, getResources().getDisplayMetrics());
    }

    public void setAppLanguage(String lang) {
        getSharedPreferences("AppSettings", MODE_PRIVATE)
                .edit()
                .putString("app_lang", lang)
                .apply();
        applySavedLanguage();
        recreate();
    }

    private void setupFabButtons() {
        if (fabCreate != null) {
            fabCreate.setOnClickListener(v -> {
                startActivity(new Intent(this, NewProjectActivity.class));
                if (fabMenu != null) fabMenu.collapse();
            });
        }

        if (fabGithub != null) {
            fabGithub.setOnClickListener(v -> {
                importFromGitHub();
                if (fabMenu != null) fabMenu.collapse();
            });
        }

        if (fabImportZip != null) {
            fabImportZip.setOnClickListener(v -> {
                openZipPicker();
                if (fabMenu != null) fabMenu.collapse();
            });
        }
    }

    private void importFromGitHub() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        int paddingPx = (int) (24 * getResources().getDisplayMetrics().density);
        mainLayout.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);
        mainLayout.setBackgroundColor(Color.parseColor("#1E1E1E"));

        // หัวข้อ
        TextView tvTitle = new TextView(this);
        tvTitle.setText(getString(R.string.import_github_title));
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tvTitle.setPadding(0, 0, 0, (int) (8 * getResources().getDisplayMetrics().density));
        mainLayout.addView(tvTitle);

        // คำอธิบาย
        TextView tvDesc = new TextView(this);
        tvDesc.setText(getString(R.string.import_github_message));
        tvDesc.setTextColor(Color.parseColor("#8E8E93"));
        tvDesc.setTextSize(13);
        tvDesc.setLineSpacing(0, 1.25f);
        tvDesc.setPadding(0, 0, 0, (int) (18 * getResources().getDisplayMetrics().density));
        mainLayout.addView(tvDesc);

        // ช่องกรอก URL
        GradientDrawable inputStyle = new GradientDrawable();
        inputStyle.setColor(Color.parseColor("#252526"));
        inputStyle.setCornerRadius((int) (8 * getResources().getDisplayMetrics().density));
        inputStyle.setStroke((int) (1 * getResources().getDisplayMetrics().density),
                Color.parseColor("#3F3F46"));

        int inputPadding = (int) (12 * getResources().getDisplayMetrics().density);

        final EditText etUrl = new EditText(this);
        etUrl.setHint(getString(R.string.import_github_hint));
        etUrl.setHintTextColor(Color.parseColor("#52525B"));
        etUrl.setTextColor(Color.WHITE);
        etUrl.setTextSize(14);
        etUrl.setSingleLine(true);
        etUrl.setBackground(inputStyle);
        etUrl.setPadding(inputPadding, inputPadding, inputPadding, inputPadding);
        etUrl.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);

        LinearLayout.LayoutParams urlParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        urlParams.bottomMargin = (int) (8 * getResources().getDisplayMetrics().density);
        mainLayout.addView(etUrl, urlParams);

        final AlertDialog dialog = builder.setView(mainLayout).create();

        // ปุ่ม
        LinearLayout buttonLayout = new LinearLayout(this);
        buttonLayout.setOrientation(LinearLayout.HORIZONTAL);
        buttonLayout.setGravity(Gravity.END);
        LinearLayout.LayoutParams btnLayoutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLayoutParams.topMargin = (int) (16 * getResources().getDisplayMetrics().density);
        buttonLayout.setLayoutParams(btnLayoutParams);

        android.widget.Button btnCancel = new android.widget.Button(
                this, null, 0, android.R.style.Widget_Material_Button_Borderless);
        btnCancel.setText(getString(R.string.btn_cancel));
        btnCancel.setTextColor(Color.parseColor("#A1A1AA"));
        btnCancel.setTextSize(14);
        btnCancel.setAllCaps(false);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        buttonLayout.addView(btnCancel);

        android.widget.Button btnDownload = new android.widget.Button(
                this, null, 0, android.R.style.Widget_Material_Button_Borderless);
        btnDownload.setText(getString(R.string.btn_download));
        btnDownload.setTextColor(Color.WHITE);
        btnDownload.setTextSize(14);
        btnDownload.setAllCaps(false);

        GradientDrawable downloadBg = new GradientDrawable();
        downloadBg.setColor(Color.parseColor("#248A3D"));
        downloadBg.setCornerRadius((int) (6 * getResources().getDisplayMetrics().density));
        btnDownload.setBackground(downloadBg);

        LinearLayout.LayoutParams downloadParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                (int) (40 * getResources().getDisplayMetrics().density));
        downloadParams.leftMargin = (int) (12 * getResources().getDisplayMetrics().density);
        btnDownload.setLayoutParams(downloadParams);
        btnDownload.setPadding(
                (int) (16 * getResources().getDisplayMetrics().density), 0,
                (int) (16 * getResources().getDisplayMetrics().density), 0);

        btnDownload.setOnClickListener(v -> {
            String url = etUrl.getText().toString().trim();
            if (url.isEmpty()) {
                NexusToast.warning(this, getString(R.string.import_github_empty_url));
                return;
            }

            String projectName = extractRepoName(url);
            if (projectName == null || projectName.isEmpty()) {
                projectName = "Import_" + System.currentTimeMillis();
            }

            dialog.dismiss();
            downloadAndImportProject(url, projectName);
        });

        buttonLayout.addView(btnDownload);
        mainLayout.addView(buttonLayout);

        if (dialog.getWindow() != null) {
            GradientDrawable dialogBg = new GradientDrawable();
            dialogBg.setColor(Color.parseColor("#1E1E1E"));
            dialogBg.setCornerRadius((int) (14 * getResources().getDisplayMetrics().density));
            dialog.getWindow().setBackgroundDrawable(dialogBg);
        }

        dialog.show();
    }

    private String extractRepoName(String url) {
        try {
            String cleanUrl = url.trim();
            if (cleanUrl.endsWith("/")) {
                cleanUrl = cleanUrl.substring(0, cleanUrl.length() - 1);
            }
            if (cleanUrl.endsWith(".git")) {
                cleanUrl = cleanUrl.substring(0, cleanUrl.length() - 4);
            }
            return cleanUrl.substring(cleanUrl.lastIndexOf('/') + 1);
        } catch (Exception e) {
            return null;
        }
    }

    private void updateProjectEmptyState() {
        boolean empty = projects == null || projects.isEmpty();

        View emptyState = findViewById(R.id.emptyState);
        if (projectRowsContainer != null) {
            projectRowsContainer.setVisibility(empty ? View.GONE : View.VISIBLE);
        }
        if (emptyState != null) {
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
        if (tvNoProjects != null) {
            tvNoProjects.setVisibility(View.GONE);
        }
    }

    private void refreshProjectList() {
        projects.clear();
        File root = ProjectStorage.getProjectsRoot(this);
        File[] files = root.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory() && !isProjectIgnored(f.getName())) {
                    projects.add(f.getName());
                }
            }
        }
        renderProjectRows();
    }

    private void renderProjectRows() {
        if (projectRowsContainer == null) return;
        projectRowsContainer.removeAllViews();

        View emptyState = findViewById(R.id.emptyState);
        if (projects.isEmpty()) {
            if (emptyState != null) emptyState.setVisibility(View.VISIBLE);
            return;
        }
        if (emptyState != null) emptyState.setVisibility(View.GONE);

        float d = getResources().getDisplayMetrics().density;

        for (int i = 0; i < projects.size(); i++) {
            final String name = projects.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.bg_project_card);
            int pad = (int) (16 * d);
            card.setPadding(pad, pad, pad, pad);

            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = (int) (10 * d);

            // ไอคอนโปรเจกต์ — ใช้โลโก้จริงจาก ic_launcher ถ้ามี
            android.widget.ImageView icon = new android.widget.ImageView(this);
            File projectDir = ProjectStorage.getProjectDir(this, name);
            int fallbackIcon = (FileUnzipper.isProjectRoot(projectDir)
                    && (new File(projectDir, "app").isDirectory()
                    || new File(projectDir, "settings.gradle").exists()
                    || new File(projectDir, "settings.gradle.kts").exists()))
                    ? R.drawable.ic_project_android_24
                    : R.drawable.ic_project_24;
            int iconSize = (int) (40 * d);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
            iconLp.rightMargin = (int) (12 * d);
            icon.setLayoutParams(iconLp);
            icon.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            icon.setAdjustViewBounds(true);
            ProjectIconHelper.apply(icon, projectDir, fallbackIcon);
            card.addView(icon);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);

            TextView tvName = new TextView(this);
            tvName.setText(name);
            tvName.setTextColor(Color.parseColor("#C0CAF5"));
            tvName.setTextSize(16);
            tvName.setTypeface(null, Typeface.BOLD);
            textCol.addView(tvName);

            TextView tvMeta = new TextView(this);
            tvMeta.setText(readProjectMeta(name));
            tvMeta.setTextColor(Color.parseColor("#565F89"));
            tvMeta.setTextSize(12);
            tvMeta.setPadding(0, (int) (4 * d), 0, 0);
            textCol.addView(tvMeta);

            card.addView(textCol, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            // ปุ่มเปลี่ยนชื่อ
            android.widget.ImageView btnRename = new android.widget.ImageView(this);
            btnRename.setImageResource(R.drawable.ic_edit_24);
            int iconPad = (int) (10 * d);
            btnRename.setPadding(iconPad, iconPad, iconPad, iconPad);
            btnRename.setContentDescription("เปลี่ยนชื่อ");
            btnRename.setOnClickListener(v -> showRenameProjectDialog(name));
            card.addView(btnRename);

            // ปุ่มลบ (ไอคอนถังขยะจริง)
            android.widget.ImageView btnDelete = new android.widget.ImageView(this);
            btnDelete.setImageResource(R.drawable.ic_delete_24);
            btnDelete.setPadding(iconPad, iconPad, iconPad, iconPad);
            btnDelete.setContentDescription("ลบโปรเจกต์");
            btnDelete.setOnClickListener(v -> confirmDeleteProject(name));
            card.addView(btnDelete);

            card.setOnClickListener(v -> {
                Intent intent = new Intent(ProjectListActivity.this, MainActivity.class);
                intent.putExtra("projectName", name);
                startActivity(intent);
            });

            // กดค้างเพื่อเปลี่ยนชื่อ
            card.setOnLongClickListener(v -> {
                showRenameProjectDialog(name);
                return true;
            });

            projectRowsContainer.addView(card, cardLp);
        }
    }

    private String readProjectMeta(String projectName) {
        try {
            File root = ProjectStorage.getProjectDir(this, projectName);
            File gradle = new File(root, "app/build.gradle");
            if (gradle.exists()) {
                String text = new String(java.nio.file.Files.readAllBytes(gradle.toPath()), "UTF-8");
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("applicationId\\s*[\"']([^\"']+)[\"']")
                        .matcher(text);
                if (m.find()) {
                    return m.group(1);
                }
            }
        } catch (Exception ignored) {}
        return "Android project";
    }

    private void confirmDeleteProject(String projectName) {
        File projectDir = ProjectStorage.getProjectDir(this, projectName);
        new AlertDialog.Builder(this)
                .setTitle("ลบโปรเจกต์")
                .setMessage("ลบ \"" + projectName + "\" หรือไม่?\nไฟล์ทั้งหมดในโปรเจกต์จะถูกลบถาวร")
                .setPositiveButton("ลบ", (d, w) -> {
                    deleteRecursive(projectDir);

                    if (projectDir.exists()) {
                        // ยังลบไม่หมด — มักเพราะไม่มีสิทธิ์จัดการไฟล์ทั้งหมด
                        NexusToast.danger(this, "ลบไม่สำเร็จ ตรวจสอบสิทธิ์ All files access");
                        checkFilePermission();
                    } else {
                        NexusToast.success(this, "ลบ \"" + projectName + "\" แล้ว");
                    }
                    refreshProjectList();
                    updateProjectEmptyState();
                })
                .setNegativeButton("ยกเลิก", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshProjectList();
        updateProjectEmptyState();

        // ไม่เด้งขอสิทธิ์ไฟล์ซ้ำทุกครั้งที่กลับมาหน้านี้
        // (ขอครั้งเดียวตอน onCreate ผ่าน checkPermissions แล้ว)
    }

    private void checkPermissions() {
        // แจ้งเตือน: ขอครั้งเดียวถ้ายังไม่ได้อนุญาต
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
        // สิทธิ์ไฟล์ทั้งหมด: ขอครั้งเดียวตอนเปิดแอปครั้งแรกเท่านั้น
        checkFilePermissionOnce();
    }

    /**
     * ขอ All files access แค่ครั้งเดียว
     * โปรเจกต์เก็บใน internal แล้ว ไม่บังคับทุกครั้งที่เข้าหน้า
     */
    private void checkFilePermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;

        SharedPreferences prefs = getSharedPreferences("AppSettings", MODE_PRIVATE);
        if (prefs.getBoolean("storage_permission_asked", false)) {
            return; // เคยพาไปหน้าตั้งค่าแล้ว ไม่เด้งซ้ำ
        }
        if (Environment.isExternalStorageManager()) {
            prefs.edit().putBoolean("storage_permission_asked", true).apply();
            return;
        }

        prefs.edit().putBoolean("storage_permission_asked", true).apply();
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            } catch (Exception ignored) {}
        }
    }

    /** เรียกเมื่อต้องการสิทธิ์จริง ๆ (เช่น ลบไม่สำเร็จ) — ไม่บังคับทุกครั้ง */
    private void checkFilePermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        if (Environment.isExternalStorageManager()) return;

        new AlertDialog.Builder(this)
                .setTitle("ต้องการสิทธิ์เข้าถึงไฟล์")
                .setMessage("บางฟีเจอร์ต้องใช้สิทธิ์จัดการไฟล์ทั้งหมด\nไปเปิดที่การตั้งค่าหรือไม่?")
                .setPositiveButton("ไปตั้งค่า", (d, w) -> {
                    try {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                        intent.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    } catch (Exception e) {
                        startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                    }
                })
                .setNegativeButton("ภายหลัง", null)
                .show();
    }


    private void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory == null || !fileOrDirectory.exists()) return;

        // ตอนลบโปรเจกต์ ต้องลบทุกอย่าง รวม .git / build / .gradle
        if (fileOrDirectory.isDirectory()) {
            File[] children = fileOrDirectory.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }

        boolean ok = fileOrDirectory.delete();
        if (!ok) {
            // บางเครื่องลบไม่ได้เพราะ read-only → ลองเคลียร์ก่อน
            fileOrDirectory.setWritable(true);
            fileOrDirectory.delete();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return false;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        return super.onOptionsItemSelected(item);
    }

    private void toggleEditorThemePref() {
        SharedPreferences prefs = getSharedPreferences("AppSettings", MODE_PRIVATE);
        boolean isLight = prefs.getBoolean("editor_light_theme", false);
        isLight = !isLight;
        prefs.edit().putBoolean("editor_light_theme", isLight).apply();

        NexusToast.info(this, isLight ? "☀️ ธีมสว่าง (ใช้ตอนเปิดโปรเจกต์)" : "🌙 ธีมมืด (ใช้ตอนเปิดโปรเจกต์)");
    }

    private void showGitHubSettingsDialog() {
        SharedPreferences prefs = getSharedPreferences("GitHubPrefs", Context.MODE_PRIVATE);
        String savedUsername = prefs.getString("username", "");
        String savedEmail = prefs.getString("email", "");
        String savedToken = GitHubTokenStorage.getToken(this);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        int paddingPx = (int) (24 * getResources().getDisplayMetrics().density);
        mainLayout.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);
        mainLayout.setBackgroundColor(Color.parseColor("#1E1E1E"));

        LinearLayout titleLayout = new LinearLayout(this);
        titleLayout.setOrientation(LinearLayout.HORIZONTAL);
        titleLayout.setGravity(Gravity.CENTER_VERTICAL);
        titleLayout.setPadding(0, 0, 0, (int) (6 * getResources().getDisplayMetrics().density));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(getString(R.string.github_settings_title));
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titleLayout.addView(tvTitle);
        mainLayout.addView(titleLayout);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(getString(R.string.github_settings_desc));
        tvDesc.setTextColor(Color.parseColor("#8E8E93"));
        tvDesc.setTextSize(13);
        tvDesc.setLineSpacing(0, 1.2f);
        tvDesc.setPadding(0, 0, 0, (int) (20 * getResources().getDisplayMetrics().density));
        mainLayout.addView(tvDesc);

        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        boxParams.bottomMargin = (int) (14 * getResources().getDisplayMetrics().density);

        GradientDrawable inputStyle = new GradientDrawable();
        inputStyle.setColor(Color.parseColor("#252526"));
        inputStyle.setCornerRadius((int) (8 * getResources().getDisplayMetrics().density));
        inputStyle.setStroke((int) (1 * getResources().getDisplayMetrics().density),
                Color.parseColor("#3F3F46"));

        int inputPadding = (int) (12 * getResources().getDisplayMetrics().density);

        // Username
        TextView labelUsername = new TextView(this);
        labelUsername.setText(getString(R.string.github_username));
        labelUsername.setTextColor(Color.parseColor("#D4D4D8"));
        labelUsername.setTextSize(13);
        labelUsername.setPadding(0, 0, 0, (int) (6 * getResources().getDisplayMetrics().density));
        mainLayout.addView(labelUsername);

        final EditText etUsername = new EditText(this);
        etUsername.setHint(getString(R.string.github_username_hint));
        etUsername.setHintTextColor(Color.parseColor("#52525B"));
        etUsername.setText(savedUsername);
        etUsername.setTextColor(Color.WHITE);
        etUsername.setTextSize(14);
        etUsername.setBackground(inputStyle.getConstantState().newDrawable());
        etUsername.setPadding(inputPadding, inputPadding, inputPadding, inputPadding);
        mainLayout.addView(etUsername, boxParams);

        // Email
        TextView labelEmail = new TextView(this);
        labelEmail.setText(getString(R.string.github_email));
        labelEmail.setTextColor(Color.parseColor("#D4D4D8"));
        labelEmail.setTextSize(13);
        labelEmail.setPadding(0, 0, 0, (int) (6 * getResources().getDisplayMetrics().density));
        mainLayout.addView(labelEmail);

        final EditText etEmail = new EditText(this);
        etEmail.setHint(getString(R.string.github_email_hint));
        etEmail.setHintTextColor(Color.parseColor("#52525B"));
        etEmail.setText(savedEmail);
        etEmail.setTextColor(Color.WHITE);
        etEmail.setTextSize(14);
        etEmail.setBackground(inputStyle.getConstantState().newDrawable());
        etEmail.setPadding(inputPadding, inputPadding, inputPadding, inputPadding);
        mainLayout.addView(etEmail, boxParams);

        // Token
        TextView labelToken = new TextView(this);
        labelToken.setText(getString(R.string.github_token));
        labelToken.setTextColor(Color.parseColor("#D4D4D8"));
        labelToken.setTextSize(13);
        labelToken.setPadding(0, 0, 0, (int) (6 * getResources().getDisplayMetrics().density));
        mainLayout.addView(labelToken);

        final EditText etToken = new EditText(this);
        etToken.setHint(getString(R.string.github_token_hint));
        etToken.setHintTextColor(Color.parseColor("#52525B"));
        etToken.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etToken.setText(savedToken);
        etToken.setTextColor(Color.WHITE);
        etToken.setTextSize(14);
        etToken.setBackground(inputStyle.getConstantState().newDrawable());
        etToken.setPadding(inputPadding, inputPadding, inputPadding, inputPadding);
        mainLayout.addView(etToken, boxParams);

        final AlertDialog dialog = builder.setView(mainLayout).create();

        LinearLayout buttonLayout = new LinearLayout(this);
        buttonLayout.setOrientation(LinearLayout.HORIZONTAL);
        buttonLayout.setGravity(Gravity.END);
        LinearLayout.LayoutParams btnLayoutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLayoutParams.topMargin = (int) (16 * getResources().getDisplayMetrics().density);
        buttonLayout.setLayoutParams(btnLayoutParams);

        android.widget.Button btnCancel = new android.widget.Button(
                this, null, 0, android.R.style.Widget_Material_Button_Borderless);
        btnCancel.setText(getString(R.string.btn_cancel));
        btnCancel.setTextColor(Color.parseColor("#A1A1AA"));
        btnCancel.setTextSize(14);
        btnCancel.setAllCaps(false);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        buttonLayout.addView(btnCancel);

        android.widget.Button btnSave = new android.widget.Button(
                this, null, 0, android.R.style.Widget_Material_Button_Borderless);
        btnSave.setText(getString(R.string.btn_save_data));
        btnSave.setTextColor(Color.WHITE);
        btnSave.setTextSize(14);
        btnSave.setAllCaps(false);

        GradientDrawable saveBtnBg = new GradientDrawable();
        saveBtnBg.setColor(Color.parseColor("#248A3D"));
        saveBtnBg.setCornerRadius((int) (6 * getResources().getDisplayMetrics().density));
        btnSave.setBackground(saveBtnBg);

        LinearLayout.LayoutParams saveBtnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                (int) (40 * getResources().getDisplayMetrics().density));
        saveBtnParams.leftMargin = (int) (12 * getResources().getDisplayMetrics().density);
        btnSave.setLayoutParams(saveBtnParams);
        btnSave.setPadding(
                (int) (16 * getResources().getDisplayMetrics().density), 0,
                (int) (16 * getResources().getDisplayMetrics().density), 0);

        btnSave.setOnClickListener(v -> {
            String username = etUsername.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String token = etToken.getText().toString().trim();

            if (username.isEmpty() || token.isEmpty()) {
                NexusToast.warning(this, getString(R.string.github_settings_empty));
                return;
            }

            try {
                GitHubTokenStorage.saveToken(this, token);
            } catch (Exception securityError) {
                NexusToast.critical(this, "ไม่สามารถจัดเก็บ GitHub Token อย่างปลอดภัยได้");
                return;
            }
            prefs.edit()
                    .putString("username", username)
                    .putString("email", email)
                    .putBoolean("is_github_setup", true)
                    .apply();

            NexusToast.success(this, getString(R.string.github_settings_saved));
            dialog.dismiss();
        });

        buttonLayout.addView(btnSave);
        mainLayout.addView(buttonLayout);

        if (dialog.getWindow() != null) {
            GradientDrawable dialogBg = new GradientDrawable();
            dialogBg.setColor(Color.parseColor("#1E1E1E"));
            dialogBg.setCornerRadius((int) (14 * getResources().getDisplayMetrics().density));
            dialog.getWindow().setBackgroundDrawable(dialogBg);
        }

        dialog.show();
    }

    private void downloadAndImportProject(String githubUrl, String projectName) {
        File targetDir = ProjectStorage.getProjectDir(this, projectName);
        String finalProjectName = projectName;
        int counter = 1;
        while (targetDir.exists()) {
            finalProjectName = projectName + "_" + counter;
            targetDir = ProjectStorage.getProjectDir(this, finalProjectName);
            counter++;
        }

        SharedPreferences prefs = getSharedPreferences("GitHubPrefs", Context.MODE_PRIVATE);
        String token = GitHubTokenStorage.getToken(this);

        Intent serviceIntent = new Intent(this, GitHubCloneService.class);
        serviceIntent.putExtra("githubUrl", githubUrl);
        serviceIntent.putExtra("projectName", finalProjectName);
        serviceIntent.putExtra("token", token);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        NexusToast.info(this, "🚀 เริ่มการ Clone หลังบ้านเรียบร้อยแล้ว");
    }

    private boolean isProjectIgnored(String folderName) {
        String[] ignoredItems = {".git", ".gradle", ".idea", "build", "SystemBackup", "Drafts"};

        for (String item : ignoredItems) {
            if (folderName.equalsIgnoreCase(item)) {
                return true;
            }
        }
        return false;
    }


    private void showRenameProjectDialog(String oldName) {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(oldName);
        input.setSelection(oldName.length());
        input.setTextColor(Color.parseColor("#C0CAF5"));
        input.setHintTextColor(Color.parseColor("#565F89"));
        input.setHint("ชื่อโปรเจกต์ใหม่");
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad / 2, pad, pad / 2);
        input.setBackgroundResource(R.drawable.bg_dialog_input);

        new AlertDialog.Builder(this)
                .setTitle("เปลี่ยนชื่อโปรเจกต์")
                .setMessage("ชื่อเดิม: " + oldName)
                .setView(input)
                .setPositiveButton("บันทึก", (d, w) -> {
                    String newName = input.getText().toString().trim();
                    if (!ProjectStorage.isValidProjectName(newName)) {
                        NexusToast.danger(this, "ชื่อโปรเจกต์ไม่ถูกต้อง");
                        return;
                    }
                    if (newName.equals(oldName)) return;
                    renameProject(oldName, newName);
                })
                .setNegativeButton("ยกเลิก", null)
                .show();
    }

    private void renameProject(String oldName, String newName) {
        File oldDir = ProjectStorage.getProjectDir(this, oldName);
        File newDir = ProjectStorage.getProjectDir(this, newName);

        if (!oldDir.exists() || !oldDir.isDirectory()) {
            NexusToast.danger(this, "ไม่พบโปรเจกต์เดิม");
            return;
        }
        if (newDir.exists()) {
            NexusToast.danger(this, "มีโปรเจกต์ชื่อนี้อยู่แล้ว");
            return;
        }
        boolean ok = oldDir.renameTo(newDir);
        if (ok) {
            NexusToast.success(this, "เปลี่ยนชื่อเป็น \"" + newName + "\" แล้ว");
            refreshProjectList();
            updateProjectEmptyState();
        } else {
            NexusToast.danger(this, "เปลี่ยนชื่อไม่สำเร็จ");
        }
    }

    // ===================== Import ZIP =====================

    private void openZipPicker() {
        if (zipPickerLauncher == null) {
            NexusToast.danger(this, "ระบบเลือกไฟล์ยังไม่พร้อม");
            return;
        }
        zipPickerLauncher.launch(new String[]{
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream",
                "*/*"
        });
    }

    private void startImportZip(Uri uri) {
        final EditText input = new EditText(this);
        input.setHint("ชื่อโปรเจกต์");
        input.setSingleLine(true);
        input.setTextColor(Color.parseColor("#C0CAF5"));
        input.setHintTextColor(Color.parseColor("#565F89"));

        // ใช้ชื่อโฟลเดอร์จริงใน ZIP ก่อน ถ้าไม่มีค่อยใช้ชื่อไฟล์
        String fileName = queryDisplayName(uri);
        String suggested = ZipNameHelper.suggestProjectName(this, uri, fileName);
        input.setText(suggested);
        input.setSelection(suggested.length());

        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad / 2, pad, pad / 2);
        input.setBackgroundResource(R.drawable.bg_dialog_input);

        new AlertDialog.Builder(this)
                .setTitle("Import ZIP")
                .setMessage("ชื่อจะตรงกับโฟลเดอร์ใน ZIP โดยอัตโนมัติ\n(แก้ได้ถ้าต้องการ)")
                .setView(input)
                .setPositiveButton("แตกไฟล์", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!ProjectStorage.isValidProjectName(name)) {
                        NexusToast.danger(this, "ชื่อโปรเจกต์ไม่ถูกต้อง");
                        return;
                    }
                    File existing = ProjectStorage.getProjectDir(this, name);
                    if (existing.exists()) {
                        confirmOverwriteAndImport(uri, name);
                    } else {
                        doUnzipAndOpen(uri, name, false);
                    }
                })
                .setNegativeButton("ยกเลิก", null)
                .show();
    }

    /** มีโปรเจกต์ชื่อเดิมอยู่แล้ว — ถามว่าจะแทนที่หรือเก็บทั้งสอง */
    private void confirmOverwriteAndImport(Uri uri, String projectName) {
        new AlertDialog.Builder(this)
                .setTitle("มีโปรเจกต์นี้อยู่แล้ว")
                .setMessage("\"" + projectName + "\" มีอยู่แล้ว\n\n"
                        + "• แทนที่ = ลบของเก่า แล้วใส่เวอร์ชันจาก ZIP นี้\n"
                        + "• เก็บทั้งสอง = สร้างชื่อใหม่ (_2)")
                .setPositiveButton("แทนที่", (d, w) -> doUnzipAndOpen(uri, projectName, true))
                .setNeutralButton("เก็บทั้งสอง", (d, w) -> {
                    String unique = ProjectStorage.uniqueProjectName(this, projectName);
                    doUnzipAndOpen(uri, unique, false);
                })
                .setNegativeButton("ยกเลิก", null)
                .show();
    }

    private void doUnzipAndOpen(Uri uri, String projectName, boolean overwrite) {
        File target = ProjectStorage.getProjectDir(this, projectName);
        if (overwrite && target.exists()) {
            ProjectStorage.deleteRecursive(target);
        }
        final File destDir = ProjectStorage.createProjectDir(this, projectName);

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_unzip_progress, null);
        TextView tvProject = dialogView.findViewById(R.id.tvUnzipProject);
        importStatusView = dialogView.findViewById(R.id.tvUnzipStatus);
        importProgressBar = dialogView.findViewById(R.id.progressUnzip);
        importPercentView = dialogView.findViewById(R.id.tvUnzipPercent);
        if (tvProject != null) tvProject.setText("โปรเจกต์: " + projectName);
        if (importProgressBar != null) importProgressBar.setProgress(0);
        if (importPercentView != null) importPercentView.setText("0%");
        if (importStatusView != null) importStatusView.setText("กำลังคัดลอกและแตกไฟล์...");

        importProgressDialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();
        if (importProgressDialog.getWindow() != null) {
            importProgressDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        importProgressDialog.show();

        FileUnzipper.unzipFromUri(this, uri, destDir, new FileUnzipper.ProgressListener() {
            @Override
            public void onProgress(int percent) {
                if (importProgressBar != null) importProgressBar.setProgress(percent);
                if (importPercentView != null) importPercentView.setText(percent + "%");
                if (importStatusView != null) {
                    if (percent < 30) importStatusView.setText("กำลังคัดลอกไฟล์ ZIP...");
                    else if (percent < 90) importStatusView.setText("กำลังแตกไฟล์...");
                    else importStatusView.setText("เกือบเสร็จแล้ว...");
                }
            }

            @Override
            public void onComplete(File dir) {
                if (importProgressDialog != null) importProgressDialog.dismiss();
                ProjectStorage.clearTemp(ProjectListActivity.this);
                NexusToast.success(ProjectListActivity.this, "Import สำเร็จ: " + projectName);
                refreshProjectList();
                updateProjectEmptyState();

                Intent intent = new Intent(ProjectListActivity.this, MainActivity.class);
                intent.putExtra("projectName", projectName);
                startActivity(intent);
            }

            @Override
            public void onError(Exception e) {
                if (importProgressDialog != null) importProgressDialog.dismiss();
                ProjectStorage.deleteRecursive(destDir);
                String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                NexusToast.danger(ProjectListActivity.this, "แตกไฟล์ไม่สำเร็จ: " + msg);
            }
        });
    }

    private String queryDisplayName(Uri uri) {
        String result = null;
        try (android.database.Cursor c = getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) result = c.getString(idx);
            }
        } catch (Exception ignored) {}
        return result;
    }

}
