package br.com.bassi.tessera.ticket.service;

import java.util.UUID;

public interface EstrategiaEstoque {

    void reservar(UUID loteId, int quantidade);
}
