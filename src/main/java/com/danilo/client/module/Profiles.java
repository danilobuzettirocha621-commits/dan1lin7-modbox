package com.danilo.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Profiles: cada um guarda todas as opcoes do mod + informacoes (autor, data, favorito).
 * Arquivo: { "meta": {...}, "values": { "modulo.opcao": numero } }. Aceita tambem o formato antigo (so os numeros).
 */
public class Profiles {
    public static final String PREFIX = "DAN1:";
    private static final int MAX_CODE = 60_000, MAX_JSON = 200_000, MAX_URL_BYTES = 100_000;
    public static String current = null;
    /** Estado de antes do ultimo "Carregar" (para o botao Desfazer). */
    private static Map<String, Double> undoState = null;

    public static class Info {
        public String name, author = "", desc = "";
        public long created;
        public boolean fav;
        public int enabled;
    }

    // ---------- arquivos ----------
    public static Path dir() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("danilo-profiles");
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    private static Path file(String name) { return dir().resolve(name + ".json"); }

    /** Deixa so letras, numeros, espaco, - e _ (nome de arquivo seguro). */
    public static String clean(String name) {
        if (name == null) return null;
        StringBuilder sb = new StringBuilder();
        for (char c : name.toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == ' ' || c == '-' || c == '_') sb.append(c);
        }
        String s = sb.toString().trim();
        if (s.length() > 24) s = s.substring(0, 24).trim();
        return s.isEmpty() ? null : s;
    }

    /** Texto livre curto (autor, descricao): sem caracteres de controle. */
    private static String text(String s, int max) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= 32 && c != 127 && c != '§') sb.append(c);
            if (sb.length() >= max) break;
        }
        return sb.toString().trim();
    }

    // ---------- leitura ----------
    private static JsonObject read(String name) throws Exception {
        return JsonParser.parseString(Files.readString(file(name))).getAsJsonObject();
    }

    private static Map<String, Double> valuesOf(JsonObject o) {
        JsonObject v = o.has("values") && o.get("values").isJsonObject() ? o.getAsJsonObject("values") : o;
        Map<String, Double> raw = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : v.entrySet()) {
            JsonElement el = e.getValue();
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) raw.put(e.getKey(), el.getAsDouble());
        }
        // so chaves que existem, com numeros validos
        Map<String, Double> clean = new LinkedHashMap<>();
        for (Module m : Modules.ALL) {
            Double en = raw.get(m.id + ".enabled");
            if (en != null && !en.isNaN() && !en.isInfinite()) clean.put(m.id + ".enabled", en > 0.5 ? 1.0 : 0.0);
            for (Setting s : m.settings) {
                Double val = raw.get(m.id + "." + s.key);
                if (val != null && !val.isNaN() && !val.isInfinite()) clean.put(m.id + "." + s.key, val);
            }
        }
        return clean;
    }

    private static Info infoOf(String name, JsonObject o) {
        Info i = new Info();
        i.name = name;
        if (o.has("meta") && o.get("meta").isJsonObject()) {
            JsonObject m = o.getAsJsonObject("meta");
            if (m.has("author")) i.author = text(m.get("author").getAsString(), 24);
            if (m.has("desc")) i.desc = text(m.get("desc").getAsString(), 80);
            if (m.has("created")) i.created = m.get("created").getAsLong();
            if (m.has("fav")) i.fav = m.get("fav").getAsBoolean();
        }
        for (Map.Entry<String, Double> e : valuesOf(o).entrySet())
            if (e.getKey().endsWith(".enabled") && e.getValue() > 0.5) i.enabled++;
        return i;
    }

    public static List<Info> list() {
        List<Info> out = new ArrayList<>();
        try (var stream = Files.list(dir())) {
            stream.forEach(f -> {
                String n = f.getFileName().toString();
                if (!n.endsWith(".json")) return;
                String name = n.substring(0, n.length() - 5);
                try { out.add(infoOf(name, read(name))); }
                catch (Exception ex) { Info i = new Info(); i.name = name; out.add(i); }
            });
        } catch (Exception ignored) {}
        out.sort((a, b) -> a.fav != b.fav ? (a.fav ? -1 : 1) : a.name.compareToIgnoreCase(b.name));
        return out;
    }

    public static List<String> names() {
        List<String> l = new ArrayList<>();
        for (Info i : list()) l.add(i.name);
        return l;
    }

    // ---------- escrita ----------
    private static void write(String name, String author, String desc, long created, boolean fav,
                              Map<String, Double> values) throws Exception {
        JsonObject root = new JsonObject();
        JsonObject meta = new JsonObject();
        meta.addProperty("author", text(author, 24));
        meta.addProperty("desc", text(desc, 80));
        meta.addProperty("created", created);
        meta.addProperty("fav", fav);
        root.add("meta", meta);
        root.add("values", Config.GSON.toJsonTree(values));
        Files.writeString(file(name), Config.GSON.toJson(root));
    }

    public static boolean exists(String name) {
        name = clean(name);
        return name != null && Files.exists(file(name));
    }

    /** Salva (ou atualiza) com as opcoes de agora. Se ja existe, mantem autor, data e favorito. */
    public static boolean save(String name, String author) {
        name = clean(name);
        if (name == null) return false;
        try {
            String a = author, d = "";
            long created = System.currentTimeMillis();
            boolean fav = false;
            if (Files.exists(file(name))) {
                Info old = infoOf(name, read(name));
                if (a == null || a.isBlank()) a = old.author;
                d = old.desc;
                if (old.created > 0) created = old.created;
                fav = old.fav;
            }
            write(name, a, d, created, fav, Config.snapshot());
            current = name;
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean load(String name) {
        name = clean(name);
        if (name == null) return false;
        try {
            Map<String, Double> map = valuesOf(read(name));
            if (map.isEmpty()) return false;
            undoState = Config.snapshot();
            Config.apply(map);
            Config.save();
            current = name;
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean canUndo() { return undoState != null; }

    public static boolean undo() {
        if (undoState == null) return false;
        Config.apply(undoState);
        Config.save();
        undoState = null;
        current = null;
        return true;
    }

    public static boolean delete(String name) {
        name = clean(name);
        if (name == null) return false;
        try {
            boolean ok = Files.deleteIfExists(file(name));
            if (name.equals(current)) current = null;
            return ok;
        } catch (Exception e) { return false; }
    }

    public static boolean rename(String old, String to) {
        old = clean(old); to = clean(to);
        if (old == null || to == null || Files.exists(file(to)) || !Files.exists(file(old))) return false;
        try {
            Files.move(file(old), file(to));
            if (old.equals(current)) current = to;
            return true;
        } catch (Exception e) { return false; }
    }

    /** Copia um profile. Devolve o nome novo, ou null. */
    public static String duplicate(String name) {
        name = clean(name);
        if (name == null) return null;
        try {
            String base = clean(name + " copia");
            if (base == null) base = "copia";
            String n = base;
            int k = 2;
            while (Files.exists(file(n))) n = base + "-" + (k++);
            Files.copy(file(name), file(n));
            return n;
        } catch (Exception e) { return null; }
    }

    public static boolean toggleFav(String name) {
        name = clean(name);
        if (name == null) return false;
        try {
            Info i = infoOf(name, read(name));
            write(name, i.author, i.desc, i.created, !i.fav, valuesOf(read(name)));
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean setDesc(String name, String desc) {
        name = clean(name);
        if (name == null) return false;
        try {
            Info i = infoOf(name, read(name));
            write(name, i.author, desc, i.created, i.fav, valuesOf(read(name)));
            return true;
        } catch (Exception e) { return false; }
    }

    /** Proximo/anterior profile da lista (para a tecla de troca rapida). Devolve o nome carregado. */
    public static String cycle(int dir) {
        List<String> l = names();
        if (l.isEmpty()) return null;
        int idx = current == null ? -1 : l.indexOf(current);
        idx = idx < 0 ? (dir > 0 ? 0 : l.size() - 1) : Math.floorMod(idx + dir, l.size());
        return load(l.get(idx)) ? l.get(idx) : null;
    }

    // ---------- compartilhar ----------
    /** Codigo para compartilhar (cole no Discord): "DAN1:" + gzip + base64. */
    public static String export(String name) {
        name = clean(name);
        if (name == null) return null;
        try {
            JsonObject o = read(name);
            Info i = infoOf(name, o);
            JsonObject root = new JsonObject();
            JsonObject meta = new JsonObject();
            meta.addProperty("author", i.author);
            meta.addProperty("desc", i.desc);
            root.add("meta", meta);
            root.add("values", Config.GSON.toJsonTree(valuesOf(o)));
            byte[] json = root.toString().getBytes(StandardCharsets.UTF_8);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try (GZIPOutputStream gz = new GZIPOutputStream(bos)) { gz.write(json); }
            return PREFIX + Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) { return null; }
    }

    /** Aceita um codigo DAN1:... ou um JSON de profile. Salva como profile novo; devolve o nome, ou null. */
    public static String importText(String text, String wantedName) {
        try {
            if (text == null) return null;
            text = text.trim();
            String json;
            if (text.startsWith(PREFIX)) {
                if (text.length() > MAX_CODE) return null;
                byte[] raw = Base64.getDecoder().decode(text.substring(PREFIX.length()).trim());
                try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(raw))) {
                    byte[] b = gz.readNBytes(MAX_JSON + 1);
                    if (b.length > MAX_JSON) return null;
                    json = new String(b, StandardCharsets.UTF_8);
                }
            } else if (text.startsWith("{") && text.length() <= MAX_JSON) {
                json = text;
            } else {
                return null;
            }
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            Map<String, Double> values = valuesOf(o);
            if (values.isEmpty()) return null;
            Info meta = infoOf("x", o);

            String base = clean(wantedName);
            if (base == null) base = "importado";
            String name = base;
            int n = 2;
            while (Files.exists(file(name))) name = base + "-" + (n++);
            write(name, meta.author, meta.desc, System.currentTimeMillis(), false, values);
            return name;
        } catch (Exception e) {
            return null;
        }
    }

    /** Baixa um profile de um link https (ex.: arquivo "raw" do GitHub). Roda em segundo plano. */
    public static void importUrl(String url, String wantedName, Consumer<String> done) {
        Thread t = new Thread(() -> {
            String result = null;
            try {
                URI uri = URI.create(url.trim());
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) { done.accept(null); return; }
                HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
                        .followRedirects(HttpClient.Redirect.NORMAL).build();
                HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).GET().build();
                HttpResponse<InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (res.statusCode() == 200) {
                    try (InputStream in = res.body()) {
                        byte[] b = in.readNBytes(MAX_URL_BYTES + 1);
                        if (b.length <= MAX_URL_BYTES)
                            result = importText(new String(b, StandardCharsets.UTF_8), wantedName);
                    }
                }
            } catch (Exception ignored) {}
            done.accept(result);
        }, "danilo-profile-download");
        t.setDaemon(true);
        t.start();
    }
}
