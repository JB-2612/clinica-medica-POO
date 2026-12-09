package br.uece.clinica.controller;

import javafx.scene.control.Alert;


public class Mensagens {
    public static void sucesso(String texto) {
        mostrar(Alert.AlertType.INFORMATION, "Tudo certo!", texto);
    }

    public static void erro(RuntimeException erro) {
        String texto = erro.getMessage() == null ? "Erro inesperado." : erro.getMessage();
        mostrar(Alert.AlertType.ERROR, "Não foi possível concluir", texto);
    }

    private static void mostrar(Alert.AlertType tipo, String cabecalho, String texto) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle("Clínica Médica");
        alerta.setHeaderText(cabecalho);
        alerta.setContentText(texto);
        alerta.showAndWait();
    }
}
