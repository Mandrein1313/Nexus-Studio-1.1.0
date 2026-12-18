package com.nexusstudio.engine;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * แตก ZIP อย่างปลอดภัย + หาโฟลเดอร์โปรเจกต์จริง (ไม่ค้าง 2 ชั้น)
 */
public class FileUnzipper {

    public interface ProgressListener {
        void onProgress(int percent);
        void onComplete(File destDir);
        void onError(Exception e);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void unzip(File zipFile, File destDir, ProgressListener listener) {
        new Thread(() -> {
            try {
                doUnzip(new FileInputStream(zipFile), destDir, zipFile.length(), listener);
            } catch (Exception e) {
                notifyError(listener, e);
            }
        }).start();
    }

    public static void unzipFromUri(Context context, Uri uri, File destDir, ProgressListener listener) {
        new Thread(() -> {
            File tempZip = null;
            try {
                tempZip = new File(ProjectStorage.getTempDir(context),
                        "import_" + System.currentTimeMillis() + ".zip");
                try (InputStream in = context.getContentResolver().openInputStream(uri);
                     FileOutputStream out = new FileOutputStream(tempZip)) {
                    if (in == null) throw new Exception("เปิดไฟล์ ZIP ไม่ได้");
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
                doUnzip(new FileInputStream(tempZip), destDir, tempZip.length(), listener);
            } catch (Exception e) {
                notifyError(listener, e);
            } finally {
                if (tempZip != null && tempZip.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tempZip.delete();
                }
            }
        }).start();
    }

    private static void doUnzip(InputStream rawIn, File destDir, long totalSize,
                                ProgressListener listener) throws Exception {
        if (!destDir.exists()) destDir.mkdirs();

        long extracted = 0;
        String destCanonical = destDir.getCanonicalPath();

        try (ZipInputStream zipIn = new ZipInputStream(new BufferedInputStream(rawIn))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];

            while ((entry = zipIn.getNextEntry()) != null) {
                String name = entry.getName();
                if (name == null || name.isEmpty()
                        || name.startsWith("__MACOSX/")
                        || name.contains("../")) {
                    zipIn.closeEntry();
                    continue;
                }

                File outFile = new File(destDir, name);
                String outCanonical = outFile.getCanonicalPath();
                if (!outCanonical.startsWith(destCanonical + File.separator)
                        && !outCanonical.equals(destCanonical)) {
                    throw new SecurityException("Zip Slip detected: " + name);
                }

                if (entry.isDirectory()) {
                    outFile.mkdirs();
                } else {
                    File parent = outFile.getParentFile();
                    if (parent != null) parent.mkdirs();

                    try (BufferedOutputStream bos =
                                 new BufferedOutputStream(new FileOutputStream(outFile))) {
                        int read;
                        while ((read = zipIn.read(buffer)) != -1) {
                            bos.write(buffer, 0, read);
                            extracted += read;
                            if (listener != null && totalSize > 0) {
                                int percent = (int) Math.min(100, (extracted * 100) / totalSize);
                                notifyProgress(listener, percent);
                            }
                        }
                    }
                }
                zipIn.closeEntry();
            }
        }

        // หาโฟลเดอร์โปรเจกต์จริง แล้วดึงขึ้นมาเป็น root
        promoteRealProjectRoot(destDir);
        notifyComplete(listener, destDir);
    }

    /**
     * ZIP มักมีโครงสร้าง 2 ชั้น เช่น
     *   dest/Nexus-Studio-1.1.0/app/...
     * หรือ dest/something/Nexus-Studio-1.1.0/app/...
     * หาโฟลเดอร์ที่มีไฟล์โปรเจกต์จริง แล้วย้ายเนื้อหาขึ้น dest
     */
    private static void promoteRealProjectRoot(File destDir) {
        if (destDir == null || !destDir.isDirectory()) return;

        // ถ้า dest เองเป็นโปรเจกต์อยู่แล้ว ไม่ต้องทำอะไร
        if (isProjectRoot(destDir)) return;

        File realRoot = findBestProjectRoot(destDir, 0, 4);
        if (realRoot == null || realRoot.equals(destDir)) {
            // fallback: flatten โฟลเดอร์เดียวซ้ำ ๆ สูงสุด 3 ชั้น
            for (int i = 0; i < 3; i++) {
                if (!flattenOneSingleChild(destDir)) break;
                if (isProjectRoot(destDir)) break;
            }
            return;
        }

        // ย้ายเนื้อหาจาก realRoot ขึ้น destDir
        File[] contents = realRoot.listFiles();
        if (contents == null) return;

        // เก็บรายชื่อก่อนย้าย (กันชนกับโฟลเดอร์ตัวเอง)
        List<File> toMove = new ArrayList<>();
        for (File f : contents) toMove.add(f);

        for (File f : toMove) {
            File target = new File(destDir, f.getName());
            if (target.exists()) {
                // ถ้าชื่อชนและเป็นโฟลเดอร์ wrapper เดิม ให้ข้าม/ลบทีหลัง
                if (target.isDirectory() && f.isDirectory()) {
                    // merge แบบง่าย: ย้ายลูกข้างใน
                    File[] inner = f.listFiles();
                    if (inner != null) {
                        for (File child : inner) {
                            File childTarget = new File(target, child.getName());
                            if (!childTarget.exists()) {
                                //noinspection ResultOfMethodCallIgnored
                                child.renameTo(childTarget);
                            }
                        }
                    }
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                    continue;
                }
                continue;
            }
            //noinspection ResultOfMethodCallIgnored
            f.renameTo(target);
        }

        // ลบโฟลเดอร์เปล่าที่เหลือจากการย้าย (ขึ้นไปจาก realRoot)
        cleanupEmptyParents(realRoot, destDir);

        // ลบโฟลเดอร์ลูกที่ว่างหรือไม่ใช่ไฟล์โปรเจกต์ (wrapper ที่เหลือ)
        File[] left = destDir.listFiles();
        if (left != null) {
            for (File f : left) {
                if (f.isDirectory() && isEmptyOrOnlyJunk(f) && !isProjectRoot(f)) {
                    ProjectStorage.deleteRecursive(f);
                }
            }
        }
    }

