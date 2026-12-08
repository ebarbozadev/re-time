package com.ebarbozadev.retime

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvCellTest {
    @Test fun neutralizesSpreadsheetFormulasAndControlCharacters() {
        assertEquals("\"'=1+1\"", csvCell("=1+1"))
        assertEquals("\"'  @SUM(A1)\"", csvCell("  @SUM(A1)"))
        assertEquals("\"'\ttext\"", csvCell("\ttext"))
        assertEquals("\"'\ntext\"", csvCell("\ntext"))
    }

    @Test fun quotesCommasAndEscapesDoubleQuotes() {
        assertEquals("\"Nome, \"\"app\"\"\"", csvCell("Nome, \"app\""))
        assertEquals("\"\u00c1rea\"", csvCell("\u00c1rea"))
    }
}
