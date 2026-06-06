package com.portfolio.domain.enums;

/**
 * Classificação de risco de um projeto. Calculada dinamicamente a partir do
 * orçamento e do prazo (não é persistida).
 */
public enum RiskLevel {

    BAIXO("Baixo"),
    MEDIO("Médio"),
    ALTO("Alto");

    private final String label;

    RiskLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
