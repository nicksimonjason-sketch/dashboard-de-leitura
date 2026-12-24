package br.com.salomao.dashboardleitura;

import org.json.*;
import java.net.URLEncoder;
import java.util.*;

/** Significados no Wikcionário em português. */
public final class Dicionario {
    private Dicionario() {}
    private static final List<String> CLASSES = Arrays.asList("substantivo", "adjetivo", "verbo", "advérbio", "preposição", "conjunção",
        "pronome", "interjeição", "numeral", "artigo", "contração", "locução", "expressão", "forma", "acrônimo", "sigla", "abreviatura", "particípio", "gerúndio");

    /** Formas a tentar, uma por consulta: minúsculas, como estava escrito (nomes próprios), singular e masculino. */
    public static List<String> tentativas(String palavra) {
        String p = palavra.trim(), min = p.toLowerCase(new Locale("pt", "BR"));
        Set<String> l = new LinkedHashSet<>(Arrays.asList(min, p));
        String s = min.length() > 3 && min.endsWith("s") ? min.substring(0, min.length() - 1) : min;
        l.add(s);
        if (s.length() > 3 && s.endsWith("a")) l.add(s.substring(0, s.length() - 1) + "o");
        return new ArrayList<>(l);
    }
    public static String url(String palavra) {
        try {
            return "https://pt.wiktionary.org/w/api.php?action=query&format=json&redirects=1&prop=extracts&explaintext=1&titles="
                + URLEncoder.encode(palavra, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }

    /** Resumo dos significados em português, ou "" se não houver. */
    public static String ler(String json) throws JSONException {
        JSONObject paginas = new JSONObject(json).getJSONObject("query").optJSONObject("pages");
        if (paginas == null) return "";
        for (Iterator<String> k = paginas.keys(); k.hasNext(); ) {
            String r = resumir(paginas.getJSONObject(k.next()).optString("extract", ""));
            if (!r.isEmpty()) return r;
        }
        return "";
    }

    static String resumir(String extrato) {
        StringBuilder s = new StringBuilder();
        boolean portugues = false, dentro = false;
        int n = 0;
        for (String bruta : extrato.split("\n")) {
            String l = bruta.trim();
            if (l.isEmpty()) continue;
            if (l.startsWith("=")) {
                int nivel = 0; while (nivel < l.length() && l.charAt(nivel) == '=') nivel++;
                String nome = l.replace("=", "").trim();
                String min = nome.toLowerCase(new Locale("pt", "BR"));
                if (nivel == 1) { portugues = min.startsWith("português"); dentro = false; continue; }
                dentro = false;
                if (portugues) for (String c : CLASSES) if (min.startsWith(c) && !min.contains("alternativa")) dentro = true;
                if (dentro) { if (s.length() > 0) s.append("\n"); s.append(nome).append("\n"); n = 0; }
                continue;
            }
            if (!dentro || n >= 4 || ehGramatica(l) || (n > 0 && l.matches("(?s)[\\p{Lu}\\d“\"].*[.!?”\"]"))) continue; // frase começada em maiúscula: exemplo de uso
            s.append("• ").append(l).append("\n"); n++;
        }
        String r = s.toString().trim();
        return r.contains("•") ? r : "";
    }
    /** Linha de abertura do verbete ("ca.sa, feminino") ou tabela de flexão, sem significado. */
    private static boolean ehGramatica(String l) {
        return l.matches("(?iU)[\\p{L}.·\\-/ ]{1,40},?\\s*(próprio|comum|masculino|feminino|transitivo|intransitivo|pronominal|defectivo|de dois gêneros|comum aos dois géneros|invariável).{0,60}")
            || l.matches("[\\p{L}]+([.·:][\\p{L}]+)+\\b.{0,60}") || l.matches("(?i)(singular|plural|masculino|feminino).{0,30}");
    }
}
