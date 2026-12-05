import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

/**
 * Proteção da comunicação com TLS (biblioteca JSSE, já incluída no Java).
 *
 *  - O SERVIDOR usa o arquivo certs/servidor.p12 (chave privada + certificado).
 *  - O CLIENTE usa o arquivo certs/truststore.p12, que guarda somente o
 *    certificado do servidor. Se o servidor apresentar outro certificado,
 *    o cliente recusa a conexão.
 *
 * Tudo é carregado aqui, no código, então não é preciso passar opções
 * -Djavax.net.ssl... na linha de comando.
 */
public final class Seguranca {

    /** Versões de TLS aceitas. Versões antigas e inseguras ficam desligadas. */
    public static final String[] PROTOCOLOS = {"TLSv1.3", "TLSv1.2"};

    private Seguranca() { }

    public static SSLContext contextoServidor() throws IOException, GeneralSecurityException {
        KeyStore chaves = carregar("certs/servidor.p12");

        KeyManagerFactory fabrica = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        fabrica.init(chaves, Config.SENHA.toCharArray());

        SSLContext contexto = SSLContext.getInstance("TLS");
        contexto.init(fabrica.getKeyManagers(), null, null);
        return contexto;
    }

    public static SSLContext contextoCliente() throws IOException, GeneralSecurityException {
        KeyStore confiaveis = carregar("certs/truststore.p12");

        TrustManagerFactory fabrica = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        fabrica.init(confiaveis);

        SSLContext contexto = SSLContext.getInstance("TLS");
        contexto.init(null, fabrica.getTrustManagers(), null);
        return contexto;
    }

    private static KeyStore carregar(String relativo) throws IOException, GeneralSecurityException {
        Path caminho = Config.arquivo(relativo);
        if (!Files.exists(caminho)) {
            throw new IOException("Arquivo de certificado não encontrado: " + caminho
                    + " (rode gerar-certificados para criá-lo)");
        }
        KeyStore repositorio = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(caminho)) {
            repositorio.load(in, Config.SENHA.toCharArray());
        }
        return repositorio;
    }
}
