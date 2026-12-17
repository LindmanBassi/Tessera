package br.com.bassi.tessera.ticket.repository;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.domain.ChaveIdempotencia;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.domain.Pedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ChaveIdempotenciaRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ChaveIdempotenciaRepository chaveIdempotenciaRepository;

    private Lote pista;

    @BeforeEach
    void setUp() {
        var show = em.persist(new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z")));
        pista = em.persist(new Lote(show, "Pista", new BigDecimal("150.00"), 10));
    }

    private ChaveIdempotencia registrar(UUID chave) {
        var pedido = em.persist(new Pedido(pista, 1));
        return chaveIdempotenciaRepository.saveAndFlush(new ChaveIdempotencia(chave, pedido));
    }

    @Nested
    class salvar {

        @Test
        @DisplayName("Deve recusar a mesma chave duas vezes")
        void deveRecusarChaveRepetida() {

            //Arrange
            var chave = UUID.randomUUID();
            registrar(chave);

            //Act & Assert
            assertThrows(DataIntegrityViolationException.class, () -> registrar(chave));
        }
    }

    @Nested
    class apagarCriadasAntesDe {

        @Test
        @DisplayName("Deve apagar só as chaves criadas antes do limite")
        void deveApagarSoChavesAntesDoLimite() {

            //Arrange
            var chave = registrar(UUID.randomUUID());
            var criadaEm = chave.getCriadoEm();

            //Act
            var apagadasAntes = chaveIdempotenciaRepository.apagarCriadasAntesDe(criadaEm.minus(1, ChronoUnit.SECONDS));
            var apagadasDepois = chaveIdempotenciaRepository.apagarCriadasAntesDe(criadaEm.plus(1, ChronoUnit.SECONDS));

            //Assert
            assertEquals(0, apagadasAntes);
            assertEquals(1, apagadasDepois);
            assertTrue(chaveIdempotenciaRepository.findByChave(chave.getChave()).isEmpty());
        }
    }
}
