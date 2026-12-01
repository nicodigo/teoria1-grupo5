package unlu.teoi.grupo5.parser;

import java.io.OutputStream;
import java.io.PrintStream;
import java.io.StringReader;

import unlu.teoi.grupo5.lexer.AnalizadorLexico;
import unlu.teoi.grupo5.lexer.Lexico;
import unlu.teoi.grupo5.tablasimbolos.TablaSimbolos;

/**
 * Apoyo comun para los tests del analizador sintactico (Sintactico.cup).
 *
 * Compila una fuente con el pipeline real (JFlex -> AnalizadorLexico -> Parser
 * CUP) sobre una {@link TablaSimbolos} nueva. La salida estandar se silencia
 * porque el parser imprime el trazado de reglas y los mensajes de error; estos
 * tests no evaluan mensajes, solo si el programa se acepta o se rechaza.
 */
final class SoporteParser {

    /**
     * Declaraciones por defecto de los programas de prueba: tres enteros, dos
     * reales y dos strings.
     */
    static final String DECLARACIONES = """
            DECLARE.SECTION
                [a, b, c] ::= [INT, INT, INT]
                [x, y] ::= [FLOAT, FLOAT]
                [s, t] ::= [STRING, STRING]
            ENDDECLARE.SECTION
            """;

    private SoporteParser() {
    }

    /** Programa completo con las declaraciones por defecto. */
    static String programa(String sentencias) {
        return DECLARACIONES
                + "PROGRAM.SECTION\n"
                + sentencias
                + "\nENDPROGRAM.SECTION\n";
    }

    /** Programa completo con declaraciones propias. */
    static String programa(String declaraciones, String sentencias) {
        return "DECLARE.SECTION\n"
                + declaraciones
                + "\nENDDECLARE.SECTION\n"
                + "PROGRAM.SECTION\n"
                + sentencias
                + "\nENDPROGRAM.SECTION\n";
    }

    /**
     * Compila la fuente y devuelve la tabla de simbolos resultante. Propaga
     * cualquier error lexico ({@link Error}), sintactico ({@link Exception}) o
     * semantico ({@link RuntimeException}) tal como lo emite el pipeline real.
     */
    static TablaSimbolos compilar(String fuente) throws Exception {
        TablaSimbolos tabla = new TablaSimbolos();
        Parser parser = new Parser(
                new AnalizadorLexico(new Lexico(new StringReader(fuente)), tabla), tabla);

        PrintStream salidaOriginal = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        try {
            parser.parse();
        } finally {
            System.setOut(salidaOriginal);
        }
        return tabla;
    }

    /** Verifica que el programa compila sin errores. */
    static void assertAcepta(String fuente) throws Exception {
        compilar(fuente);
    }

    /**
     * Verifica que el programa se rechaza: puede ser por error sintactico o
     * semantico, pero nunca por un error lexico (eso indicaria un error en el
     * propio caso de prueba).
     */
    static Throwable assertRechaza(String fuente) {
        try {
            compilar(fuente);
        } catch (Throwable error) {
            if (error instanceof Error && !(error instanceof AssertionError)) {
                throw new AssertionError(
                        "Se esperaba un rechazo sintactico o semantico, pero hubo un error lexico: "
                                + error.getMessage(),
                        error);
            }
            return error;
        }
        throw new AssertionError(
                "Se esperaba que el compilador rechazara el programa, pero termino sin errores:\n"
                        + fuente);
    }
}
