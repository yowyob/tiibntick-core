package com.yowyob.tiibntick.core.billing.invoice.adapter.out.pdf;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.Invoice;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.InvoiceLine;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.Money;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.LegalProfile;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.TaxLine;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Renders an invoice as a PDF (D-357, audit 2026-12-25 BIL-002): issuer, number, dates, client, lines, VAT breakdown
 * per rate, totals and the legal mentions the invoice itself carries. Pure function of the invoice: no network, no
 * clock, so it is testable and a retry produces the same document.
 */
public final class InvoicePdfRenderer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font TEXT = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font SMALL = FontFactory.getFont(FontFactory.HELVETICA, 8);

    private InvoicePdfRenderer() {
    }

    public static byte[] render(Invoice invoice) {
        return render(invoice, null);
    }

    /** With the legal profile of the issuer's country (D-381): its footer and, without a profile, the absence of VAT. */
    public static byte[] render(Invoice invoice, LegalProfile profile) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.addTitle("Facture " + invoice.getNumber().value());
            doc.add(new Paragraph("FACTURE " + invoice.getNumber().value(), TITLE));
            doc.add(new Paragraph(" ", TEXT));
            doc.add(parties(invoice));
            doc.add(new Paragraph(" ", TEXT));
            doc.add(lines(invoice));
            doc.add(new Paragraph(" ", TEXT));
            doc.add(totals(invoice));
            doc.add(new Paragraph(" ", TEXT));
            doc.add(new Paragraph(legal(invoice, profile), SMALL));
        } catch (DocumentException e) {
            throw new IllegalStateException("Invoice PDF could not be rendered: " + e.getMessage(), e);
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
        return out.toByteArray();
    }

    private static PdfPTable parties(Invoice inv) throws DocumentException {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        t.addCell(box("Émetteur", issuer(inv)));
        t.addCell(box("Client", "Référence client : " + nullToDash(inv.getClientId())
                + (inv.getMissionId() != null ? "\nLivraison : " + inv.getMissionId() : "")
                + (inv.getSalesOrderId() != null ? "\nCommande : " + inv.getSalesOrderId() : "")));
        t.addCell(box("Dates", "Émise le : " + date(inv.getIssuedAt()) + "\nÉchéance : " + date(inv.getDueAt())
                + (inv.getPaidAt() != null ? "\nPayée le : " + date(inv.getPaidAt()) : "")));
        t.addCell(box("Statut", String.valueOf(inv.getStatus()) + "\nPays : " + nullToDash(inv.getCountryCode())));
        return t;
    }

    private static String issuer(Invoice inv) {
        String name = inv.getIssuerTradeName() != null && !inv.getIssuerTradeName().isBlank()
                ? inv.getIssuerTradeName() : "TiiBnTick";
        return name + (inv.getIssuerOrgType() != null ? "\nType : " + inv.getIssuerOrgType() : "")
                + (inv.getIssuerOrgId() != null ? "\nRéférence : " + inv.getIssuerOrgId() : "");
    }

    private static PdfPTable lines(Invoice inv) throws DocumentException {
        PdfPTable t = new PdfPTable(new float[]{5f, 1.2f, 2f, 2f});
        t.setWidthPercentage(100);
        for (String h : new String[]{"Désignation", "Qté", "Prix unitaire", "Total"}) {
            PdfPCell c = new PdfPCell(new Phrase(h, BOLD));
            c.setBackgroundColor(java.awt.Color.LIGHT_GRAY);
            t.addCell(c);
        }
        for (InvoiceLine l : inv.getLines()) {
            t.addCell(new PdfPCell(new Phrase(l.description(), TEXT)));
            t.addCell(right(trim(l.quantity())));
            t.addCell(right(money(l.unitPrice())));
            t.addCell(right(money(l.lineTotal())));
        }
        return t;
    }

    private static PdfPTable totals(Invoice inv) throws DocumentException {
        PdfPTable t = new PdfPTable(new float[]{6f, 3f});
        t.setWidthPercentage(60);
        t.setHorizontalAlignment(Element.ALIGN_RIGHT);
        row(t, "Total hors taxes", money(inv.getSubtotalExTax()), false);
        for (var d : inv.getDiscounts()) {
            row(t, "Remise", "- " + money(d.appliedAmount()), false);
        }
        for (TaxLine tax : inv.getTaxLines()) {
            row(t, tax.taxName() + " (" + trim(tax.ratePercent()) + " %) sur " + money(tax.taxableBase()),
                    money(tax.taxAmount()), false);
        }
        row(t, "Total TVA", money(inv.getTotalTax()), false);
        row(t, "TOTAL À PAYER (TTC)", money(inv.getNetAmount()), true);
        return t;
    }

    private static String legal(Invoice inv, LegalProfile profile) {
        boolean exempt = Boolean.FALSE.equals(inv.getVatApplicable());
        String country = profile == null ? "" : profile.isNone()
                ? "Aucun profil légal pour le pays " + profile.countryCode() + " : aucune TVA n'est facturée. "
                : (profile.footerText() == null || profile.footerText().isBlank() ? "" : profile.footerText().strip() + " ");
        return country + (exempt ? "Émetteur non assujetti à la TVA : aucune TVA n'est facturée. " : "")
                + "Les prix s'entendent toutes taxes comprises lorsque le total TTC est indiqué. "
                + "Facture n° " + inv.getNumber().value() + ", émise via la plateforme TiiBnTick.";
    }

    private static void row(PdfPTable t, String label, String value, boolean bold) {
        Font f = bold ? BOLD : TEXT;
        PdfPCell a = new PdfPCell(new Phrase(label, f));
        a.setBorder(Rectangle.NO_BORDER);
        PdfPCell b = new PdfPCell(new Phrase(value, f));
        b.setBorder(Rectangle.NO_BORDER);
        b.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(a);
        t.addCell(b);
    }

    private static PdfPCell box(String title, String body) {
        Phrase p = new Phrase();
        p.add(new com.lowagie.text.Chunk(title + "\n", BOLD));
        p.add(new com.lowagie.text.Chunk(body, TEXT));
        PdfPCell c = new PdfPCell(p);
        c.setPadding(6);
        return c;
    }

    private static PdfPCell right(String v) {
        PdfPCell c = new PdfPCell(new Phrase(v, TEXT));
        c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return c;
    }

    private static String money(Money m) {
        return m == null ? "-" : m.amount().setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + m.currency();
    }

    private static String trim(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }

    private static String date(LocalDateTime t) {
        return t == null ? "-" : t.format(DATE);
    }

    private static String nullToDash(String v) {
        return v == null || v.isBlank() ? "-" : v;
    }
}
