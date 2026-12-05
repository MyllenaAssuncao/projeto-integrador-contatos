public record Contato(String nome, String setor, String ramal, String email) {

    public String paraProtocolo() {
        return "CONTATO;" + nome + ";" + setor + ";" + ramal + ";" + email;
    }
}
