import java.io.Console;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configurações gerais e localização dos arquivos do projeto.
 *
 * A pasta raiz do projeto é a que contém a subpasta "certs". Ela é procurada
 * a partir da pasta de execução, subindo alguns níveis. Assim o programa
 * funciona mesmo quando a IDE executa a partir de outra pasta.
 */
public final class Config {

    public static final int PORTA = 5000;
    public static final String HOST_PADRAO = "localhost";

    /** Senha dos arquivos de certificado. Em produção ela ficaria fora do código. */
    public static final String SENHA = "pi3-seguranca";

    /** Tempo máximo (ms) de conexão com o servidor. */
    public static final int TIMEOUT_CONEXAO_MS = 5_000;

    /** Tempo máximo (ms) sem atividade antes de o servidor encerrar uma conexão. */
    public static final int TIMEOUT_INATIVIDADE_MS = 5 * 60 * 1000;

    /** Tamanho máximo de um texto de busca. */
    public static final int TAMANHO_MAX_BUSCA = 60;

    private Config() { }

    /**
     * Ajusta a saída de texto para a codificação do console, para que os
     * acentos apareçam corretamente (principalmente no CMD do Windows).
     */
    public static void configurarConsole() {
        Console console = System.console();
        if (console != null) {
            System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, console.charset()));
        }
    }

    public static Path raiz() {
        Path pasta = Path.of("").toAbsolutePath();
        for (int i = 0; i < 4 && pasta != null; i++) {
            if (Files.isDirectory(pasta.resolve("certs"))) {
                return pasta;
            }
            pasta = pasta.getParent();
        }
        return Path.of("").toAbsolutePath();
    }

    public static Path arquivo(String relativo) {
        return raiz().resolve(relativo);
    }
}
