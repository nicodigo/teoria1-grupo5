package unlu.teoi.grupo5.parser;

import static unlu.teoi.grupo5.parser.SoporteParser.assertAcepta;
import static unlu.teoi.grupo5.parser.SoporteParser.assertRechaza;
import static unlu.teoi.grupo5.parser.SoporteParser.programa;

import org.junit.jupiter.api.Test;

/**
 * Reglas sintacticas de la consigna verificadas contra Sintactico.cup.
 *
 * El lexico se toma como fuente de verdad: la asignacion es "::=" y "==" es un
 * operador valido, aunque el texto de la consigna use otros simbolos. El
 * formato concreto de bloques y punto y coma es el elegido por el grupo
 * (llaves para IF/WHILE, ";" al final de asignaciones y WRITE), porque la
 * consigna deja el formato libre en esos casos.
 *
 * No se evaluan mensajes de error: solo si el programa se acepta o se rechaza.
 */
class SintacticoTest {

    // ====================================================================
    // Casos que deben aceptarse
    // ====================================================================

    @Test
    void aceptaAsignacionConConstanteEntera() throws Exception {
        assertAcepta(programa("""
                a ::= 0;
                b ::= 32767;
                """));
    }

    @Test
    void aceptaAsignacionConConstanteReal() throws Exception {
        assertAcepta(programa("""
                x ::= 3.14;
                y ::= .5;
                x ::= 5.;
                """));
    }

    @Test
    void aceptaAsignacionEntreVariablesNumericas() throws Exception {
        assertAcepta(programa("""
                a ::= b;
                x ::= a;
                y ::= x;
                """));
    }

    @Test
    void aceptaExpresionesAritmeticasConPrecedenciaYParentesis() throws Exception {
        assertAcepta(programa("""
                c ::= a + b * 2 - 1 / 1;
                x ::= (a + b) * (x - y);
                """));
    }

    @Test
    void aceptaAsignacionDeConstanteString() throws Exception {
        assertAcepta(programa("""
                s ::= "hola mundo";
                """));
    }

    @Test
    void aceptaWriteConSusTresFormas() throws Exception {
        assertAcepta(programa("""
                WRITE "texto libre";
                WRITE 99;
                WRITE 99.999;
                WRITE a;
                WRITE x;
                """));
    }

    @Test
    void aceptaIfSimple() throws Exception {
        assertAcepta(programa("""
                IF (a > b) {
                    WRITE a;
                }
                """));
    }

    @Test
    void aceptaIfElse() throws Exception {
        assertAcepta(programa("""
                IF (a == b) {
                    a ::= a + 1;
                } ELSE {
                    b ::= b + 1;
                }
                """));
    }

    @Test
    void aceptaIfAnidado() throws Exception {
        assertAcepta(programa("""
                IF (a >= b) {
                    IF (a != b) {
                        WRITE "distintos";
                    } ELSE {
                        WRITE "iguales";
                    }
                }
                """));
    }

    @Test
    void aceptaWhile() throws Exception {
        assertAcepta(programa("""
                WHILE (a > 0) {
                    a ::= a - 1;
                }
                """));
    }

    @Test
    void aceptaTodosLosOperadoresRelacionales() throws Exception {
        assertAcepta(programa("""
                IF (a > b) { WRITE a; }
                IF (a < b) { WRITE a; }
                IF (a >= b) { WRITE a; }
                IF (a <= b) { WRITE a; }
                IF (a != b) { WRITE a; }
                IF (a == b) { WRITE a; }
                """));
    }

    @Test
    void aceptaCondicionesConUnUnicoConectorLogico() throws Exception {
        assertAcepta(programa("""
                IF (a > 0 AND b > 0) { WRITE a; }
                IF (x >= 1.5 OR y < 2.) { WRITE x; }
                """));
    }

    @Test
    void aceptaSumaimparConListaDeConstantes() throws Exception {
        assertAcepta(programa("""
                a ::= SUMAIMPAR(3; [2, 21, 7, 44, 40, 33, 5]);
                """));
    }

    @Test
    void aceptaSumaimparConListaVacia() throws Exception {
        // La consigna contempla la lista vacia: debe poder parsearse.
        assertAcepta(programa("""
                a ::= SUMAIMPAR(1; []);
                """));
    }

    @Test
    void aceptaSumaimparConPivotUnoYUnSoloElemento() throws Exception {
        assertAcepta(programa("""
                b ::= SUMAIMPAR(1; [7]);
                """));
    }

    @Test
    void aceptaVariasLineasDeDeclaracion() throws Exception {
        assertAcepta(programa("""
                [a] ::= [INT]
                [b, c] ::= [FLOAT, STRING]
                [s, t] ::= [STRING, STRING]
                """, """
                a ::= 1;
                b ::= 1.5;
                c ::= "hola";
                s ::= "chau";
                t ::= "adios";
                """));
    }

