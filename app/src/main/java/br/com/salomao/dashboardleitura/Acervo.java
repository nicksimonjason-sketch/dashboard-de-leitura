package br.com.salomao.dashboardleitura;

import java.net.URLEncoder;
import java.util.*;
import org.json.*;

/** Buscas em domínio público: textos no Project Gutenberg e PDFs no Internet Archive. */
public final class Acervo {
    private Acervo() {}
    static final int ANO_LIMITE = 1930;

    public static final class Item { public String id, titulo, autor, ano; }
    public static final class Pdf { public String url; public long bytes; }

    static String cod(String s) {
        try { return URLEncoder.encode(s, "UTF-8").replace("+", "%20"); }
        catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }

    static String limparTermo(String termo) {
        return termo.replaceAll("[^\\p{L}\\p{N}\\s]", " ").replaceAll("\\s+", " ").trim();
    }

    /** Catálogo oficial do Gutenberg (OPDS), só livros em português. */
    public static String urlGutenberg(String termo) {
        String t = limparTermo(termo);
        return t.isEmpty() ? null : "https://www.gutenberg.org/ebooks/search.opds/?query=" + cod("l.pt " + t);
    }
    public static String urlTextoGutenberg(String id) { return "https://www.gutenberg.org/ebooks/" + id + ".txt.utf-8"; }
    public static String urlCapaGutenberg(String id) { return "https://www.gutenberg.org/cache/epub/" + id + "/pg" + id + ".cover.medium.jpg"; }

    private static final java.util.regex.Pattern ENTRADA = java.util.regex.Pattern.compile("(?s)<entry>(.*?)</entry>"),
            ID = java.util.regex.Pattern.compile("<id>[^<]*/ebooks/(\\d+)\\.opds</id>"),
            TITULO = java.util.regex.Pattern.compile("<title>([^<]*)</title>"),
            AUTOR = java.util.regex.Pattern.compile("<content type=\"text\">([^<]*)</content>");

    private static String achar(java.util.regex.Pattern p, String s) {
        java.util.regex.Matcher m = p.matcher(s);
        return m.find() ? m.group(1).replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&").trim() : "";
    }

    public static List<Item> lerGutenberg(String xml) {
        List<Item> l = new ArrayList<>();
        java.util.regex.Matcher m = ENTRADA.matcher(xml);
        while (m.find()) {
            Item it = new Item();
            it.id = achar(ID, m.group(1)); it.ano = "";
            it.titulo = achar(TITULO, m.group(1)).replace(" (Portuguese)", "");
            it.autor = achar(AUTOR, m.group(1));
            if (!it.id.isEmpty() && !it.titulo.isEmpty()) l.add(it);
        }
        return l;
    }

    /** Endereço da busca. O termo perde os sinais que têm função na sintaxe do site. */
    public static String urlBusca(String termo, boolean soPortugues) {
        String t = limparTermo(termo);
        if (t.isEmpty()) return null;
        String q = "(title:(" + t + ") OR creator:(" + t + ")) AND mediatype:texts AND format:pdf"
                + " AND NOT access-restricted-item:true"
                + " AND (date:[1400-01-01 TO " + ANO_LIMITE + "-12-31] OR licenseurl:*publicdomain*)"
                + (soPortugues ? " AND language:(por OR portuguese)" : "");
        return "https://archive.org/advancedsearch.php?q=" + cod(q)
                + "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&fl%5B%5D=year"
                + "&sort%5B%5D=downloads%20desc&rows=20&page=1&output=json";
    }

    /** O site devolve texto ou lista no mesmo campo. */
    static String texto(Object o) {
        if (o instanceof JSONArray) return ((JSONArray) o).optString(0, "");
        return o == null || o == JSONObject.NULL ? "" : String.valueOf(o);
    }

    public static List<Item> lerBusca(String json) throws JSONException {
        List<Item> l = new ArrayList<>();
        JSONArray docs = new JSONObject(json).getJSONObject("response").getJSONArray("docs");
        for (int i = 0; i < docs.length(); i++) {
            JSONObject d = docs.getJSONObject(i);
            Item it = new Item();
            it.id = d.optString("identifier", "");
            it.titulo = texto(d.opt("title")); it.autor = texto(d.opt("creator")); it.ano = texto(d.opt("year"));
            if (!it.id.isEmpty() && !it.titulo.isEmpty()) l.add(it);
        }
        return l;
    }

    public static String urlDetalhes(String id) { return "https://archive.org/metadata/" + cod(id); }
    public static String urlCapa(String id) { return "https://archive.org/services/img/" + cod(id); }

    /** Melhor PDF do item, ou null: livre para baixar, com texto se houver, e o menor deles. */
    public static Pdf escolherPdf(String id, String json) throws JSONException {
        JSONObject r = new JSONObject(json);
        JSONObject meta = r.optJSONObject("metadata");
        if (meta != null && "true".equals(texto(meta.opt("access-restricted-item")))) return null;
        JSONArray fs = r.optJSONArray("files");
        if (fs == null) return null;
        Pdf melhor = null; boolean melhorTemTexto = false;
        for (int i = 0; i < fs.length(); i++) {
            JSONObject f = fs.getJSONObject(i);
            String nome = f.optString("name", "");
            if (!nome.toLowerCase(Locale.ROOT).endsWith(".pdf") || "true".equals(f.optString("private"))) continue;
            boolean temTexto = f.optString("format").contains("Text PDF");
            long bytes = f.optLong("size", 0);
            boolean ganha = melhor == null || (temTexto && !melhorTemTexto)
                    || (temTexto == melhorTemTexto && bytes > 0 && (melhor.bytes <= 0 || bytes < melhor.bytes));
            if (!ganha) continue;
            melhor = new Pdf(); melhor.bytes = bytes; melhorTemTexto = temTexto;
            StringBuilder caminho = new StringBuilder();
            for (String parte : nome.split("/")) caminho.append('/').append(cod(parte));
            melhor.url = "https://archive.org/download/" + cod(id) + caminho;
        }
        return melhor;
    }

    public static String tamanho(long bytes) {
        if (bytes <= 0) return "tamanho não informado";
        return bytes < 1048576 ? Math.max(1, bytes / 1024) + " KB" : Math.round(bytes / 1048576.0) + " MB";
    }
}
