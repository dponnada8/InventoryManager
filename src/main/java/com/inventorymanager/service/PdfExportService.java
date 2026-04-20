package com.inventorymanager.service;

import com.inventorymanager.model.Item;
import com.inventorymanager.model.Transaction;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PdfExportService {

    private static final float MARGIN       = 50;
    private static final float PAGE_WIDTH   = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT  = PDRectangle.A4.getHeight();
    private static final float CONTENT_W    = PAGE_WIDTH - 2 * MARGIN;
    private static final float LINE_HEIGHT  = 16;
    private static final float ROW_HEIGHT   = 14;

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("MMMM d, yyyy  HH:mm");
    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("MMM d yyyy HH:mm");

    private final PDFont fontBold    = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private final PDFont fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDFont fontMono    = new PDType1Font(Standard14Fonts.FontName.COURIER);

    public void exportInventorySummary(File file, ReportService.InventorySummary summary,
                                       List<Item> items) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            Writer w = new Writer(doc);
            w.title("Inventory Summary Report");
            w.gap(6);
            w.kv("Total Items",       String.valueOf(summary.totalItems));
            w.kv("Total Value",       String.format("$%,.2f", summary.totalValue));
            w.kv("Low Stock Items",   String.valueOf(summary.lowStockCount));
            w.kv("Categories",        String.valueOf(summary.itemCountByCategory.size()));
            w.gap(14);

            w.sectionTitle("Category Breakdown");
            w.gap(4);
            String[] catHeaders = {"Category", "Items", "Total Value"};
            float[]  catWidths  = {0.45f, 0.25f, 0.30f};
            w.tableHeader(catHeaders, catWidths);
            for (var entry : summary.itemCountByCategory.entrySet()) {
                String cat   = entry.getKey();
                String count = String.valueOf(entry.getValue());
                String val   = String.format("$%,.2f",
                        summary.valueByCategoryCategory.getOrDefault(cat, 0.0));
                w.tableRow(new String[]{cat, count, val}, catWidths, false);
            }
            w.gap(14);

            w.sectionTitle("All Items");
            w.gap(4);
            String[] itemHeaders = {"SKU", "Name", "Category", "Qty", "Price", "Value"};
            float[]  itemWidths  = {0.13f, 0.27f, 0.18f, 0.10f, 0.12f, 0.20f};
            w.tableHeader(itemHeaders, itemWidths);
            boolean alt = false;
            for (Item item : items) {
                w.tableRow(new String[]{
                        item.getSku(), item.getName(),
                        item.getCategoryName() != null ? item.getCategoryName() : "",
                        String.valueOf(item.getQuantity()),
                        String.format("$%.2f", item.getUnitPrice()),
                        String.format("$%,.2f", item.getTotalValue())
                }, itemWidths, alt = !alt);
            }
            w.close();
            doc.save(file);
        }
    }

    public void exportLowStockReport(File file, List<Item> items) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            Writer w = new Writer(doc);
            w.title("Low Stock Report");
            w.subtitle(items.size() + " item(s) at or below reorder threshold");
            w.gap(14);

            String[] headers = {"SKU", "Name", "Supplier", "In Stock", "Threshold", "Shortfall"};
            float[]  widths  = {0.13f, 0.27f, 0.20f, 0.13f, 0.13f, 0.14f};
            w.tableHeader(headers, widths);
            boolean alt = false;
            for (Item item : items) {
                int shortfall = Math.max(0, item.getReorderThreshold() - item.getQuantity());
                w.tableRow(new String[]{
                        item.getSku(), item.getName(),
                        item.getSupplierName() != null ? item.getSupplierName() : "",
                        String.valueOf(item.getQuantity()),
                        String.valueOf(item.getReorderThreshold()),
                        String.valueOf(shortfall)
                }, widths, alt = !alt);
            }
            w.close();
            doc.save(file);
        }
    }

    public void exportTopItemsByValue(File file, List<Item> items) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            Writer w = new Writer(doc);
            w.title("Top Items by Value");
            w.subtitle("Ranked by total inventory value (quantity × unit price)");
            w.gap(14);

            String[] headers = {"Rank", "SKU", "Name", "Category", "Qty", "Unit Price", "Total Value"};
            float[]  widths  = {0.07f, 0.12f, 0.25f, 0.18f, 0.08f, 0.13f, 0.17f};
            w.tableHeader(headers, widths);
            boolean alt = false;
            int rank = 1;
            for (Item item : items) {
                w.tableRow(new String[]{
                        String.valueOf(rank++),
                        item.getSku(), item.getName(),
                        item.getCategoryName() != null ? item.getCategoryName() : "",
                        String.valueOf(item.getQuantity()),
                        String.format("$%.2f", item.getUnitPrice()),
                        String.format("$%,.2f", item.getTotalValue())
                }, widths, alt = !alt);
            }
            w.close();
            doc.save(file);
        }
    }

    public void exportStockMovement(File file, List<Transaction> transactions,
                                    LocalDateTime from, LocalDateTime to) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            Writer w = new Writer(doc);
            w.title("Stock Movement Report");
            if (from != null && to != null) {
                w.subtitle(from.format(TS_FMT) + "  →  " + to.format(TS_FMT));
            }
            w.gap(14);

            String[] headers = {"Timestamp", "Item", "Action", "User", "Before", "After", "Change"};
            float[]  widths  = {0.18f, 0.22f, 0.13f, 0.12f, 0.10f, 0.10f, 0.15f};
            w.tableHeader(headers, widths);
            boolean alt = false;
            for (Transaction tx : transactions) {
                int delta = tx.getQuantityDelta();
                w.tableRow(new String[]{
                        tx.getTimestamp() != null ? tx.getTimestamp().format(TS_FMT) : "",
                        tx.getItemName() != null ? tx.getItemName() : "",
                        tx.getAction().name().replace("_", " "),
                        tx.getUsername() != null ? tx.getUsername() : "",
                        String.valueOf(tx.getQuantityBefore()),
                        String.valueOf(tx.getQuantityAfter()),
                        (delta >= 0 ? "+" : "") + delta
                }, widths, alt = !alt);
            }
            w.close();
            doc.save(file);
        }
    }

    private class Writer {

        private final PDDocument doc;
        private PDPage page;
        private PDPageContentStream cs;
        private float y;

        Writer(PDDocument doc) throws IOException {
            this.doc = doc;
            newPage();
        }

        private void newPage() throws IOException {
            if (cs != null) cs.close();
            page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y = PAGE_HEIGHT - MARGIN;
            drawHeader();
        }

        private void drawHeader() throws IOException {
            cs.setNonStrokingColor(0.18f, 0.46f, 0.71f);
            cs.addRect(MARGIN, y - 2, CONTENT_W, 3);
            cs.fill();
            y -= 18;

            cs.beginText();
            cs.setFont(fontRegular, 8);
            cs.setNonStrokingColor(0.6f, 0.6f, 0.6f);
            cs.newLineAtOffset(MARGIN, MARGIN - 14);
            cs.showText("InventoryManager | Generated " + LocalDateTime.now().format(DATE_FMT));
            cs.endText();
            cs.setNonStrokingColor(0f, 0f, 0f);
        }

        void title(String text) throws IOException {
            ensureSpace(30);
            cs.beginText();
            cs.setFont(fontBold, 20);
            cs.setNonStrokingColor(0.12f, 0.16f, 0.27f);
            cs.newLineAtOffset(MARGIN, y);
            cs.showText(text);
            cs.endText();
            cs.setNonStrokingColor(0f, 0f, 0f);
            y -= 24;
        }

        void subtitle(String text) throws IOException {
            ensureSpace(16);
            cs.beginText();
            cs.setFont(fontRegular, 10);
            cs.setNonStrokingColor(0.5f, 0.5f, 0.5f);
            cs.newLineAtOffset(MARGIN, y);
            cs.showText(text);
            cs.endText();
            cs.setNonStrokingColor(0f, 0f, 0f);
            y -= LINE_HEIGHT;
        }

        void sectionTitle(String text) throws IOException {
            ensureSpace(18);
            cs.beginText();
            cs.setFont(fontBold, 11);
            cs.setNonStrokingColor(0.18f, 0.46f, 0.71f);
            cs.newLineAtOffset(MARGIN, y);
            cs.showText(text);
            cs.endText();
            cs.setNonStrokingColor(0f, 0f, 0f);
            y -= LINE_HEIGHT;
        }

        void kv(String key, String value) throws IOException {
            ensureSpace(14);
            cs.beginText();
            cs.setFont(fontBold, 10);
            cs.newLineAtOffset(MARGIN, y);
            cs.showText(key + ":  ");
            cs.setFont(fontRegular, 10);
            cs.showText(value);
            cs.endText();
            y -= LINE_HEIGHT;
        }

        void gap(float px) { y -= px; }

        void tableHeader(String[] cols, float[] widths) throws IOException {
            ensureSpace(ROW_HEIGHT + 4);
            cs.setNonStrokingColor(0.18f, 0.46f, 0.71f);
            cs.addRect(MARGIN, y - 3, CONTENT_W, ROW_HEIGHT + 2);
            cs.fill();

            cs.beginText();
            cs.setFont(fontBold, 8);
            cs.setNonStrokingColor(1f, 1f, 1f);
            float x = MARGIN + 4;
            for (int i = 0; i < cols.length; i++) {
                cs.newLineAtOffset(x - (i == 0 ? 0 : x), y);
                x = MARGIN + 4;
                for (int j = 0; j < i; j++) x += widths[j] * CONTENT_W;
                cs.newLineAtOffset(x, y);
                cs.showText(clip(cols[i], widths[i]));
            }
            cs.endText();
            cs.setNonStrokingColor(0f, 0f, 0f);
            y -= (ROW_HEIGHT + 2);
        }

        void tableRow(String[] cols, float[] widths, boolean alt) throws IOException {
            ensureSpace(ROW_HEIGHT);
            if (alt) {
                cs.setNonStrokingColor(0.95f, 0.97f, 1.0f);
                cs.addRect(MARGIN, y - 3, CONTENT_W, ROW_HEIGHT);
                cs.fill();
                cs.setNonStrokingColor(0f, 0f, 0f);
            }
            cs.beginText();
            cs.setFont(fontRegular, 8);
            for (int i = 0; i < cols.length; i++) {
                float x = MARGIN + 4;
                for (int j = 0; j < i; j++) x += widths[j] * CONTENT_W;
                cs.newLineAtOffset(x, y);
                cs.showText(clip(cols[i], widths[i]));
                cs.newLineAtOffset(-x, -y);
            }
            cs.endText();
            y -= ROW_HEIGHT;
        }

        private void ensureSpace(float needed) throws IOException {
            if (y - needed < MARGIN + 20) newPage();
        }

        private String clip(String text, float widthFraction) {
            if (text == null) return "";
            float maxWidth = widthFraction * CONTENT_W - 6;
            int maxChars = (int) (maxWidth / 4.8f);
            if (text.length() <= maxChars) return text;
            return text.substring(0, Math.max(0, maxChars - 1)) + "…";
        }

        void close() throws IOException { if (cs != null) cs.close(); }
    }
}
