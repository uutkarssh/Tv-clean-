package com.uutkarssh.tvhome;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Lets tools/theme.sh and the phone app write the theme files on firmware where the adb shell is
 * locked out of Android/data (TCL G07, Xiaomi MiTV-AXFR0, Android 11). Only the files
 * {@link ThemeFiles} allows, and only for callers holding WRITE_SECURE_SETTINGS, which the adb
 * shell has and ordinary apps cannot get.
 *
 * A write lands in the launcher's own private storage ({@link Config#themeDir}), which no firmware
 * can lock the app out of; a read answers the copy there first and falls back to the external
 * files directory, the one a plain shell copy (firmware without content write) can still write;
 * a delete takes both. The external folder stays because it is the only place the shell's cp
 * fallback can reach.
 *
 *   content write --uri content://com.uutkarssh.tvhome.theme/config.json < /data/local/tmp/config.json
 *   content write --uri content://com.uutkarssh.tvhome.theme/wallpapers/dusk.jpg < /data/local/tmp/dusk.jpg
 *   content read --uri content://com.uutkarssh.tvhome.theme/config.json
 *   content delete --uri content://com.uutkarssh.tvhome.theme/config.json
 *   content delete --uri content://com.uutkarssh.tvhome.theme/wallpapers      (every image in the collection)
 */
public class ThemeProvider extends ContentProvider {

    /** The file a write or an internal read answers, in the private storage, with its parent made. */
    private File writeFile(Uri uri) throws FileNotFoundException {
        String path = ThemeFiles.path(uri.getPathSegments());
        File dir = Config.themeDir(getContext());
        if (dir == null || path == null) throw new FileNotFoundException(String.valueOf(uri));
        File f = new File(dir, path);
        File parent = f.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) throw new FileNotFoundException(String.valueOf(uri));
        return f;
    }

    /** The copy a read answers: the private one when it is there, else the external one, else none. */
    private File readFile(Uri uri) throws FileNotFoundException {
        String path = ThemeFiles.path(uri.getPathSegments());
        if (path == null) throw new FileNotFoundException(String.valueOf(uri));
        File own = Config.themeDir(getContext());
        if (own != null && new File(own, path).isFile()) return new File(own, path);
        File external = Config.dir(getContext());
        if (external != null && new File(external, path).isFile()) return new File(external, path);
        throw new FileNotFoundException(String.valueOf(uri));
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode.contains("w")) {
            File f = writeFile(uri);
            return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_WRITE_ONLY
                    | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE);
        }
        return ParcelFileDescriptor.open(readFile(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        if (ThemeFiles.isCollection(uri.getPathSegments())) {
            int deleted = 0;
            for (File dir : new File[] {Config.themeDir(getContext()), Config.dir(getContext())}) {
                File[] images = dir == null ? null
                        : new File(dir, ThemeFiles.WALLPAPERS).listFiles((d, name) -> ThemeFiles.collectionImage(name));
                if (images != null) for (File f : images) if (f.delete()) deleted++;
            }
            return deleted;
        }
        // Both places, so a read afterwards answers nothing wherever the file had been written.
        String path = ThemeFiles.path(uri.getPathSegments());
        int deleted = 0;
        if (path != null) for (File dir : new File[] {Config.themeDir(getContext()), Config.dir(getContext())}) {
            if (dir == null) continue;
            File parent = new File(dir, path).getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) continue;
            if (new File(dir, path).delete()) deleted++;
        }
        return deleted;
    }

    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