    private static File findBestProjectRoot(File dir, int depth, int maxDepth) {
        if (dir == null || !dir.isDirectory() || depth > maxDepth) return null;

        if (isProjectRoot(dir)) return dir;

        File[] children = dir.listFiles();
        if (children == null) return null;

        File best = null;
        int bestScore = -1;

        for (File child : children) {
            if (!child.isDirectory()) continue;
            String n = child.getName();
            if (n.startsWith(".") || n.equalsIgnoreCase("__MACOSX")) continue;

            File candidate = findBestProjectRoot(child, depth + 1, maxDepth);
            if (candidate != null) {
                int score = scoreProjectRoot(candidate);
                // ยิ่งตื้นยิ่งดี ถ้าคะแนนเท่ากัน
                score += (maxDepth - depth);
                if (score > bestScore) {
                    bestScore = score;
                    best = candidate;
                }
            }
        }
        return best;
    }

    /** ตรวจว่าโฟลเดอร์นี้คือ root โปรเจกต์จริง */
    public static boolean isProjectRoot(File dir) {
        if (dir == null || !dir.isDirectory()) return false;
        // Android / Gradle
        if (new File(dir, "settings.gradle").exists() || new File(dir, "settings.gradle.kts").exists())
            return true;
        if (new File(dir, "app").isDirectory()
                && (new File(dir, "build.gradle").exists() || new File(dir, "build.gradle.kts").exists()))
            return true;
        // Web
        if (new File(dir, "index.html").exists() && new File(dir, "package.json").exists())
            return true;
        if (new File(dir, "index.html").exists()
                && (new File(dir, "css").isDirectory() || new File(dir, "js").isDirectory()
                || new File(dir, "src").isDirectory()))
            return true;
        // Node
        if (new File(dir, "package.json").exists())
            return true;
        // Python
        if (new File(dir, "requirements.txt").exists() || new File(dir, "pyproject.toml").exists())
            return true;
        return false;
    }

    private static int scoreProjectRoot(File dir) {
        int score = 0;
        if (new File(dir, "settings.gradle").exists() || new File(dir, "settings.gradle.kts").exists())
            score += 10;
        if (new File(dir, "app").isDirectory()) score += 5;
        if (new File(dir, "build.gradle").exists() || new File(dir, "build.gradle.kts").exists())
            score += 3;
        if (new File(dir, "gradle").isDirectory()) score += 2;
        if (new File(dir, "package.json").exists()) score += 4;
        if (new File(dir, "index.html").exists()) score += 3;
        return score;
    }

    private static boolean flattenOneSingleChild(File destDir) {
        File[] children = destDir.listFiles();
        if (children == null) return false;

        File onlyDir = null;
        int visible = 0;
        for (File f : children) {
            String n = f.getName();
            if (n.startsWith(".") || n.equalsIgnoreCase("__MACOSX")) continue;
            visible++;
            if (f.isDirectory()) onlyDir = f;
            else onlyDir = null; // มีไฟล์ปน → ไม่ flatten
        }
        if (visible != 1 || onlyDir == null) return false;

        File[] inner = onlyDir.listFiles();
        if (inner == null) return false;
        for (File f : inner) {
            File target = new File(destDir, f.getName());
            if (!target.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.renameTo(target);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        onlyDir.delete();
        return true;
    }

    private static void cleanupEmptyParents(File from, File stopAt) {
        File current = from;
        while (current != null && !current.equals(stopAt)) {
            File parent = current.getParentFile();
            File[] left = current.listFiles();
            if (left == null || left.length == 0) {
                //noinspection ResultOfMethodCallIgnored
                current.delete();
            } else if (isEmptyOrOnlyJunk(current)) {
                ProjectStorage.deleteRecursive(current);
            } else {
                break;
            }
            current = parent;
        }
    }

    private static boolean isEmptyOrOnlyJunk(File dir) {
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return true;
        for (File f : files) {
            String n = f.getName();
            if (n.startsWith(".") || n.equalsIgnoreCase("__MACOSX") || n.equals(".DS_Store"))
                continue;
            return false;
        }
        return true;
    }

    private static void notifyProgress(ProgressListener l, int percent) {
        MAIN.post(() -> l.onProgress(percent));
    }

    private static void notifyComplete(ProgressListener l, File dest) {
        MAIN.post(() -> l.onComplete(dest));
    }

    private static void notifyError(ProgressListener l, Exception e) {
        MAIN.post(() -> {
            if (l != null) l.onError(e);
        });
    }
}
