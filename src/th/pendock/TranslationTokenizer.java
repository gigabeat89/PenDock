package th.pendock;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** SentencePiece BPE used by the M2M100 model pack. */
final class TranslationTokenizer {
    private static final String SPACE = "▁";

    private final Map<String, Integer> vocabulary = new HashMap<>();
    private final Map<Long, Merge> merges = new HashMap<>();
    private final String[] pieces;
    private final int unknown;

    private static final class Merge {
        final int rank;
        final int id;

        Merge(int rank, int id) {
            this.rank = rank;
            this.id = id;
        }
    }

    TranslationTokenizer(File tokenizer) throws IOException, JSONException {
        JSONObject config = new JSONObject(new String(Files.readAllBytes(tokenizer.toPath()),
                StandardCharsets.UTF_8));
        JSONObject model = config.getJSONObject("model");
        JSONObject vocab = model.getJSONObject("vocab");
        int maxId = 0;
        for (Iterator<String> keys = vocab.keys(); keys.hasNext(); ) {
            String piece = keys.next();
            int id = vocab.getInt(piece);
            vocabulary.put(piece, id);
            maxId = Math.max(maxId, id);
        }
        JSONArray added = config.getJSONArray("added_tokens");
        for (int i = 0; i < added.length(); i++) {
            JSONObject token = added.getJSONObject(i);
            int id = token.getInt("id");
            vocabulary.put(token.getString("content"), id);
            maxId = Math.max(maxId, id);
        }
        pieces = new String[maxId + 1];
        for (Map.Entry<String, Integer> piece : vocabulary.entrySet()) {
            pieces[piece.getValue()] = piece.getKey();
        }
        unknown = id("<unk>");

        JSONArray pairs = model.getJSONArray("merges");
        for (int rank = 0; rank < pairs.length(); rank++) {
            Object entry = pairs.get(rank);
            String first;
            String second;
            if (entry instanceof JSONArray) {
                first = ((JSONArray) entry).getString(0);
                second = ((JSONArray) entry).getString(1);
            } else {
                String[] tokens = entry.toString().split(" ", 2);
                first = tokens[0];
                second = tokens[1];
            }
            Integer left = vocabulary.get(first);
            Integer right = vocabulary.get(second);
            Integer merged = vocabulary.get(first + second);
            if (left != null && right != null && merged != null) {
                merges.put(pair(left, right), new Merge(rank, merged));
            }
        }
    }

    int id(String piece) {
        Integer result = vocabulary.get(piece);
        if (result == null) throw new IllegalArgumentException("Missing token " + piece);
        return result;
    }

    long[] encode(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
                .replaceAll("[\\s\\p{Z}]+", " ").trim();
        List<Integer> tokens = new ArrayList<>();
        for (String word : normalized.split(" ")) {
            if (!word.isEmpty()) encodePiece(SPACE + word, tokens);
        }
        long[] result = new long[tokens.size()];
        for (int i = 0; i < result.length; i++) result[i] = tokens.get(i);
        return result;
    }

    private void encodePiece(String text, List<Integer> output) {
        List<Integer> symbols = new ArrayList<>(text.length());
        for (int start = 0; start < text.length(); ) {
            int end = start + Character.charCount(text.codePointAt(start));
            Integer token = vocabulary.get(text.substring(start, end));
            symbols.add(token == null ? unknown : token);
            start = end;
        }
        while (symbols.size() > 1) {
            int at = -1;
            Merge best = null;
            for (int i = 0; i < symbols.size() - 1; i++) {
                Merge option = merges.get(pair(symbols.get(i), symbols.get(i + 1)));
                if (option != null && (best == null || option.rank < best.rank)) {
                    at = i;
                    best = option;
                }
            }
            if (best == null) break;
            symbols.set(at, best.id);
            symbols.remove(at + 1);
        }
        output.addAll(symbols);
    }

    private static long pair(int first, int second) {
        return ((long) first << 32) | (second & 0xffffffffL);
    }

    String decode(List<Integer> tokens) {
        StringBuilder text = new StringBuilder();
        for (int id : tokens) {
            if (id == unknown) {
                text.append('�');
            } else if (id < pieces.length && pieces[id] != null) {
                String piece = pieces[id];
                if (!piece.startsWith("__") || !piece.endsWith("__")) text.append(piece);
            }
        }
        return text.toString().replace('▁', ' ').trim();
    }
}
