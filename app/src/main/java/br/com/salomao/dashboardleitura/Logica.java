package br.com.salomao.dashboardleitura;

import java.util.*;

/** Regras puras (sem Android), testadas em test/LogicaTest.java. */
public final class Logica {
    private Logica() {}
    /** Tira cabeçalho/licença do Gutenberg e desfaz as quebras de linha fixas. */
    public static String limpar(String t) {
        t = t.replace("\r", "");
        int ini = t.indexOf("*** START OF");
        if (ini >= 0) { int nl = t.indexOf('\n', ini); if (nl > 0) t = t.substring(nl + 1); }
        int fim = t.indexOf("*** END OF");
        if (fim > 0) t = t.substring(0, fim);
        StringBuilder sb = new StringBuilder();
        for (String par : t.split("\n\\s*\n")) {
            String limpo = par.replaceAll("\\s+", " ").trim();
            if (limpo.isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n\n");
            sb.append(limpo);
        }
        return sb.toString();
    }

    /** Divide em páginas de até max caracteres, cortando em parágrafo ou espaço. */
    public static List<String> paginar(String t, int max) {
        List<String> paginas = new ArrayList<>();
        int i = 0, n = t.length();
        while (i < n) {
            int fim = Math.min(n, i + max);
            if (fim < n) {
                int corte = t.lastIndexOf("\n\n", fim);
                if (corte < i + max / 2) corte = Math.max(t.lastIndexOf(' ', fim), t.lastIndexOf('\n', fim));
                if (corte > i) fim = corte;
            }
            String pagina = t.substring(i, fim).trim();
            if (!pagina.isEmpty()) paginas.add(pagina);
            i = fim;
        }
        if (paginas.isEmpty()) paginas.add("");
        return paginas;
    }

    public static int contarPalavras(String t) {
        String s = t.trim();
        return s.isEmpty() ? 0 : s.split("\\s+").length;
    }

    public static int ppm(int palavras, long ms) {
        return ms <= 0 ? 0 : (int) Math.round(palavras * 60000.0 / ms);
    }

    /** Só conta minuto completo: sem leitura, nada é registrado. */
    public static int minutos(long ms) {
        return ms < 60000 ? 0 : (int) Math.round(ms / 60000.0);
    }
}
