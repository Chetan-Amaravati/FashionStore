package com.fashionstore.service;

import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.List;

/**
 * Generates tax invoice PDFs for customer orders using OpenPDF.
 */
public class InvoicePdfService {

    private static final Color BRAND_DARK = new Color(28, 28, 28);
    private static final Color BRAND_GOLD = new Color(201, 169, 110);
    private static final Color ROW_ALT = new Color(248, 245, 240);

    public byte[] generateInvoicePdf(Order order, List<OrderItem> items) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 42, 42, 42, 42);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BRAND_DARK);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BRAND_GOLD);
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, BRAND_DARK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font tableHeadFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

            Paragraph brand = new Paragraph("FASHIONSTORE", titleFont);
            doc.add(brand);
            Paragraph sub = new Paragraph("TAX INVOICE & ORDER RECEIPT", subtitleFont);
            sub.setSpacingAfter(18f);
            doc.add(sub);

            String dateStr = order.getCreatedAt() != null
                    ? new SimpleDateFormat("dd MMM yyyy HH:mm").format(order.getCreatedAt())
                    : "N/A";

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(16f);

            PdfPCell left = new PdfPCell();
            left.setBorder(PdfPCell.NO_BORDER);
            left.addElement(new Paragraph("Invoice #: INV-FS-" + order.getOrderId(), headingFont));
            left.addElement(new Paragraph("Order Date: " + dateStr, bodyFont));
            left.addElement(new Paragraph("Order Status: " + safe(order.getOrderStatus()), bodyFont));
            left.addElement(new Paragraph("Payment: " + safe(order.getPaymentMethod()) + " (" + safe(order.getPaymentStatus()) + ")", bodyFont));
            meta.addCell(left);

            PdfPCell right = new PdfPCell();
            right.setBorder(PdfPCell.NO_BORDER);
            right.addElement(new Paragraph("Ship To:", headingFont));
            right.addElement(new Paragraph(safe(order.getShippingName()), bodyFont));
            right.addElement(new Paragraph(safe(order.getShippingPhone()), bodyFont));
            right.addElement(new Paragraph(safe(order.getShippingAddress()), bodyFont));
            meta.addCell(right);
            doc.add(meta);

            PdfPTable table = new PdfPTable(new float[]{4.2f, 2.2f, 1.0f, 1.8f, 1.8f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(16f);

            addHeaderCell(table, "Item", tableHeadFont);
            addHeaderCell(table, "Variant", tableHeadFont);
            addHeaderCell(table, "Qty", tableHeadFont);
            addHeaderCell(table, "Unit Price", tableHeadFont);
            addHeaderCell(table, "Line Total", tableHeadFont);

            boolean alternate = false;
            for (OrderItem item : items) {
                Color bg = alternate ? ROW_ALT : Color.WHITE;
                alternate = !alternate;
                String variant = buildVariantLabel(item);
                double lineTotal = item.getPrice() * item.getQuantity();

                addBodyCell(table, safe(item.getProductName()), bodyFont, bg, Element.ALIGN_LEFT);
                addBodyCell(table, variant, bodyFont, bg, Element.ALIGN_LEFT);
                addBodyCell(table, String.valueOf(item.getQuantity()), bodyFont, bg, Element.ALIGN_RIGHT);
                addBodyCell(table, formatInr(item.getPrice()), bodyFont, bg, Element.ALIGN_RIGHT);
                addBodyCell(table, formatInr(lineTotal), bodyFont, bg, Element.ALIGN_RIGHT);
            }
            doc.add(table);

            PdfPTable totals = new PdfPTable(new float[]{7.4f, 2.6f});
            totals.setWidthPercentage(100);
            addSummaryRow(totals, "Subtotal", formatInr(order.getSubtotalAmount()), bodyFont);
            if (order.getDiscountAmount() > 0) {
                addSummaryRow(totals, "Discount (" + safe(order.getCouponCode()) + ")",
                        "-" + formatInr(order.getDiscountAmount()), bodyFont);
            }
            addSummaryRow(totals, "GST (12%)", formatInr(order.getTaxAmount()), bodyFont);
            addSummaryRow(totals, "Shipping (" + safe(order.getShippingMethod()) + ")",
                    formatInr(order.getShippingAmount()), bodyFont);
            addSummaryRow(totals, "Grand Total", formatInr(order.getTotalAmount()), headingFont);
            doc.add(totals);

            Paragraph footer = new Paragraph("Thank you for shopping with FashionStore. This is a computer-generated invoice.", bodyFont);
            footer.setSpacingBefore(24f);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new IllegalStateException("Failed to render PDF invoice for order #" + order.getOrderId(), e);
        }
    }

    private static void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(BRAND_DARK);
        cell.setPadding(8f);
        cell.setBorderColor(BRAND_DARK);
        table.addCell(cell);
    }

    private static void addBodyCell(PdfPTable table, String text, Font font, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setPadding(7f);
        cell.setHorizontalAlignment(align);
        cell.setBorderColor(new Color(225, 220, 212));
        table.addCell(cell);
    }

    private static void addSummaryRow(PdfPTable table, String label, String val, Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setBorder(PdfPCell.NO_BORDER);
        c1.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c1.setPadding(4f);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(val, font));
        c2.setBorder(PdfPCell.NO_BORDER);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        c2.setPadding(4f);
        table.addCell(c2);
    }

    private static String buildVariantLabel(OrderItem item) {
        String s = item.getSizeName() != null ? item.getSizeName() : "";
        String c = item.getColorName() != null ? item.getColorName() : "";
        if (s.isEmpty() && c.isEmpty()) {
            return "Standard";
        }
        if (s.isEmpty()) {
            return c;
        }
        if (c.isEmpty()) {
            return s;
        }
        return s + " / " + c;
    }

    private static String formatInr(double value) {
        return String.format("INR %.2f", value);
    }

    private static String safe(String v) {
        return v != null ? v : "-";
    }
}
