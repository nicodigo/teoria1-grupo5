package unlu.teoi.grupo5.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import unlu.teoi.grupo5.tablasimbolos.TablaSimbolos;
import unlu.teoi.grupo5.tablasimbolos.Tipo;

/**
 * Reglas semanticas de la consigna verificadas sobre Sintactico.cup y la tabla
 * de simbolos.
 *
 * Cubre: compatibilidad de tipos en asignaciones, uso de variables declaradas,
 * prohibicion de redeclarar, variables numericas vs string, WRITE solo con
 * variables numericas y validaciones del tema especial SUMAIMPAR (pivot >= 1 y
 * lista de enteros positivos).
 *
 * No se evaluan mensajes de error: solo si el programa se acepta o se rechaza.
 * Los casos que requieren calcular el resultado de SUMAIMPAR (y avisar "No
 * puede realizarse la operacion" o "La lista esta vacia") no se cubren aca
 * porque el parser no evalua la operacion, solo la reconoce y valida.
 */
class SemanticoTest {

    // ====================================================================
    // Casos que deben aceptarse
    // ====================================================================

    @Test
    void aceptaUsoDeVariablesDeclaradasSegunSuTipo() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                a ::= 1;
                b ::= a;
                c ::= a + b * 2;
                x ::= 1.5;
                y ::= x;
                s ::= "texto";
                """));
    }

    @Test
    void aceptaExpresionNumericaMixta() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                x ::= a + b * 2 - 1 / 1;
                """));
    }

    @Test
    void aceptaDeclaracionAsignaTiposPorPosicion() throws Exception {
        TablaSimbolos tabla = SoporteParser.compilar(
                SoporteParser.programa("[a, b, c] ::= [INT, FLOAT, STRING]", "WRITE 1;"));

        assertEquals(Tipo.INT, tabla.buscar("a").getTipo());
        assertEquals(Tipo.FLOAT, tabla.buscar("b").getTipo());
        assertEquals(Tipo.STRING, tabla.buscar("c").getTipo());
    }

    @Test
    void aceptaVariasLineasDeDeclaracionConTiposPorPosicion() throws Exception {
        TablaSimbolos tabla = SoporteParser.compilar(SoporteParser.programa("""
                [a] ::= [INT]
                [b, c] ::= [FLOAT, STRING]
                [s] ::= [STRING]
                """, """
                a ::= 1;
                b ::= 1.5;
                c ::= "hola";
                s ::= "chau";
                """));

        assertEquals(Tipo.INT, tabla.buscar("a").getTipo());
        assertEquals(Tipo.FLOAT, tabla.buscar("b").getTipo());
        assertEquals(Tipo.STRING, tabla.buscar("c").getTipo());
        assertEquals(Tipo.STRING, tabla.buscar("s").getTipo());
    }

    @Test
    void aceptaConstantesConValorYVariablesSinValorEnLaTabla() throws Exception {
        TablaSimbolos tabla = SoporteParser.compilar(SoporteParser.programa("""
                a ::= 42;
                x ::= 1.5;
                s ::= "hola";
                """));

        // Las variables no guardan valor en la tabla (consigna).
        assertNull(tabla.buscar("a").getValor());
        assertNull(tabla.buscar("x").getValor());
        assertNull(tabla.buscar("s").getValor());

        // Las constantes si guardan su valor; los strings tambien su longitud.
        assertEquals("42", tabla.buscar("42").getValor());
        assertEquals("1.5", tabla.buscar("1.5").getValor());
        assertEquals("hola", tabla.buscar("\"hola\"").getValor());
        assertEquals(4, tabla.buscar("\"hola\"").getLongitud());
    }

    @Test
    void aceptaComparacionesNumericasConConectorLogico() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                IF (a > 0 AND x <= 3.14) {
                    WRITE a;
                }
                """));
    }

    @Test
    void aceptaWhileSobreVariableDeclarada() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                WHILE (a > 0) {
                    a ::= a - 1;
                }
                """));
    }

    @Test
    void aceptaWriteDeVariablesNumericas() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                WRITE a;
                WRITE x;
                """));
    }

    @Test
    void aceptaSumaimparAsignadoAVariableNumerica() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                a ::= SUMAIMPAR(2; [1, 3, 5]);
                """));
    }

    @Test
    void aceptaReasignacionDeVariablesNumericas() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                a ::= 1;
                a ::= a + 1;
                """));
    }

    @Test
    void aceptaVariablesStringConConstantesString() throws Exception {
        SoporteParser.assertAcepta(SoporteParser.programa("""
                s ::= "uno";
                t ::= "dos";
                """));
    }

    // ====================================================================
    // Casos que deben rechazarse (errores semanticos)
    // ====================================================================

    @Test
    void rechazaVariableNoDeclaradaEnAsignacion() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                d ::= 1;
                """));
    }

    @Test
    void rechazaVariableNoDeclaradaEnExpresion() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                a ::= d + 1;
                """));
    }

    @Test
    void rechazaVariableNoDeclaradaEnWrite() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                WRITE d;
                """));
    }

    @Test
    void rechazaVariableNoDeclaradaEnCondicion() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                IF (d > 0) { WRITE 1; }
                """));
    }

    @Test
    void rechazaVariableDeclaradaDosVecesEnLaMismaLista() {
        SoporteParser.assertRechaza(
                SoporteParser.programa("[a, a] ::= [INT, INT]", "WRITE 1;"));
    }

    @Test
    void rechazaVariableDeclaradaDosVecesEnLineasDistintas() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                [a] ::= [INT]
                [a] ::= [FLOAT]
                """, "WRITE 1;"));
    }

    @Test
    void rechazaStringAVariableNumerica() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                a ::= "texto";
                """));
    }

    @Test
    void rechazaExpresionNumericaAVariableString() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                s ::= 5 + 3;
                """));
    }

    @Test
    void rechazaVariableStringEnOperacionAritmetica() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                a ::= s + 1;
                """));
    }

    @Test
    void rechazaVariableStringEnOperacionAritmeticaALaDerecha() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                a ::= 1 + s;
                """));
    }

    @Test
    void rechazaVariableStringEnWrite() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                WRITE s;
                """));
    }

    @Test
    void rechazaAsignacionDeVariableStringAVariableString() {
        // Las variables string solo pueden recibir una constante string.
        SoporteParser.assertRechaza(SoporteParser.programa("""
                t ::= s;
                """));
    }

    @Test
    void rechazaSumaimparAsignadoAVariableString() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                s ::= SUMAIMPAR(1; [1]);
                """));
    }

    @Test
    void rechazaSumaimparConPivotMenorAUno() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                a ::= SUMAIMPAR(0; [1, 3]);
                """));
    }

    @Test
    void rechazaSumaimparConConstanteNoPositivaEnLaLista() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                a ::= SUMAIMPAR(2; [0, 3]);
                """));
    }

    @Test
    void rechazaVariableStringEnComparacion() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                IF (s > t) { WRITE 1; }
                """));
    }

    @Test
    void rechazaSumaimparAsignadoAVariableNoDeclarada() {
        SoporteParser.assertRechaza(SoporteParser.programa("""
                d ::= SUMAIMPAR(1; [1]);
                """));
    }
}
