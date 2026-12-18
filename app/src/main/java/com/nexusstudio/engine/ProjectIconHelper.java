package com.nexusstudio.engine;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import java.io.File;

/** โหลดไอคอนจากโลโก้จริงของโปรเจกต์ (ic_launcher) */
public final class ProjectIconHelper {

    private static final String[] MIPMAP_DIRS = {
            "mipmap-xxxhdpi", "mipmap-xxhdpi", "mipmap-xhdpi",
            "mipmap-hdpi", "mipmap-mdpi", "mipmap-anydpi-v26"
    };

    private static final String[] ICON_NAMES = {
            "ic_launcher.png", "ic_launcher.webp",
            "ic_launcher_round.png", "ic_launcher_round.webp",
            "ic_launcher_foreground.png"
    };

    private ProjectIconHelper() {}

    /** ตั้งไอคอนการ์ด: ใช้โลโก้โปรเจกต์ถ้ามี ไม่งั้นใช้ fallback */
    public static void apply(ImageView view, File projectDir, int fallbackResId) {
        if (view == null) return;
        Bitmap bmp = loadLauncherBitmap(projectDir);
        if (bmp != null) {
            view.setImageBitmap(bmp);
        } else {
            view.setImageResource(fallbackResId);
        }
    }

    public static Bitmap loadLauncherBitmap(File projectDir) {
        if (projectDir == null || !projectDir.isDirectory()) return null;

        // Android: app/src/main/res/mipmap-*/
        File res = new File(projectDir, "app/src/main/res");
        Bitmap bmp = scanResForIcon(res);
        if (bmp != null) return bmp;

        // บางโปรเจกต์เก็บที่ src/main/res
        bmp = scanResForIcon(new File(projectDir, "src/main/res"));
        if (bmp != null) return bmp;

        // root/res
        bmp = scanResForIcon(new File(projectDir, "res"));
        if (bmp != null) return bmp;

        // ไฟล์โลโก้ที่ root
        for (String name : new String[]{"ic_launcher.png", "logo.png", "icon.png", "app_icon.png"}) {
            File f = new File(projectDir, name);
            if (f.isFile()) {
                Bitmap b = decode(f);
                if (b != null) return b;
            }
        }
        return null;
    }

    private static Bitmap scanResForIcon(File resDir) {
        if (resDir == null || !resDir.isDirectory()) return null;
        for (String mip : MIPMAP_DIRS) {
            File dir = new File(resDir, mip);
            if (!dir.isDirectory()) continue;
            for (String name : ICON_NAMES) {
                File f = new File(dir, name);
                if (f.isFile()) {
                    Bitmap b = decode(f);
                    if (b != null) return b;
                }
            }
            // ไฟล์ใดก็ได้ที่ขึ้นต้น ic_launcher
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    String n = f.getName().toLowerCase();
                    if (f.isFile() && n.startsWith("ic_launcher") && (n.endsWith(".png") || n.endsWith(".webp"))) {
                        Bitmap b = decode(f);
                        if (b != null) return b;
                    }
                }
            }
        }
        // drawable/
        File drawable = new File(resDir, "drawable");
        if (drawable.isDirectory()) {
            for (String name : ICON_NAMES) {
                File f = new File(drawable, name);
                if (f.isFile()) {
                    Bitmap b = decode(f);
                    if (b != null) return b;
                }
            }
        }
        return null;
    }

    private static Bitmap decode(File file) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
        } catch (Exception e) {
            return null;
        }
    }
}
