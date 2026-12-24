package br.com.salomao.dashboardleitura;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import java.util.HashMap;
import java.util.Map;

/** Letras dos livros. As licenças (SIL OFL) estão em assets/fontes. */
final class Fontes {
    private Fontes() {}
    static final int MENOR = 12, MAIOR = 40;
    /** código, nome na tela, arquivo em assets/fontes ("" = letra do próprio celular). */
    static final String[][] LISTA = {
        {"classica", "Clássica", ""}, {"literata", "Literata", "literata.ttf"}, {"lora", "Lora", "lora.ttf"},
        {"simples", "Simples", ""}, {"atkinson", "Bem nítida", "atkinson.ttf"}, {"dislexia", "Para dislexia", "opendyslexic.otf"}};
    private static final Map<String, Typeface> prontas = new HashMap<>();

    /** Posição da letra escolhida; respeita a escolha feita na versão 1.4. */
    static int escolhida(SharedPreferences p) {
        String c = p.getString("leitor_fonte", p.getBoolean("leitor_serifa", true) ? "classica" : "simples");
        for (int i = 0; i < LISTA.length; i++) if (LISTA[i][0].equals(c)) return i;
        return 0;
    }
    static Typeface letra(MainActivity m, int i) {
        String[] f = LISTA[i];
        if (f[2].isEmpty()) return f[0].equals("simples") ? Typeface.SANS_SERIF : Typeface.SERIF;
        Typeface t = prontas.get(f[0]);
        if (t == null) {
            try { t = Typeface.createFromAsset(m.getAssets(), "fontes/" + f[2]); }
            catch (RuntimeException e) { t = Typeface.SERIF; }
            prontas.put(f[0], t);
        }
        return t;
    }
    static int tamanho(SharedPreferences p) { return Math.max(MENOR, Math.min(MAIOR, p.getInt("fonte", 18))); }
}
