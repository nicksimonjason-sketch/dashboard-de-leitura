package br.com.salomao.dashboardleitura;

import org.json.*;
import java.util.*;

/** Anotação de um livro (titulo vazio = sem livro; pagina 0 = sem página). */
public final class Anotacao {
    public final String titulo, texto; public final int pagina; public final long quando;
    public Anotacao(String titulo, int pagina, String texto, long quando) {
        this.titulo = titulo; this.pagina = pagina; this.texto = texto; this.quando = quando;
    }
    public static String escrever(List<Anotacao> l) {
        try {
            JSONArray a = new JSONArray();
            for (Anotacao n : l) a.put(new JSONObject().put("titulo", n.titulo).put("pagina", n.pagina).put("texto", n.texto).put("quando", n.quando));
            return a.toString();
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }
    public static List<Anotacao> ler(String s) {
        List<Anotacao> l = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                l.add(new Anotacao(o.getString("titulo"), o.getInt("pagina"), o.getString("texto"), o.getLong("quando")));
            }
        } catch (JSONException e) { throw new IllegalArgumentException("anotações inválidas", e); }
        return l;
    }
    /** Agrupa por livro. Livros e anotações na ordem da lista (mais recentes primeiro). */
    public static Map<String, List<Anotacao>> porLivro(List<Anotacao> l) {
        Map<String, List<Anotacao>> m = new LinkedHashMap<>();
        for (Anotacao n : l) {
            List<Anotacao> g = m.get(n.titulo);
            if (g == null) { g = new ArrayList<>(); m.put(n.titulo, g); }
            g.add(n);
        }
        return m;
    }
}
