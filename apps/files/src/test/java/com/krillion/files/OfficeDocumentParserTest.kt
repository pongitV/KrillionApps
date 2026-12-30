package com.krillion.files

import com.krillion.files.model.DocBlock
import com.krillion.files.model.OfficeDocumentParser
import com.krillion.files.model.ParsedOfficeDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class OfficeDocumentParserTest {

    @Test
    fun parseCsvQuotedAndSemicolon() {
        val csv = "Nome;Valor;Nota\n\"Silva, Joao\";10;\"Com \"\"aspas\"\"\"\nMaria;25;OK"
        val doc = OfficeDocumentParser.parse("dados.csv", csv.toByteArray(Charsets.UTF_8))
        assertTrue(doc is ParsedOfficeDocument.SpreadsheetDoc)
        val sheet = (doc as ParsedOfficeDocument.SpreadsheetDoc).sheets.first()
        assertEquals(3, sheet.rows.size)
        assertEquals("Silva, Joao", sheet.rows[1][0])
        assertEquals("Com \"aspas\"", sheet.rows[1][2])
        assertEquals("25", sheet.rows[2][1])
    }

    @Test
    fun parseTsv() {
        val tsv = "A\tB\n1\t2"
        val doc = OfficeDocumentParser.parse("tab.tsv", tsv.toByteArray(Charsets.UTF_8)) as ParsedOfficeDocument.SpreadsheetDoc
        assertEquals(listOf("1", "2"), doc.sheets.first().rows[1])
    }

    @Test
    fun parseSyntheticXlsx() {
        val bytes = buildZip(
            mapOf(
                "xl/workbook.xml" to """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Resumo" sheetId="1" r:id="rId1"/></sheets></workbook>""",
                "xl/_rels/workbook.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Target="worksheets/sheet1.xml"/></Relationships>""",
                "xl/sharedStrings.xml" to """<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><si><t>Item</t></si><si><t>Total</t></si></sst>""",
                "xl/worksheets/sheet1.xml" to """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c></row><row r="2"><c r="A2" t="inlineStr"><is><t>Cafe</t></is></c><c r="B2"><v>42</v></c></row></sheetData></worksheet>""",
            ),
        )
        val doc = OfficeDocumentParser.parse("relatorio.xlsx", bytes) as ParsedOfficeDocument.SpreadsheetDoc
        assertEquals("Resumo", doc.sheets.first().name)
        assertEquals(listOf("Item", "Total"), doc.sheets.first().rows[0])
        assertEquals(listOf("Cafe", "42"), doc.sheets.first().rows[1])
    }

    @Test
    fun parseSyntheticDocx() {
        val bytes = buildZip(
            mapOf(
                "word/document.xml" to """
                    <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                      <w:body>
                        <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Relatorio</w:t></w:r></w:p>
                        <w:p><w:r><w:t>Corpo do texto.</w:t></w:r></w:p>
                        <w:tbl>
                          <w:tr><w:tc><w:p><w:r><w:t>Col1</w:t></w:r></w:p></w:tc><w:tc><w:p><w:r><w:t>Col2</w:t></w:r></w:p></w:tc></w:tr>
                        </w:tbl>
                      </w:body>
                    </w:document>
                """.trimIndent(),
            ),
        )
        val doc = OfficeDocumentParser.parse("doc.docx", bytes) as ParsedOfficeDocument.RichTextDoc
        assertEquals(3, doc.blocks.size)
        assertTrue(doc.blocks[0] is DocBlock.Heading)
        assertEquals("Relatorio", (doc.blocks[0] as DocBlock.Heading).text)
        assertEquals("Corpo do texto.", (doc.blocks[1] as DocBlock.Paragraph).text)
        assertEquals(listOf(listOf("Col1", "Col2")), (doc.blocks[2] as DocBlock.Table).rows)
    }

    @Test
    fun parseSyntheticPptxAndRtf() {
        val pptxBytes = buildZip(
            mapOf(
                "ppt/slides/slide1.xml" to """
                    <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                      <p:sp><p:txBody><a:p><a:r><a:t>Titulo</a:t></a:r></a:p><a:p><a:r><a:t>Item 1</a:t></a:r></a:p></p:txBody></p:sp>
                    </p:sld>
                """.trimIndent(),
            ),
        )
        val pptx = OfficeDocumentParser.parse("deck.pptx", pptxBytes) as ParsedOfficeDocument.PresentationDoc
        assertEquals(1, pptx.slides.size)
        assertEquals("Titulo", pptx.slides[0].title)
        assertEquals(listOf("Item 1"), pptx.slides[0].bullets)

        val rtf = """{\rtf1\ansi{\fonttbl{\f0 Arial;}}Ola mundo\par Segunda linha}"""
        val rtfDoc = OfficeDocumentParser.parse("nota.rtf", rtf.toByteArray(Charsets.ISO_8859_1)) as? ParsedOfficeDocument.RichTextDoc
        assertNotNull(rtfDoc)
        assertEquals("Ola mundo", (rtfDoc!!.blocks[0] as DocBlock.Paragraph).text)
        assertEquals("Segunda linha", (rtfDoc.blocks[1] as DocBlock.Paragraph).text)
    }

    @Test
    fun columnLabelConversion() {
        assertEquals("A", OfficeDocumentParser.columnLabel(0))
        assertEquals("Z", OfficeDocumentParser.columnLabel(25))
        assertEquals("AA", OfficeDocumentParser.columnLabel(26))
    }

    private fun buildZip(entries: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
