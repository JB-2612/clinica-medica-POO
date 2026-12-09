package br.uece.clinica;

import br.uece.clinica.repository.BancoDados;
import br.uece.clinica.service.ClinicaService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Screen;
import javafx.stage.Stage;
import java.io.IOException;


public class Main extends Application {
    
    private static final double LARGURA_PADRAO = 1280;
    private static final double ALTURA_PADRAO = 800;
    private static final double LARGURA_MINIMA = 1000;
    private static final double ALTURA_MINIMA = 680;

    private static Stage janela;
    private static ClinicaService servico;

    @Override
    public void start(Stage stage) {
        janela = stage;
        janela.setMinWidth(LARGURA_MINIMA);
        janela.setMinHeight(ALTURA_MINIMA);
        definirTamanhoPadrao();
        try {
            servico = new ClinicaService(new BancoDados());
            abrirLogin();
        } catch (RuntimeException erro) {
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("Clínica Médica — falha na inicialização");
            alerta.setHeaderText("Não foi possível acessar o banco de dados MySQL.");
            alerta.setContentText(erro.getMessage());
            alerta.showAndWait();
            Platform.exit();
        }
    }

    
    @Override
    public void stop() {
        if (servico != null) servico.fechar();
    }

    public static ClinicaService getServico() {
        return servico;
    }

    
    public static Parent carregarTela(String nome) {
        try {
            return FXMLLoader.load(Main.class.getResource("/view/" + nome + ".fxml"));
        } catch (IOException erro) {
            throw new IllegalStateException("Falha ao abrir o FXML: " + nome, erro);
        }
    }

    
    
    private static void definirTamanhoPadrao() {
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        janela.setWidth(Math.max(LARGURA_MINIMA, Math.min(LARGURA_PADRAO, area.getWidth())));
        janela.setHeight(Math.max(ALTURA_MINIMA, Math.min(ALTURA_PADRAO, area.getHeight())));
        janela.centerOnScreen();
    }

    
    
    private static void abrirTela(String tela, String titulo) {
        Parent raiz = carregarTela(tela);
        if (janela.getScene() == null) {
            janela.setScene(new Scene(raiz));
        } else {
            janela.getScene().setRoot(raiz);
        }
        janela.setTitle("Clínica Médica • " + titulo);
        janela.show();
    }

    public static void abrirLogin() { abrirTela("login", "Login"); }
    public static void abrirCadastro() { abrirTela("cadastro", "Criar conta"); }
    public static void abrirPainel() { abrirTela("painel", "Painel"); }

    public static void sair() {
        servico.sair();
        abrirLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
