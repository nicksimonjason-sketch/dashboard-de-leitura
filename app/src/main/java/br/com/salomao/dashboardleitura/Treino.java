package br.com.salomao.dashboardleitura;

import java.text.Normalizer;
import java.util.*;

/** Regras puras do leitor e dos exercícios (sem Android), testadas em test/TreinoTest.java. */
public final class Treino {
    private Treino() {}

    public static final class Marco {
        public final int pagina; public final String texto;
        public Marco(int pagina, String texto) { this.pagina = pagina; this.texto = texto; }
    }

    private static final String ROMANO = "(?=[IVXLC])(C{0,3})(XC|XL|L?X{0,3})(IX|IV|V?I{0,3})";

    static boolean ehTitulo(String p) {
        if (p.length() > 70 || p.isEmpty()) return false;
        if (p.matches("(?iu)(cap[ií]tulo|livro|parte|canto|pr[óo]logo|ep[íi]logo|introdu[çc][ãa]o|pref[áa]cio)\\b.*") && !p.matches(".*[,;:]")) return true;
        return p.matches(ROMANO + "[.:]?") || p.matches(ROMANO + "([.:]| [—–-]) ?\\p{Lu}.*");
    }

    /** Capítulos encontrados no texto, com a página (a partir de 0). */
    public static List<Marco> capitulos(List<String> paginas) {
        List<Marco> l = new ArrayList<>();
        for (int i = 0; i < paginas.size(); i++) {
            String[] ps = paginas.get(i).split("\n\n");
            for (int k = 0; k < ps.length; k++) {
                String p = ps[k].trim();
                if (!ehTitulo(p)) continue;
                // "I" seguido de uma linha curta: o nome do capítulo vem embaixo
                String prox = k + 1 < ps.length ? ps[k + 1].trim() : "";
                if (Logica.contarPalavras(p) <= 2 && !prox.isEmpty() && prox.length() <= 70 && !ehTitulo(prox) && prox.matches("(?s)[^—–\\-].*[^,;:]")) { p += " — " + prox; k++; }
                l.add(new Marco(i, p));
            }
        }
        return l;
    }

    /** Minúsculas e sem acento, com o mesmo tamanho do original. */
    public static String simples(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c > 127) c = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).charAt(0);
            b.append(Character.toLowerCase(c));
        }
        return b.toString();
    }

    /** Páginas em que o termo aparece, com o trecho em volta (uma por página). */
    public static List<Marco> buscar(List<String> paginas, String termo, int max) {
        List<Marco> l = new ArrayList<>();
        String t = simples(termo.trim());
        if (t.isEmpty()) return l;
        for (int i = 0; i < paginas.size() && l.size() < max; i++) {
            String p = paginas.get(i);
            int k = simples(p).indexOf(t);
            if (k < 0) continue;
            int a = Math.max(0, k - 35), b = Math.min(p.length(), k + t.length() + 35);
            l.add(new Marco(i, (a > 0 ? "…" : "") + p.substring(a, b).replace("\n", " ") + (b < p.length() ? "…" : "")));
        }
        return l;
    }

    /** Tempo de um grupo de palavras; o fim de frase ganha uma pausa. */
    public static long duracao(int palavras, String ultima, int ppm) {
        double t = 60000.0 * palavras / Math.max(50, ppm);
        if (ultima.matches("(?s).*[.!?…][”\"»)]*")) t *= 1.6;
        else if (ultima.matches("(?s).*[,;:]")) t *= 1.25;
        return Math.round(t);
    }

    /** Início e fim de cada grupo de n palavras. O grupo não atravessa o fim da frase. */
    public static List<int[]> grupos(String t, int n) {
        List<int[]> l = new ArrayList<>();
        int i = 0, ini = -1, fim = 0, conta = 0;
        while (true) {
            while (i < t.length() && Character.isWhitespace(t.charAt(i))) i++;
            if (i >= t.length()) break;
            int a = i;
            while (i < t.length() && !Character.isWhitespace(t.charAt(i))) i++;
            if (ini < 0) ini = a;
            fim = i; conta++;
            if (conta == n || t.substring(a, i).matches(".*[.!?…]")) { l.add(new int[]{ini, fim, conta}); ini = -1; conta = 0; }
        }
        if (ini >= 0) l.add(new int[]{ini, fim, conta});
        return l;
    }

    /** Perguntas "que palavra o autor usou?": {frase com lacuna, certa, errada, errada}. */
    public static List<String[]> lacunas(String texto, int quantas, Random r) {
        List<String[]> saida = new ArrayList<>();
        Set<String> todas = new LinkedHashSet<>();
        for (String p : texto.split("[^\\p{L}\\-]+")) if (serve(p)) todas.add(p);
        List<String> frases = new ArrayList<>();
        for (String f : texto.split("(?<=[.!?…])\\s+|\n\n")) {
            int n = Logica.contarPalavras(f);
            if (n >= 6 && n <= 45) frases.add(f.trim());
        }
        Collections.shuffle(frases, r);
        Set<String> usadas = new HashSet<>();
        for (String f : frases) {
            if (saida.size() == quantas) break;
            List<String> alvos = new ArrayList<>();
            for (String p : f.split("[^\\p{L}\\-]+")) if (serve(p) && !usadas.contains(p) && vezes(f, p) == 1) alvos.add(p);
            if (alvos.isEmpty()) continue;
            final String alvo = alvos.get(r.nextInt(alvos.size()));
            List<String> outras = new ArrayList<>();
            for (String p : todas) if (!p.equals(alvo) && vezes(f, p) == 0) outras.add(p);
            if (outras.size() < 2) continue;
            Collections.shuffle(outras, r);
            // parecidas primeiro: mesma terminação e tamanho próximo
            Collections.sort(outras, new Comparator<String>() {
                public int compare(String a, String b) { return distancia(a, alvo) - distancia(b, alvo); }
            });
            usadas.add(alvo);
            saida.add(new String[]{f.replaceFirst("(?<!\\p{L})" + alvo + "(?!\\p{L})", "______"), alvo, outras.get(0), outras.get(1)});
        }
        return saida;
    }
    private static boolean serve(String p) { return p.length() >= 5 && p.matches("\\p{Ll}+"); }
    private static int vezes(String f, String p) {
        int n = 0;
        for (String x : f.split("[^\\p{L}\\-]+")) if (x.equalsIgnoreCase(p)) n++;
        return n;
    }
    private static int distancia(String a, String b) {
        int fim = 0;
        while (fim < 3 && a.charAt(a.length() - 1 - fim) == b.charAt(b.length() - 1 - fim)) fim++;
        return (3 - fim) * 4 + Math.abs(a.length() - b.length());
    }

    /** Exercícios feitos hoje, a partir de "data|letras". */
    public static String feitosHoje(String salvo, String hoje) { return salvo.startsWith(hoje + "|") ? salvo.substring(hoje.length() + 1) : ""; }
}
