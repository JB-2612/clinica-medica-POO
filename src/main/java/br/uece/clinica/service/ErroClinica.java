package br.uece.clinica.service;


public class ErroClinica extends RuntimeException {
    public ErroClinica(String mensagem) { super(mensagem); }
    public ErroClinica(String mensagem, Throwable causa) { super(mensagem, causa); }
}
