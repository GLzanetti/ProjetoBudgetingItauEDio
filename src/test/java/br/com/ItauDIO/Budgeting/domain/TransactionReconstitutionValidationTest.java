package br.com.ItauDIO.Budgeting.domain;

import br.com.ItauDIO.Budgeting.domain.exception.InvalidTransactionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class TransactionReconstitutionValidationTest {

    @Test
    @DisplayName("Deve lançar InvalidTransactionException quando id for nulo no construtor de 4 argumentos")
    void deveRejeitarIdNulo() {
        assertThrows(InvalidTransactionException.class,
                () -> new Transaction(null, "Mercado", 1000L, Category.GROCERIES));
    }

    @Test
    @DisplayName("Deve lançar InvalidTransactionException quando descrição for nula no construtor de 4 argumentos")
    void deveRejeitarDescricaoNula() {
        assertThrows(InvalidTransactionException.class,
                () -> new Transaction(new TransactionId(), null, 1000L, Category.GROCERIES));
    }

    @Test
    @DisplayName("Deve lançar InvalidTransactionException quando descrição estiver em branco no construtor de 4 argumentos")
    void deveRejeitarDescricaoEmBranco() {
        assertThrows(InvalidTransactionException.class,
                () -> new Transaction(new TransactionId(), "   ", 1000L, Category.GROCERIES));
    }

    @Test
    @DisplayName("Deve lançar InvalidTransactionException quando valor for zero no construtor de 4 argumentos")
    void deveRejeitarValorZero() {
        assertThrows(InvalidTransactionException.class,
                () -> new Transaction(new TransactionId(), "Mercado", 0L, Category.GROCERIES));
    }

    @Test
    @DisplayName("Deve lançar InvalidTransactionException quando valor for negativo no construtor de 4 argumentos")
    void deveRejeitarValorNegativo() {
        assertThrows(InvalidTransactionException.class,
                () -> new Transaction(new TransactionId(), "Mercado", -500L, Category.GROCERIES));
    }

    @Test
    @DisplayName("Deve lançar InvalidTransactionException quando categoria for nula no construtor de 4 argumentos")
    void deveRejeitarCategoriaNula() {
        assertThrows(InvalidTransactionException.class,
                () -> new Transaction(new TransactionId(), "Mercado", 1000L, null));
    }
}
