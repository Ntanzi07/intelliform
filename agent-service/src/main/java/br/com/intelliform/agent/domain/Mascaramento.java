package br.com.intelliform.agent.domain;

/** RNF03 — minimização de dados pessoais no que é entregue ao LLM. */
public final class Mascaramento {

    private Mascaramento() {
    }

    /** ana.souza@empresa.com → a***@empresa.com */
    public static String email(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int arroba = email.indexOf('@');
        return email.charAt(0) + "***" + email.substring(arroba);
    }
}
