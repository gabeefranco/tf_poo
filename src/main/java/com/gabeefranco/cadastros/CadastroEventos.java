package com.gabeefranco.cadastros;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import com.gabeefranco.Sistema;
import com.gabeefranco.consultas.MetodoConsultaEventos;
import com.gabeefranco.dto.CriarEventoDTO;
import com.gabeefranco.entidades.EntradaRankingEvento;
import com.gabeefranco.entidades.Evento;

public class CadastroEventos {
  private List<Evento> eventos;
  private Long lastId = 0L;

  public CadastroEventos() {
    eventos = new ArrayList<>();
  }

  public Evento criarEvento(CriarEventoDTO dto) {
    String id = "E" + ++lastId;
    Evento e = new Evento(id, dto.titulo(), dto.descricao(), dto.data(), dto.local(), dto.capacidadeMaxima(), dto.precoBase(), dto.horarioInicio());
    eventos.add(e);
    return e;
  }

  public List<Evento> getEventos() {
    return eventos;
  }

  public List<Evento> consultaEventos(MetodoConsultaEventos metodo) {
    return metodo.consulta(eventos);
  }
  public Evento getEventoPorId(String eventoid){
      for(Evento e : eventos){
        if(e.id().equals(eventoid)){
          return e;
        }
      }
      return null;
  }

  public List<EntradaRankingEvento> getRanking() {
    CadastroVendas cv = Sistema.getCadastroVendas();

    List<EntradaRankingEvento> ordenadas = eventos.stream()
        .map(e -> new EntradaRankingEvento(0, e, cv.getQuantidadeVendida(e.id())))
        .sorted(Comparator.comparingInt(EntradaRankingEvento::ingressosVendidos).reversed())
        .toList();

    return IntStream.range(0, ordenadas.size())
        .mapToObj(i -> new EntradaRankingEvento(i + 1, ordenadas.get(i).evento(), ordenadas.get(i).ingressosVendidos()))
        .toList();
  }
}
