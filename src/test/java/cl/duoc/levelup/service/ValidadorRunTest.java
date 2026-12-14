package cl.duoc.levelup.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ValidadorRunTest {

    @Test
    void aceptaRunConDigitoVerificadorCorrecto() {
        assertThat(ValidadorRun.esValido("123456785")).isTrue();
        assertThat(ValidadorRun.esValido("190110222")).isTrue();
        assertThat(ValidadorRun.esValido("98765433")).isTrue();
        assertThat(ValidadorRun.esValido("111111111")).isTrue();
    }

    @Test
    void aceptaDigitoKyCero() {
        assertThat(ValidadorRun.calcularDigito("10000013")).isEqualTo('K');
        assertThat(ValidadorRun.esValido("10000013K")).isTrue();
        assertThat(ValidadorRun.calcularDigito("10000004")).isEqualTo('0');
        assertThat(ValidadorRun.esValido("100000040")).isTrue();
    }

    @Test
    void rechazaDigitoIncorrectoOFormatoInvalido() {
        assertThat(ValidadorRun.esValido("123456780")).isFalse();
        assertThat(ValidadorRun.esValido("11111111K")).isFalse();
        assertThat(ValidadorRun.esValido("12345")).isFalse();
        assertThat(ValidadorRun.esValido("12.345.678-5")).isFalse(); // debe venir normalizado
        assertThat(ValidadorRun.esValido(null)).isFalse();
    }
}
