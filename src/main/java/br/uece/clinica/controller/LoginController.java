package br.uece.clinica.controller;

import br.uece.clinica.Main;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML private TextField usuario;
    @FXML private PasswordField senha;

    @FXML
    private void entrar() {
        try {
            Main.getServico().entrar(usuario.getText(), senha.getText());
            Main.abrirPainel();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }

    @FXML
    private void cadastrar() {
        Main.abrirCadastro();
    }
}