    @Test
    void aceptaComentariosSimplesMultilineaYAnidados() throws Exception {
        assertAcepta(programa("""
                //* comentario simple *//
                a ::= 1;

                //* comentario
                   de varias lineas *//
                b ::= 2;

                //* externo //* interno *// sigue el externo *//
                c ::= 3;
                """));
    }

    @Test
    void aceptaSentenciasAnidadasEnBloques() throws Exception {
        assertAcepta(programa("""
                WHILE (a > 0) {
                    a ::= a - 1;
                    IF (a == 0) {
                        WRITE "fin";
                    } ELSE {
                        b ::= SUMAIMPAR(2; [1, 3, 5]);
                    }
                }
                """));
    }

    // ====================================================================
    // Casos que deben rechazarse (errores sintacticos)
    // ====================================================================

    @Test
    void rechazaAsignacionSinPuntoYComa() {
        assertRechaza(programa("""
                a ::= 5
                """));
    }

    @Test
    void rechazaWriteSinPuntoYComa() {
        assertRechaza(programa("""
                WRITE a
                """));
    }

    @Test
    void rechazaPuntoYComaDuplicado() {
        assertRechaza(programa("""
                a ::= 5;;
                """));
    }

    @Test
    void rechazaProgramaSinSeccionDeDeclaracion() {
        assertRechaza("""
                PROGRAM.SECTION
                    WRITE 1;
                ENDPROGRAM.SECTION
                """);
    }

    @Test
    void rechazaProgramaSinSeccionDePrograma() {
        assertRechaza("""
                DECLARE.SECTION
                    [a] ::= [INT]
                ENDDECLARE.SECTION
                """);
    }

    @Test
    void rechazaDeclaracionPosteriorALaSeccionDePrograma() {
        assertRechaza("""
                DECLARE.SECTION
                    [a] ::= [INT]
                ENDDECLARE.SECTION
                PROGRAM.SECTION
                    WRITE a;
                ENDPROGRAM.SECTION
                DECLARE.SECTION
                    [b] ::= [INT]
                ENDDECLARE.SECTION
                """);
    }

    @Test
    void rechazaSeccionDeProgramaAntesDeLaDeclaracion() {
        assertRechaza("""
                PROGRAM.SECTION
                    WRITE 1;
                ENDPROGRAM.SECTION
                DECLARE.SECTION
                    [a] ::= [INT]
                ENDDECLARE.SECTION
                """);
    }

    @Test
    void rechazaFaltaEndDeclareSection() {
        assertRechaza("""
                DECLARE.SECTION
                    [a] ::= [INT]
                PROGRAM.SECTION
                    WRITE a;
                ENDPROGRAM.SECTION
                """);
    }

    @Test
    void rechazaFaltaEndProgramSection() {
        assertRechaza("""
                DECLARE.SECTION
                    [a] ::= [INT]
                ENDDECLARE.SECTION
                PROGRAM.SECTION
                    WRITE a;
                """);
    }

    @Test
    void rechazaDeclaracionConMasVariablesQueTipos() {
        assertRechaza(programa("[a, b] ::= [INT]", "WRITE 1;"));
    }

    @Test
    void rechazaDeclaracionConMasTiposQueVariables() {
        assertRechaza(programa("[a] ::= [INT, INT]", "WRITE 1;"));
    }

    @Test
    void rechazaDeclaracionSinCorchetes() {
        assertRechaza(programa("a ::= INT", "WRITE 1;"));
    }

    @Test
    void rechazaDeclaracionSinComasEntreVariables() {
        assertRechaza(programa("[a b] ::= [INT INT]", "WRITE 1;"));
    }

    @Test
    void rechazaDeclaracionSinComasEntreTipos() {
        assertRechaza(programa("[a, b] ::= [INT INT]", "WRITE 1;"));
    }

    @Test
    void rechazaTipoDesconocidoEnDeclaracion() {
        assertRechaza(programa("[a] ::= [BOOLEAN]", "WRITE 1;"));
    }

    @Test
    void rechazaAsignacionConDestinoConstante() {
        assertRechaza(programa("""
                5 ::= 5;
                """));
    }

    @Test
    void rechazaAsignacionConDestinoString() {
        assertRechaza(programa("""
                "a" ::= "x";
                """));
    }

    @Test
    void rechazaExpresionSueltaComoSentencia() {
        assertRechaza(programa("""
                a + b;
                """));
    }

    @Test
    void rechazaIfSinLlaves() {
        assertRechaza(programa("""
                IF (a > 0) WRITE a;
                """));
    }

