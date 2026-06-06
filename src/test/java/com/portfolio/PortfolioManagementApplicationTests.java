package com.portfolio;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifica que o contexto da aplicação (beans, segurança, JPA e mapeamentos)
 * sobe corretamente usando o banco H2 de testes.
 */
@SpringBootTest
class PortfolioManagementApplicationTests {

    @Test
    void contextLoads() {
        // Falha automaticamente se o contexto não inicializar.
    }
}
