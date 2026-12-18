package com.nexusstudio.engine;

import android.content.Context;
import java.io.File;

/**
 * จุดศูนย์กลางเก็บ path โปรเจกต์ทั้งหมดใน internal storage ของแอป
 * โฟลเดอร์จริง: /data/data/com.nexusstudio.engine/files/projects/
 */
public final class ProjectStorage {

    private static final String PROJECTS_DIR = "projects";
    private static final String TEMP_DIR = "temp_import";

    private ProjectStorage() {}

    /** โฟลเดอร์รากของทุกโปรเจกต์ */
    public static File getProjectsRoot(Context context) {
        File root = new File(context.getFilesDir(), PROJECTS_DIR);
        if (!root.exists()) root.mkdirs();
        return root;
    }

    /** โฟลเดอร์ของโปรเจกต์ตามชื่อ */
    public static File getProjectDir(Context context, String projectName) {
        return new File(getProjectsRoot(context), projectName);
    }

    /** สร้างโฟลเดอร์โปรเจกต์ใหม่ (ถ้ายังไม่มี) */
    public static File createProjectDir(Context context, String projectName) {
        File dir = getProjectDir(context, projectName);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    /** โฟลเดอร์ชั่วคราวสำหรับวางไฟล์ ZIP ก่อนแตก */
    public static File getTempDir(Context context) {
        File temp = new File(context.getCacheDir(), TEMP_DIR);
        if (!temp.exists()) temp.mkdirs();
        return temp;
    }

    /** ล้างไฟล์ชั่วคราวหลัง import เสร็จ */
    public static void clearTemp(Context context) {
        deleteRecursive(getTempDir(context));
        getTempDir(context);
    }

    public static void deleteRecursive(File fileOrDir) {
        if (fileOrDir == null || !fileOrDir.exists()) return;
        if (fileOrDir.isDirectory()) {
            File[] children = fileOrDir.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursive(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        fileOrDir.delete();
    }

    /** ตรวจว่าชื่อโปรเจกต์ใช้ได้ */
    public static boolean isValidProjectName(String name) {
        if (name == null) return false;
        String n = name.trim();
        if (n.isEmpty() || n.length() > 64) return false;
        return n.matches("[\\w\\-. ]+");
    }

    /** หาชื่อที่ไม่ซ้ำ ถ้าซ้ำจะต่อ _2, _3, ... */
    public static String uniqueProjectName(Context context, String baseName) {
        String name = baseName == null ? "" : baseName.trim();
        if (name.isEmpty()) name = "ImportedProject";
        File dir = getProjectDir(context, name);
        if (!dir.exists()) return name;

        int i = 2;
        while (true) {
            String candidate = name + "_" + i;
            if (!getProjectDir(context, candidate).exists()) return candidate;
            i++;
        }
    }
}