    @Test
    void rechazaIfSinParentesis() {
        assertRechaza(programa("""
                IF a > 0 { WRITE a; }
                """));
    }

    @Test
    void rechazaIfElseSinBloqueElse() {
        assertRechaza(programa("""
                IF (a > 0) { WRITE a; } ELSE WRITE a;
                """));
    }

    @Test
    void rechazaElseSinIf() {
        assertRechaza(programa("""
                ELSE { WRITE a; }
                """));
    }

    @Test
    void rechazaWhileSinLlaves() {
        assertRechaza(programa("""
                WHILE (a > 0) a ::= a - 1;
                """));
    }

    @Test
    void rechazaWhileSinCondicion() {
        assertRechaza(programa("""
                WHILE { WRITE a; }
                """));
    }

    @Test
    void rechazaCondicionSinComparacion() {
        assertRechaza(programa("""
                IF (a) { WRITE a; }
                """));
    }

    @Test
    void rechazaCondicionConDosConectores() {
        assertRechaza(programa("""
                IF (a > 0 AND b > 0 OR a < b) { WRITE a; }
                """));
    }

    @Test
    void rechazaWriteConParentesis() {
        assertRechaza(programa("""
                WRITE(a);
                """));
    }

    @Test
    void rechazaSumaimparConVariableEnLaLista() {
        assertRechaza(programa("""
                a ::= SUMAIMPAR(2; [a, 7]);
                """));
    }

    @Test
    void rechazaSumaimparConPivotVariable() {
        assertRechaza(programa("""
                a ::= SUMAIMPAR(b; [1, 3]);
                """));
    }

    @Test
    void rechazaSumaimparSinPuntoYComa() {
        assertRechaza(programa("""
                a ::= SUMAIMPAR(2 [1, 3]);
                """));
    }

    @Test
    void rechazaSumaimparComoSentencia() {
        assertRechaza(programa("""
                SUMAIMPAR(2; [1, 3]);
                """));
    }

    @Test
    void rechazaSumaimparAnidado() {
        assertRechaza(programa("""
                a ::= SUMAIMPAR(2; [SUMAIMPAR(1; [1]), 3]);
                """));
    }

    @Test
    void rechazaDeclaracionDentroDeLaSeccionDePrograma() {
        assertRechaza(programa("""
                [b] ::= [INT]
                WRITE 1;
                """));
    }

    @Test
    void rechazaAsignacionDentroDeLaSeccionDeDeclaracion() {
        assertRechaza(programa("a ::= 5;", "WRITE 1;"));
    }

    @Test
    void rechazaBloqueSinCerrarLlave() {
        assertRechaza(programa("""
                IF (a > 0) {
                    WRITE a;
                """));
    }

    @Test
    void rechazaContenidoFueraDeLasSecciones() {
        assertRechaza("""
                a ::= 5;
                DECLARE.SECTION
                    [a] ::= [INT]
                ENDDECLARE.SECTION
                PROGRAM.SECTION
                    WRITE a;
                ENDPROGRAM.SECTION
                """);
    }

    @Test
    void rechazaDosSeccionesDeDeclaracion() {
        assertRechaza("""
                DECLARE.SECTION
                    [a] ::= [INT]
                ENDDECLARE.SECTION
                DECLARE.SECTION
                    [b] ::= [INT]
                ENDDECLARE.SECTION
                PROGRAM.SECTION
                    WRITE 1;
                ENDPROGRAM.SECTION
                """);
    }

    @Test
    void rechazaDosSeccionesDePrograma() {
        assertRechaza("""
                DECLARE.SECTION
                    [a] ::= [INT]
                ENDDECLARE.SECTION
                PROGRAM.SECTION
                    WRITE 1;
                ENDPROGRAM.SECTION
                PROGRAM.SECTION
                    WRITE 2;
                ENDPROGRAM.SECTION
                """);
    }

    @Test
    void rechazaWriteDeExpresionAritmetica() {
        // WRITE solo admite constante string, constante numerica o variable numerica.
        assertRechaza(programa("""
                WRITE a + b;
                """));
    }

    @Test
    void rechazaAsignacionSinExpresion() {
        assertRechaza(programa("""
                a ::= ;
                """));
    }

    @Test
    void rechazaSumaimparSinLista() {
        assertRechaza(programa("""
                a ::= SUMAIMPAR(2);
                """));
    }

    @Test
    void rechazaSumaimparSinPivot() {
        assertRechaza(programa("""
                a ::= SUMAIMPAR(; [1]);
                """));
    }

    @Test
    void rechazaSumaimparConListaSinCorchetes() {
        assertRechaza(programa("""
                a ::= SUMAIMPAR(2; 1, 3);
                """));
    }
}
