import java.io.Console;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {

    public static final int PORTA = 5000;
    public static final String HOST_PADRAO = "localhost";

    public static final String SENHA = "pi3-seguranca";

    public static final int TIMEOUT_CONEXAO_MS = 5_000;

    public static final int TIMEOUT_INATIVIDADE_MS = 5 * 60 * 1000;

    public static final int TAMANHO_MAX_BUSCA = 60;

    private Config() { }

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
