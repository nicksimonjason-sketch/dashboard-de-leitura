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

    /** Palavra tocada na posição i do texto, ou null se for espaço ou pontuação. */
    public static String palavraEm(String t, int i) {
        if (i >= t.length() || !letra(t, i)) i--;
        if (i < 0 || i >= t.length() || !letra(t, i)) return null;
        int ini = i, fim = i + 1;
        while (ini > 0 && letra(t, ini - 1)) ini--;
        while (fim < t.length() && letra(t, fim)) fim++;
        return t.substring(ini, fim);
    }
    private static boolean letra(String t, int i) {
        char c = t.charAt(i);
        return Character.isLetter(c) || (c == '-' && i > 0 && i + 1 < t.length()
            && Character.isLetter(t.charAt(i - 1)) && Character.isLetter(t.charAt(i + 1)));
    }

    /** Próximo horário do lembrete (minutos desde 0h) depois de agora, em ms. */
    public static long proximoLembrete(int minutos, Calendar agora) {
        Calendar c = (Calendar) agora.clone();
        c.set(Calendar.HOUR_OF_DAY, minutos / 60); c.set(Calendar.MINUTE, minutos % 60);
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        if (!c.after(agora)) c.add(Calendar.DAY_OF_YEAR, 1);
        return c.getTimeInMillis();
    }

    /** Soma dos minutos do dia nas linhas "data|min|páginas|livro|hora". */
    public static int minutosNoDia(String sessoes, String dia) {
        int soma = 0;
        for (String l : sessoes.split("\n")) {
            String[] p = l.split("\\|", -1);
            if (p.length >= 3 && p[0].equals(dia)) try { soma += Integer.parseInt(p[1].trim()); } catch (NumberFormatException ignored) {}
        }
        return soma;
    }

    /** Só conta minuto completo: sem leitura, nada é registrado. */
    public static int minutos(long ms) {
        return ms < 60000 ? 0 : (int) Math.round(ms / 60000.0);
    }
}
