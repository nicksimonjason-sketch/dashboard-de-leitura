package br.com.salomao.dashboardleitura;

import org.json.*;
import java.util.*;

/** Converte tudo o que está salvo em texto JSON e de volta, guardando o tipo de cada valor. */
public final class Backup {
    public static String escrever(String app, Map<String, ?> dados) {
        try {
            JSONObject d = new JSONObject();
            for (Map.Entry<String, ?> e : dados.entrySet()) {
                Object v = e.getValue();
                String t = v instanceof Boolean ? "b" : v instanceof Integer ? "i" : v instanceof Long ? "l" : v instanceof String ? "s" : null;
                if (t != null) d.put(e.getKey(), new JSONArray().put(t).put(v instanceof Long ? String.valueOf(v) : v));
            }
            return new JSONObject().put("app", app).put("formato", 1).put("dados", d).toString();
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }
    /** @throws IllegalArgumentException se o arquivo não for um backup deste app. */
    public static Map<String, Object> ler(String app, String texto) {
        try {
            JSONObject r = new JSONObject(texto);
            if (!app.equals(r.getString("app")) || r.getInt("formato") != 1) throw new IllegalArgumentException("outro app");
            JSONObject d = r.getJSONObject("dados");
            Map<String, Object> m = new HashMap<>();
            for (Iterator<String> k = d.keys(); k.hasNext(); ) {
                String chave = k.next();
                JSONArray v = d.getJSONArray(chave);
                String t = v.getString(0);
                if (t.equals("b")) m.put(chave, v.getBoolean(1));
                else if (t.equals("i")) m.put(chave, v.getInt(1));
                else if (t.equals("l")) m.put(chave, Long.parseLong(v.getString(1)));
                else if (t.equals("s")) m.put(chave, v.getString(1));
                else throw new IllegalArgumentException("tipo " + t);
            }
            return m;
        } catch (JSONException | NumberFormatException e) { throw new IllegalArgumentException("arquivo inválido", e); }
    }
}
