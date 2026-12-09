package br.uece.clinica.controller;

import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;



public class CartaoCell extends ListCell<String> {
    private final Label titulo = new Label();
    private final Label subtitulo = new Label();
    private final VBox cartao = new VBox(5, titulo, subtitulo);

    public CartaoCell() {
        titulo.getStyleClass().add("list-title");
        subtitulo.getStyleClass().add("list-subtitle");
        subtitulo.setWrapText(true);
        cartao.getStyleClass().add("list-card");
        cartao.setMaxWidth(Double.MAX_VALUE);
    }

    @Override
    protected void updateItem(String texto, boolean vazio) {
        super.updateItem(texto, vazio);
        if (vazio || texto == null) {
            setText(null);
            setGraphic(null);
        } else {
            String[] partes = texto.split("\n", 2);
            titulo.setText(partes[0]);
            subtitulo.setText(partes.length > 1 ? partes[1] : "");
            setText(null);
            setGraphic(cartao);
        }
    }

    public static String texto(String titulo, String subtitulo) {
        return titulo + "\n" + subtitulo;
    }

    public static void aplicarEm(ListView<String> lista) {
        lista.setCellFactory(l -> new CartaoCell());
    }
}
