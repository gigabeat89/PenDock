package th.pendock;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import android.content.Context;
import android.util.LruCache;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.json.JSONException;

final class OfflineTranslator {
    private static final int SOURCE_CHUNK_TOKENS = 160;
    private static final String[] CACHE_NAMES = cacheNames();
    private static final Pattern ENGLISH_SCREEN_WORD = Pattern.compile("[a-zA-Z]{2}");

    private final Context context;
    private final LruCache<String, String> cache = new LruCache<>(96);
    private OrtEnvironment environment;
    private int endToken;
    private OrtSession encoder;
    private OrtSession decoder;
    private TranslationTokenizer tokenizer;

    OfflineTranslator(Context context) {
        this.context = context.getApplicationContext();
    }

    String getCached(String text, OfflineTranslationPack.Direction direction) {
        return cache.get(cacheKey(text, direction));
    }

    List<String> translateBatch(List<String> texts, OfflineTranslationPack.Direction direction)
            throws IOException, OrtException, JSONException {
        List<String> output = new ArrayList<>(texts.size());
        for (String text : texts) output.add(translate(text, direction));
        return output;
    }

    static boolean hasTranslatableScreenText(String text, OfflineTranslationPack.Direction direction) {
        return "en".equals(direction.source) ? ENGLISH_SCREEN_WORD.matcher(text).find()
                : text.codePoints().anyMatch(Character::isLetter);
    }

    String translateScreenLabel(String text, OfflineTranslationPack.Direction direction)
            throws IOException, OrtException, JSONException {
        String source = text.trim();
        if (direction == OfflineTranslationPack.Direction.EN_TH) {
            // Complete UI labels can have meanings that differ from the same words in a sentence.
            switch (source.toLowerCase(Locale.ROOT)) {
                case "app store":
                case "ai": return "";
                case "social": return "โซเชียล";
                case "disconnected": return "ไม่ได้เชื่อมต่อ";
                case "connect": return "เชื่อมต่อ";
                case "frequently": return "ใช้บ่อย";
                default: break;
            }
        }
        String translated = translate(source, direction).trim();
        return translated.equalsIgnoreCase(source) ? "" : translated;
    }

    String translate(String text, OfflineTranslationPack.Direction direction)
            throws IOException, OrtException, JSONException {
        checkInterrupted();
        String cached = getCached(text, direction);
        if (cached != null) return cached;
        if (text.trim().isEmpty()) return text;
        load();
        int sourceLanguage = tokenizer.id("__" + direction.source + "__");
        int targetLanguage = tokenizer.id("__" + direction.target + "__");
        long[] source = tokenizer.encode(text);
        StringBuilder result = new StringBuilder();
        for (int offset = 0; offset < source.length; offset += SOURCE_CHUNK_TOKENS) {
            int count = Math.min(source.length - offset, SOURCE_CHUNK_TOKENS);
            String translated = translateChunk(source, offset, count, sourceLanguage, targetLanguage);
            if (result.length() > 0) result.append(' ');
            result.append(translated);
        }
        if (result.length() == 0) throw new IOException("Empty translation");
        String translated = result.toString();
        cache.put(cacheKey(text, direction), translated);
        return translated;
    }

    private String translateChunk(long[] source, int offset, int count, int sourceLanguage, int targetLanguage)
            throws IOException, OrtException {
        long[] chunk = new long[count + 2];
        chunk[0] = sourceLanguage;
        System.arraycopy(source, offset, chunk, 1, count);
        chunk[chunk.length - 1] = endToken;
        String translated = decode(chunk, targetLanguage);
        if (translated != null && !translated.isEmpty()) return translated;
        if (count <= 8) throw new IOException("Translation did not finish");

        int firstCount = count / 2;
        String first = translateChunk(source, offset, firstCount, sourceLanguage, targetLanguage);
        String second = translateChunk(source, offset + firstCount, count - firstCount, sourceLanguage, targetLanguage);
        return first + ' ' + second;
    }

    private static String cacheKey(String text, OfflineTranslationPack.Direction direction) {
        return direction.name() + '\n' + text;
    }

