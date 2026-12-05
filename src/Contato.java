/** Um contato da instituição: nome, setor, ramal e e-mail institucional. */
public record Contato(String nome, String setor, String ramal, String email) {

    /** Formato usado na comunicação: CONTATO;nome;setor;ramal;email */
    public String paraProtocolo() {
        return "CONTATO;" + nome + ";" + setor + ";" + ramal + ";" + email;
    }
}
