package com.gabeefranco.ui;

import com.gabeefranco.entidades.EntradaRankingEvento;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/** Funcionalidade 8: ranking de eventos por quantidade de ingressos vendidos. */
@Route(value = "ranking", layout = LayoutPrincipal.class)
@PageTitle("Ranking de eventos")
public class RankingEventosView extends VerticalLayout {

    private final Grid<EntradaRankingEvento> gridRanking = new Grid<>(EntradaRankingEvento.class, false);

    public RankingEventosView() {
        configurarComponentes();
        montarTela();
    }

    private void configurarComponentes() {
        setSizeFull();

        gridRanking.addColumn(EntradaRankingEvento::posicao).setHeader("Posição");
        gridRanking.addColumn(entrada -> entrada.evento().titulo()).setHeader("Evento");
        gridRanking.addColumn(EntradaRankingEvento::ingressosVendidos).setHeader("Ingressos vendidos");
        gridRanking.setSizeFull();
    }

    private void montarTela() {
        add(new H2("Ranking de eventos"), gridRanking);
        atualizarRanking();
    }

    private void atualizarRanking() {
        // TODO: consultar os eventos ordenados pela quantidade de ingressos vendidos (decrescente)
        //       e preencher gridRanking.setItems(...).
        gridRanking.setItems();
    }
}
