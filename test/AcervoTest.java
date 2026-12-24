import br.com.salomao.dashboardleitura.Acervo;
import java.net.URLDecoder;
import java.util.List;

public class AcervoTest {
    static int falhas = 0;
    static void ok(boolean c, String nome) { if (!c) { falhas++; System.out.println("FALHOU: " + nome); } }
    public static void main(String[] a) throws Exception {
        String u = Acervo.urlBusca("Machado (de) \"Assis\": *", true);
        String q = URLDecoder.decode(u, "UTF-8");
        ok(q.contains("title:(Machado de Assis)"), "termo limpo");
        ok(q.contains("language:(por OR portuguese)") && q.contains("NOT access-restricted-item:true"), "filtros");
        ok(!u.contains(" ") && !u.contains("["), "endereço codificado");
        ok(!Acervo.urlBusca("Camões", false).contains("language"), "outros idiomas");
        ok(Acervo.urlBusca(" ?! ", true) == null, "termo vazio");

        List<Acervo.Item> l = Acervo.lerBusca("{\"response\":{\"docs\":[{\"identifier\":\"x1\",\"title\":\"Iracema\",\"creator\":[\"Alencar\",\"Outro\"],\"year\":1865},{\"identifier\":\"x2\"}]}}");
        ok(l.size() == 1 && l.get(0).autor.equals("Alencar") && l.get(0).ano.equals("1865"), "ler busca");

        String m = "{\"metadata\":{},\"files\":[{\"name\":\"a.txt\",\"size\":\"1\"},{\"name\":\"img.pdf\",\"format\":\"Image Container PDF\",\"size\":\"100\"},"
            + "{\"name\":\"sub/li vro.pdf\",\"format\":\"Text PDF\",\"size\":\"5242880\"},{\"name\":\"p.pdf\",\"format\":\"Text PDF\",\"size\":\"5\",\"private\":\"true\"}]}";
        Acervo.Pdf p = Acervo.escolherPdf("x1", m);
        ok(p != null && p.url.equals("https://archive.org/download/x1/sub/li%20vro.pdf") && p.bytes == 5242880, "melhor pdf");
        ok(Acervo.escolherPdf("x", "{\"metadata\":{\"access-restricted-item\":\"true\"},\"files\":[{\"name\":\"a.pdf\"}]}") == null, "emprestimo recusado");
        ok(Acervo.escolherPdf("x", "{}") == null, "item vazio");
        ok(Acervo.tamanho(5242880).equals("5 MB"), "tamanho");
        List<Acervo.Item> g = Acervo.lerGutenberg("<feed><title>x</title><entry><id>https://www.gutenberg.org/ebooks/55752.opds</id><title>Dom &amp; Casmurro (Portuguese)</title>\n<content type=\"text\">Machado de Assis</content></entry>"
            + "<entry><id>https://www.gutenberg.org/ebooks.opds/</id><title>No records found.</title></entry></feed>");
        ok(g.size() == 1 && g.get(0).id.equals("55752") && g.get(0).titulo.equals("Dom & Casmurro") && g.get(0).autor.equals("Machado de Assis"), "ler gutenberg");
        System.out.println(falhas == 0 ? "ACERVO: TODOS OS TESTES PASSARAM" : falhas + " falha(s)");
        System.exit(falhas == 0 ? 0 : 1);
    }
}
