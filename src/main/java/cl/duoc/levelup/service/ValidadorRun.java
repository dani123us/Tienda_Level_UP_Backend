package cl.duoc.levelup.service;

/**
 * Valida un RUN chileno con su dígito verificador (algoritmo módulo 11).
 * Recibe el RUN ya normalizado: sin puntos, guion ni espacios y en mayúsculas (ej: 190110222).
 */
public final class ValidadorRun {

    private ValidadorRun() {
    }

    public static boolean esValido(String run) {
        if (run == null || !run.matches("\\d{7,8}[0-9K]")) {
            return false;
        }
        String cuerpo = run.substring(0, run.length() - 1);
        char digitoIngresado = run.charAt(run.length() - 1);
        return calcularDigito(cuerpo) == digitoIngresado;
    }

    /** Multiplica los dígitos de derecha a izquierda por 2, 3, 4, 5, 6, 7, 2, 3... y aplica 11 - (suma % 11). */
    static char calcularDigito(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resultado = 11 - (suma % 11);
        if (resultado == 11) {
            return '0';
        }
        if (resultado == 10) {
            return 'K';
        }
        return (char) ('0' + resultado);
    }
}
