package mk.thesishub.service;

import java.io.*;
import java.time.*;
import java.util.List;

import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

public class ProposalPdf {
    PDDocument doc;
    PDPageContentStream out;
    PDType0Font font;
    int y;

    void line(String s, int size) throws IOException {
        out.beginText();
        out.setFont(font, size);
        out.newLineAtOffset(48, y);
        out.showText(s);
        out.endText();
        y -= size + 6;
    }

    void page() throws IOException {
        if (out != null) {
            out.close();
        }
        var page = new PDPage(PDRectangle.A4);
        doc.addPage(page);
        out = new PDPageContentStream(doc, page);
        out.setNonStrokingColor(0.08f, 0.2f, 0.39f);
        y = 33;
        line(
                "Неофицијален предлог  /  ThesisHub                                     "
                        + LocalDate.now()
                        + "      •      "
                        + doc.getNumberOfPages(),
                9);
        out.moveTo(48, 782);
        out.lineTo(62, 789);
        out.lineTo(76, 782);
        out.lineTo(62, 775);
        out.fill();
        out.addRect(55, 771, 14, 4);
        out.fill();
        y = 775;
        line("      ThesisHub    /    Предлог за дипломска работа", 15);
        y -= 14;
    }

    void text(String s, int size) throws IOException {
        for (String para : s.split("\\R")) {
            StringBuilder b = new StringBuilder();
            for (int cp : para.codePoints().toArray()) {
                String ch = Character.isWhitespace(cp) ? " " : Character.toString(cp);
                try {
                    font.getStringWidth(ch);
                } catch (IllegalArgumentException e) {
                    ch = "?";
                }
                if (font.getStringWidth(b.toString() + ch) * size > 495000) {
                    int i = b.lastIndexOf(" ");
                    if (i < 1) {
                        i = b.length();
                    }
                    if (y < 65) {
                        page();
                    }
                    line(b.substring(0, i), size);
                    b.delete(0, Math.min(i + 1, b.length()));
                }
                b.append(ch);
            }
            if (y < 65) {
                page();
            }
            line(b.toString(), size);
        }
    }

    public byte[] render(String author, List<Proposal.Section> sections) throws IOException {
        try (var pdf = new PDDocument();
             var bytes = new ByteArrayOutputStream();
             var in = getClass().getResourceAsStream("/fonts/DejaVuSans.ttf")) {
            doc = pdf;
            font = PDType0Font.load(doc, in);
            page();
            text(author, 10);
            for (var s : sections) {
                if (s.body().isBlank()) {
                    continue;
                }
                if (y < 116) {
                    page();
                }
                y -= 10;
                text(s.heading(), 13);
                text(s.body(), 11);
            }
            y -= 15;
            text(
                    "Документот е подготвен преку ThesisHub и претставува неофицијален предлог за дипломска"
                            + " работа.",
                    10);
            out.close();
            doc.save(bytes);
            return bytes.toByteArray();
        }
    }
}
