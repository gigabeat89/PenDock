package th.pendock;

import android.content.Context;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class OfflineTranslationPack {
    static final String RELEASE = "https://github.com/gigabeat89/PenDock/releases/tag/offline-models-v1";
    static final String DOWNLOAD = "https://github.com/gigabeat89/PenDock/releases/download/"
            + "offline-models-v1/PenDock-Offline-ZH-EN-TH-v1.zip";
    private static final long ZIP_SIZE = 453802339L;
    private static final long DOWNLOAD_CHUNK = 8L * 1024 * 1024;
    static final String ENCODER = "encoder_model_quantized.onnx";
    static final String DECODER = "decoder_model_merged_quantized.onnx";
    static final String TOKENIZER = "tokenizer.json";
    static final String OCR_DETECTOR = "ch_PP-OCRv5_det_mobile.onnx";

    enum Direction {
        ZH_EN("zh", "en", OcrModelManager.Pack.CJK, "中 → EN"),
        EN_ZH("en", "zh", OcrModelManager.Pack.EN, "EN → 中"),
        ZH_TH("zh", "th", OcrModelManager.Pack.CJK, "中 → ไทย"),
        TH_ZH("th", "zh", OcrModelManager.Pack.TH, "ไทย → 中"),
        TH_EN("th", "en", OcrModelManager.Pack.TH, "ไทย → EN"),
        EN_TH("en", "th", OcrModelManager.Pack.EN, "EN → ไทย");

        final String source;
        final String target;
        final OcrModelManager.Pack ocr;
        final String label;

        Direction(String source, String target, OcrModelManager.Pack ocr, String label) {
            this.source = source;
            this.target = target;
            this.ocr = ocr;
            this.label = label;
        }

        Direction reverse() {
            return values()[ordinal() ^ 1];
        }
    }

    private static final String ENABLED = "offline_translate_enabled";
    private static final String DIRECTION = "offline_translate_direction";
    private static final String DIRECTORY = "translate-m2m100-v1";
    private static final String[] FILES = {ENCODER, DECODER, TOKENIZER, "vocabulary.data", OCR_DETECTOR,
            OcrModelManager.Pack.CJK.fileName, OcrModelManager.Pack.EN.fileName, OcrModelManager.Pack.TH.fileName};
    private static final long[] SIZES = {152962633, 204415021, 7988527, 131186688, 4819576, 16631306,
            7872351, 7915294};
    private static final String[] HASHES = {
        "10682bd44f3f3712e07d132d8f419812da9d71dfed1983db1144300b3e8ac7be",
        "6b2dedcb10e06a2d5217ab42f521e751ded0a25dab3dcea8c469712409e629ce",
        "03d9e111731c2d71f39a2c2a88499743e4c251385d07f0384b4349a23ba54363",
        "9b005d492b924caa229f01b946a396453da0c18a3a0177957d781a49077ba5a1",
        "4d97c44a20d30a81aad087d6a396b08f786c4635742afc391f6621f5c6ae78ae",
        OcrModelManager.Pack.CJK.sha256,
        OcrModelManager.Pack.EN.sha256,
        OcrModelManager.Pack.TH.sha256
    };

    private OfflineTranslationPack() { }

    static boolean enabled(Context context) {
        return context.getSharedPreferences("tools", Context.MODE_PRIVATE).getBoolean(ENABLED, false);
    }

    static void setEnabled(Context context, boolean enabled) {
        context.getSharedPreferences("tools", Context.MODE_PRIVATE).edit().putBoolean(ENABLED, enabled).apply();
    }

    static Direction direction(Context context) {
        int value = context.getSharedPreferences("tools", Context.MODE_PRIVATE).getInt(DIRECTION, 0);
        Direction[] directions = Direction.values();
        return value >= 0 && value < directions.length ? directions[value] : Direction.ZH_EN;
    }

    static void setDirection(Context context, Direction direction) {
        context.getSharedPreferences("tools", Context.MODE_PRIVATE).edit()
                .putInt(DIRECTION, direction.ordinal()).apply();
    }

    static void download(Context context) throws IOException {
        if (isReady(context)) return;
        try (InputStream input = new BufferedInputStream(new ReleaseStream(), 65536)) {
            install(context, input);
        }
    }

    /** Keeps the ZIP on the wire and retries interruptions from the last received byte. */
    private static final class ReleaseStream extends InputStream {
        private long position;
        private long rangeEnd;
        private String url = DOWNLOAD;
        private HttpURLConnection connection;
        private InputStream body;

        @Override public int read() throws IOException {
            byte[] single = new byte[1];
            return read(single, 0, 1) < 0 ? -1 : single[0] & 0xff;
        }

        @Override public int read(byte[] buffer, int offset, int count) throws IOException {
            if (count == 0) return 0;
            if (position == ZIP_SIZE) return -1;
            IOException failure = null;
            for (int attempt = 0; attempt < 3; attempt++) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Download cancelled");
                try {
                    if (body == null || position > rangeEnd) openRange();
                    int read = body.read(buffer, offset, (int) Math.min(count, rangeEnd - position + 1));
                    if (read < 0) throw new IOException("Incomplete response from model release");
                    position += read;
                    return read;
                } catch (IOException error) {
                    failure = error;
                    close();
                    url = DOWNLOAD;
                }
            }
            throw new IOException("Could not download model release", failure);
        }

        private void openRange() throws IOException {
            close();
            rangeEnd = Math.min(ZIP_SIZE - 1, position + DOWNLOAD_CHUNK - 1);
            connection = OcrModelManager.openWithRedirects(url, "bytes=" + position + "-" + rangeEnd);
            String expectedRange = "bytes " + position + "-" + rangeEnd + "/" + ZIP_SIZE;
            if (connection.getResponseCode() != HttpURLConnection.HTTP_PARTIAL
                    || !expectedRange.equals(connection.getHeaderField("Content-Range"))
                    || !"https".equals(connection.getURL().getProtocol())) {
                throw new IOException("Unexpected response from model release");
            }
            url = connection.getURL().toString();
            body = connection.getInputStream();
        }

        @Override public void close() {
            if (body != null) {
                try {
                    body.close();
                } catch (IOException ignored) { }
                body = null;
            }
            if (connection != null) {
                connection.disconnect();
                connection = null;
            }
        }
    }

    static File file(Context context, String name) {
        return new File(new File(context.getFilesDir(), DIRECTORY), name);
    }

    static boolean isReady(Context context) {
        for (int i = 0; i < FILES.length; i++) {
            File model = file(context, FILES[i]);
            if (!model.isFile() || model.length() != SIZES[i]) return false;
        }
        return true;
    }

    static synchronized void install(Context context, InputStream input) throws IOException {
        if (isReady(context)) return;
        File installed = new File(context.getFilesDir(), DIRECTORY);
        File staging = new File(context.getFilesDir(), DIRECTORY + ".import");
        clear(staging);
        if (!staging.mkdir()) throw new IOException("Could not stage language pack");
        try (ZipInputStream zip = new ZipInputStream(input)) {
            Set<String> found = new HashSet<>();
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (entry.isDirectory() || !found.add(name) || found.size() > FILES.length + 1) {
                    throw new IOException("Unexpected entry in language pack");
                }
                int index = java.util.Arrays.asList(FILES).indexOf(name);
                if ("NOTICE.txt".equals(name)) {
                    readEntry(zip, null, 65536, null);
                } else {
                    if (index < 0) {
                        throw new IOException("Unexpected entry in language pack");
                    }
                    readEntry(zip, new File(staging, name), SIZES[index], HASHES[index]);
                }
                zip.closeEntry();
            }
            if (!found.containsAll(java.util.Arrays.asList(FILES))) throw new IOException("Incomplete language pack");
            clear(installed);
            if (!staging.renameTo(installed)) throw new IOException("Could not install language pack");
        } finally {
            clear(staging);
        }
    }

    private static void readEntry(ZipInputStream zip, File file, long size, String hash) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException error) {
            throw new IOException(error);
        }
        long written = 0;
        try (FileOutputStream out = file == null ? null : new FileOutputStream(file)) {
            byte[] buffer = new byte[32768];
            int count;
            while ((count = zip.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Import cancelled");
                written += count;
                if (written > size) throw new IOException("Language pack entry exceeds its size limit");
                if (out != null) {
                    digest.update(buffer, 0, count);
                    out.write(buffer, 0, count);
                }
            }
            if (out != null) out.getFD().sync();
        }
        if (hash != null && (written != size
                || !new java.math.BigInteger(1, digest.digest()).equals(new java.math.BigInteger(hash, 16)))) {
            throw new IOException("Language pack checksum mismatch");
        }
    }

    private static void clear(File directory) throws IOException {
        if (!directory.exists()) return;
        File[] files = directory.listFiles();
        if (files == null) throw new IOException("Could not read language pack directory");
        for (File file : files) {
            if (!file.delete()) throw new IOException("Could not remove language pack file");
        }
        if (!directory.delete()) throw new IOException("Could not remove language pack directory");
    }
}
