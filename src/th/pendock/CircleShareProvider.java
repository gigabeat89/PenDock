package th.pendock;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Standard grantable ContentProvider for sharing cropped Circle to Search images. */
public class CircleShareProvider extends ContentProvider {
    private static final String[] DEFAULT_COLUMNS = {
        OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE, "mime_type"
    };

    private static final String MIME_PNG = "image/png";
    private static final String MIME_APK = "application/vnd.android.package-archive";

    static Uri uriFor(Context context, String fileName) {
        return new Uri.Builder()
                .scheme("content")
                .authority(context.getPackageName() + ".share")
                .appendPath(fileName)
                .build();
    }

    @Override public boolean onCreate() { return true; }

    @Override public String getType(Uri uri) {
        String name = fileName(uri);
        if (name == null) return null;
        return name.endsWith(".apk") ? MIME_APK : MIME_PNG;
    }

    @Override public String[] getStreamTypes(Uri uri, String mimeTypeFilter) {
        String mime = getType(uri);
        if (mime == null) return null;
        if (mimeTypeFilter == null || "*/*".equals(mimeTypeFilter) || mime.equals(mimeTypeFilter)
                || (MIME_PNG.equals(mime) && "image/*".equals(mimeTypeFilter))) {
            return new String[] {mime};
        }
        return null;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
            String[] selectionArgs, String sortOrder) {
        File file = resolve(uri);
        String name = fileName(uri);
        String[] cols = projection == null ? DEFAULT_COLUMNS : projection;
        if (file == null || name == null) return new MatrixCursor(cols);
        String mime = name.endsWith(".apk") ? MIME_APK : MIME_PNG;
        String displayName = name.endsWith(".apk") ? name : "PenDock.png";
        MatrixCursor cursor = new MatrixCursor(cols, 1);
        MatrixCursor.RowBuilder row = cursor.newRow();
        for (String col : cols) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) row.add(displayName);
            else if (OpenableColumns.SIZE.equals(col)) row.add(file.length());
            else if ("mime_type".equals(col)) row.add(mime);
            else row.add(null);
        }
        return cursor;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode == null || !mode.startsWith("r")) throw new FileNotFoundException("Read-only");
        File file = resolve(uri);
        if (file == null) throw new FileNotFoundException("Image not found");
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public AssetFileDescriptor openAssetFile(Uri uri, String mode) throws FileNotFoundException {
        return openAssetFile(uri, mode, null);
    }

    @Override public AssetFileDescriptor openAssetFile(Uri uri, String mode, CancellationSignal signal)
            throws FileNotFoundException {
        if (mode == null || !mode.startsWith("r")) throw new FileNotFoundException("Read-only");
        File file = resolve(uri);
        if (file == null) throw new FileNotFoundException("Image not found");
        ParcelFileDescriptor fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        // WebView opens the PNG as a whole file through ContentResolver.openFileDescriptor.
        long length = MIME_PNG.equals(getType(uri)) ? AssetFileDescriptor.UNKNOWN_LENGTH : file.length();
        return new AssetFileDescriptor(fd, 0, length);
    }

    @Override public AssetFileDescriptor openTypedAssetFile(Uri uri, String mimeTypeFilter, Bundle opts,
            CancellationSignal signal) throws FileNotFoundException {
        return openAssetFile(uri, "r", signal);
    }

    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }

    private String fileName(Uri uri) {
        if (uri == null) return null;
        String segment = uri.getLastPathSegment();
        if (segment == null) return null;
        if (segment.matches("capture-[0-9]+\\.png") || segment.matches("update-[0-9A-Za-z._-]+\\.apk")) {
            return segment;
        }
        return null;
    }

    private File resolve(Uri uri) {
        String name = fileName(uri);
        Context context = getContext();
        if (name == null || context == null) return null;
        if (name.endsWith(".apk")) {
            File dir = new File(context.getCacheDir(), "updates");
            File target = new File(dir, name);
            if (!target.isFile()) return null;
            try {
                String dirCanon = dir.getCanonicalPath();
                String targetCanon = target.getCanonicalPath();
                if (!targetCanon.startsWith(dirCanon + File.separator)) return null;
            } catch (java.io.IOException ignored) {
                return null;
            }
            return target;
        }
        return CircleFiles.resolveValid(context, name);
    }
}
