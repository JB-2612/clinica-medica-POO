package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Especialidade;
import br.uece.clinica.model.Paciente;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import java.util.LinkedHashSet;
import java.util.Set;

public class CadastroController {
    @FXML private ComboBox<String> perfil;
    @FXML private TextField nome, login, idade, valorBase;
    @FXML private CheckBox unimed, hapvida, bradesco, sulAmerica;
    @FXML private PasswordField senha;
    @FXML private ComboBox<String> plano;
    @FXML private ComboBox<Especialidade> especialidade;
    @FXML private VBox camposPaciente, camposMedico;

    @FXML
    private void initialize() {
        perfil.getItems().addAll("Paciente", "Médico");
        perfil.setValue("Paciente");
        plano.getItems().addAll(ClinicaService.PLANOS);
        plano.setValue(Paciente.SEM_PLANO);
        especialidade.getItems().addAll(Especialidade.values());
        especialidade.setValue(Especialidade.CLINICA_GERAL);
        alternarCampos();
        atualizarPlanosPermitidos();
    }

    
    @FXML
    private void alternarCampos() {
        boolean paciente = "Paciente".equals(perfil.getValue());
        camposPaciente.setVisible(paciente);
        camposPaciente.setManaged(paciente);
        camposMedico.setVisible(!paciente);
        camposMedico.setManaged(!paciente);
        if (!paciente) atualizarPlanosPermitidos();
    }

    @FXML
    private void atualizarPlanosPermitidos() {
        boolean dermatologia = especialidade.getValue() == Especialidade.DERMATOLOGIA;
        hapvida.setDisable(dermatologia);
        sulAmerica.setDisable(dermatologia);
        if (dermatologia) {
            hapvida.setSelected(false);
            sulAmerica.setSelected(false);
        }
    }

    private Set<String> planosSelecionados() {
        Set<String> planos = new LinkedHashSet<>();
        if (unimed.isSelected()) planos.add("Unimed");
        if (hapvida.isSelected()) planos.add("Hapvida");
        if (bradesco.isSelected()) planos.add("Bradesco");
        if (sulAmerica.isSelected()) planos.add("SulAmérica");
        return planos;
    }

    @FXML
    private void criar() {
        try {
            ClinicaService servico = Main.getServico();
            if ("Paciente".equals(perfil.getValue())) {
                servico.cadastrarPaciente(login.getText(), nome.getText(), senha.getText(),
                        Formatador.lerIdade(idade.getText()), plano.getValue());
            } else {
                servico.cadastrarMedico(login.getText(), nome.getText(), senha.getText(),
                        especialidade.getValue(), planosSelecionados(),
                        Formatador.lerValor(valorBase.getText()));
            }
            Mensagens.sucesso("Conta criada. Agora faça login com suas credenciais.");
            Main.abrirLogin();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }

    @FXML
    private void voltar() {
        Main.abrirLogin();
    }
}