    private void load() throws IOException, OrtException, JSONException {
        if (decoder != null) return;
        if (!OfflineTranslationPack.isReady(context)) {
            throw new IOException(context.getString(R.string.offline_translation_import_hint));
        }
        environment = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            options.setIntraOpNumThreads(Math.min(4, Runtime.getRuntime().availableProcessors()));
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            tokenizer = new TranslationTokenizer(OfflineTranslationPack.file(context, OfflineTranslationPack.TOKENIZER));
            endToken = tokenizer.id("</s>");
            encoder = environment.createSession(OfflineTranslationPack.file(context, OfflineTranslationPack.ENCODER)
                    .getAbsolutePath(), options);
            decoder = environment.createSession(OfflineTranslationPack.file(context, OfflineTranslationPack.DECODER)
                    .getAbsolutePath(), options);
        } catch (IOException | OrtException | JSONException | RuntimeException error) {
            close();
            throw error;
        }
    }

    private String decode(long[] source, int targetLanguage) throws OrtException, InterruptedIOException {
        long[] mask = new long[source.length];
        Arrays.fill(mask, 1);
        try (OnnxTensor ids = OnnxTensor.createTensor(environment, new long[][] {source});
             OnnxTensor attention = OnnxTensor.createTensor(environment, new long[][] {mask});
             OrtSession.Result encoded = encode(ids, attention);
             OnnxTensor empty = OnnxTensor.createTensor(environment,
                     ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder()).asFloatBuffer(),
                     new long[] {1, 16, 0, 64});
             OnnxTensor withCache = OnnxTensor.createTensor(environment, new boolean[] {true});
             OnnxTensor withoutCache = OnnxTensor.createTensor(environment, new boolean[] {false})) {
            Map<String, OnnxTensor> inputs = new HashMap<>();
            inputs.put("encoder_hidden_states", (OnnxTensor) encoded.get(0));
            inputs.put("encoder_attention_mask", attention);
            for (String name : CACHE_NAMES) inputs.put("past_key_values." + name, empty);
            inputs.put("use_cache_branch", withoutCache);

            List<Integer> tokens = new ArrayList<>();
            int next = endToken;
            OrtSession.Result first = null;
            OrtSession.Result previous = null;
            try {
                int maxTokens = Math.min(384, Math.max(32, source.length * 3));
                for (int step = 0; step < maxTokens; step++) {
                    checkInterrupted();
                    try (OnnxTensor token = OnnxTensor.createTensor(environment, new long[][] {{next}})) {
                        inputs.put("input_ids", token);
                        OrtSession.Result decoded = decoder.run(inputs);
                        if (previous != null && previous != first) previous.close();
                        previous = decoded;
                        if (first == null) first = decoded;
                        next = step == 0 ? targetLanguage : bestToken((OnnxTensor) output(decoded, "logits"), tokens);
                        if (next == endToken) return tokenizer.decode(tokens);
                        if (step > 0) tokens.add(next);
                        for (String name : CACHE_NAMES) {
                            OrtSession.Result cacheSource = name.contains(".encoder.") ? first : decoded;
                            inputs.put("past_key_values." + name, (OnnxTensor) output(cacheSource, "present." + name));
                        }
                        inputs.put("use_cache_branch", withCache);
                    }
                }
                return null;
            } finally {
                if (previous != null && previous != first) previous.close();
                if (first != null) first.close();
            }
        }
    }

    private OrtSession.Result encode(OnnxTensor ids, OnnxTensor attention) throws OrtException {
        Map<String, OnnxTensor> inputs = new HashMap<>();
        inputs.put("input_ids", ids);
        inputs.put("attention_mask", attention);
        return encoder.run(inputs);
    }

    private static OnnxValue output(OrtSession.Result result, String name) {
        return result.get(name).orElseThrow(() -> new IllegalStateException("Missing model output " + name));
    }

    private int bestToken(OnnxTensor logits, List<Integer> tokens) {
        FloatBuffer scores = logits.getFloatBuffer();
        blockRepeatedTrigrams(scores, tokens);
        int token = endToken;
        float best = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < scores.limit(); i++) {
            if (i == 1) continue; // Padding is not a generated token.
            float value = scores.get(i);
            if (value > best) {
                token = i;
                best = value;
            }
        }
        return token;
    }

    private static void blockRepeatedTrigrams(FloatBuffer scores, List<Integer> tokens) {
        int length = tokens.size();
        if (length < 3) return;
        int first = tokens.get(length - 2);
        int second = tokens.get(length - 1);
        // A short repeated phrase can otherwise dominate the decoder until the output limit.
        for (int i = 0; i + 2 < length; i++) {
            if (tokens.get(i) == first && tokens.get(i + 1) == second) {
                scores.put(tokens.get(i + 2), Float.NEGATIVE_INFINITY);
            }
        }
    }

    private static void checkInterrupted() throws InterruptedIOException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Translation cancelled");
    }

    private static String[] cacheNames() {
        List<String> names = new ArrayList<>(48);
        for (int layer = 0; layer < 12; layer++) {
            for (String part : new String[] {"decoder", "encoder"}) {
                names.add(layer + "." + part + ".key");
                names.add(layer + "." + part + ".value");
            }
        }
        return names.toArray(new String[0]);
    }

    void close() {
        closeSession(decoder);
        closeSession(encoder);
        decoder = null;
        encoder = null;
        tokenizer = null;
    }

    private static void closeSession(OrtSession session) {
        if (session == null) return;
        try {
            session.close();
        } catch (OrtException error) {
            android.util.Log.w("PenDock", "Could not close translation model", error);
        }
    }
}
