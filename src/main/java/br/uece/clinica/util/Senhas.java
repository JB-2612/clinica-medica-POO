package br.uece.clinica.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;


public class Senhas {
    private static final int ITERACOES = 120000;

    public static String criarHash(String senha) {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal) + ":" + calcular(senha, sal);
    }

    public static boolean conferir(String senha, String hashSalvo) {
        try {
            String[] partes = hashSalvo.split(":", -1);
            if (partes.length != 2) return false;
            byte[] sal = Base64.getDecoder().decode(partes[0]);
            String esperado = calcular(senha, sal);
            return MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                    partes[1].getBytes(StandardCharsets.UTF_8));
        } catch (Exception erro) {
            return false;
        }
    }

    private static String calcular(String senha, byte[] sal) {
        PBEKeySpec chave = new PBEKeySpec(senha.toCharArray(), sal, ITERACOES, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(chave).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception erro) {
            throw new IllegalStateException("Não foi possível proteger a senha.", erro);
        } finally {
            chave.clearPassword();
        }
    }
}
