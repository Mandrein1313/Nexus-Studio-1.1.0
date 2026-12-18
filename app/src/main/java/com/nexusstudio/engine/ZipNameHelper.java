package com.nexusstudio.engine;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** อ่านชื่อโฟลเดอร์ชั้นบนสุดใน ZIP เพื่อใช้เป็นชื่อโปรเจกต์จริง */
public final class ZipNameHelper {

    private ZipNameHelper() {}

    public static String suggestProjectName(Context context, Uri uri, String fallbackFromFileName) {
        String fromZip = peekTopFolderName(context, uri);
        if (fromZip != null && ProjectStorage.isValidProjectName(fromZip)) {
            return fromZip;
        }
        return sanitizeFileName(fallbackFromFileName);
    }

    public static String sanitizeFileName(String name) {
        if (name == null) return "ImportedProject";
        String n = name.trim();
        if (n.toLowerCase().endsWith(".zip")) {
            n = n.substring(0, n.length() - 4);
        }
        n = n.trim();
        if (!ProjectStorage.isValidProjectName(n)) {
            n = n.replaceAll("[^\\w\\-. ]", "_");
            if (n.isEmpty()) n = "ImportedProject";
        }
        return n;
    }

    /** หาโฟลเดอร์ชั้นบนสุดที่ซ้ำกันมากที่สุดใน ZIP */
    public static String peekTopFolderName(Context context, Uri uri) {
        Set<String> tops = new HashSet<>();
        try (InputStream raw = context.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(raw)) {
            if (raw == null) return null;
            ZipEntry e;
            int count = 0;
            while ((e = zis.getNextEntry()) != null && count < 80) {
                count++;
                String name = e.getName();
                if (name == null || name.isEmpty() || name.startsWith("__MACOSX")) continue;
                // ตัด leading ./
                if (name.startsWith("./")) name = name.substring(2);
                int slash = name.indexOf('/');
                if (slash > 0) {
                    tops.add(name.substring(0, slash));
                }
                zis.closeEntry();
            }
        } catch (Exception ignored) {
            return null;
        }

        if (tops.size() == 1) {
            return tops.iterator().next();
        }
        // หลายโฟลเดอร์ชั้นบน — เลือกตัวที่ดูเหมือนชื่อโปรเจกต์ (ไม่ใช่ app/src/...)
        for (String t : tops) {
            if (!t.equals("app") && !t.equals("src") && !t.equals("gradle")
                    && !t.equals("res") && !t.startsWith(".")) {
                return t;
            }
        }
        return tops.isEmpty() ? null : tops.iterator().next();
    }
}
