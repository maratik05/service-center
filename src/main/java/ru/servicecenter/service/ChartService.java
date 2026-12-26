package ru.servicecenter.service;

import org.springframework.stereotype.Service;
import ru.servicecenter.service.ReportService.CategoryRow;
import ru.servicecenter.service.ReportService.MonthRow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

/**
 * Генерация графиков в виде встроенного SVG.
 * Никаких внешних JS-библиотек и CDN: графики работают даже без интернета.
 */
@Service
public class ChartService {

    private static final String[] COLORS = {
            "#2563eb", "#0d9488", "#f59e0b", "#7c3aed", "#e11d48", "#475569"
    };

    /** График 1: столбчатая диаграмма «Выручка по месяцам». */
    public String monthlyBarChart(List<MonthRow> rows) {
        int width = 780;
        int height = 320;
        int left = 68, right = 24, top = 32, bottom = 56;
        int plotWidth = width - left - right;
        int plotHeight = height - top - bottom;

        BigDecimal max = rows.stream().map(MonthRow::revenue)
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        if (max.compareTo(BigDecimal.ZERO) == 0) {
            return emptyChart(width, height, "Нет выручки за выбранный период");
        }
        // Округляем верхнюю границу вверх до «красивого» значения
        double niceMax = niceCeiling(max.doubleValue());

        StringBuilder svg = new StringBuilder();
        svg.append(svgOpen(width, height));
        svg.append("<text x=\"").append(left).append("\" y=\"20\" class=\"chart-title\">Выручка по месяцам, ₽</text>");

        // Сетка и подписи оси Y
        for (int i = 0; i <= 4; i++) {
            int y = top + plotHeight - (plotHeight * i / 4);
            double val = niceMax * i / 4.0;
            svg.append("<line x1=\"").append(left).append("\" y1=\"").append(y)
                    .append("\" x2=\"").append(width - right).append("\" y2=\"").append(y)
                    .append("\" stroke=\"#e2e8f0\" stroke-dasharray=\"").append(i == 0 ? "0" : "4 4").append("\"/>");
            svg.append("<text x=\"").append(left - 8).append("\" y=\"").append(y + 4)
                    .append("\" text-anchor=\"end\" class=\"chart-axis\">").append(shortMoney(val)).append("</text>");
        }

        int n = Math.max(rows.size(), 1);
        double slot = (double) plotWidth / n;
        double barWidth = Math.min(64, slot * 0.58);
        for (int i = 0; i < rows.size(); i++) {
            MonthRow row = rows.get(i);
            double barHeight = row.revenue().doubleValue() / niceMax * plotHeight;
            double x = left + i * slot + (slot - barWidth) / 2.0;
            double y = top + plotHeight - barHeight;
            svg.append("<rect x=\"").append(fmt(x)).append("\" y=\"").append(fmt(y))
                    .append("\" width=\"").append(fmt(barWidth)).append("\" height=\"").append(fmt(Math.max(barHeight, 1)))
                    .append("\" rx=\"5\" fill=\"url(#barGradient)\"/>");
            svg.append("<text x=\"").append(fmt(x + barWidth / 2)).append("\" y=\"").append(fmt(y - 7))
                    .append("\" text-anchor=\"middle\" class=\"chart-value\">")
                    .append(shortMoney(row.revenue().doubleValue())).append("</text>");
            svg.append("<text x=\"").append(fmt(x + barWidth / 2)).append("\" y=\"").append(height - 24)
                    .append("\" text-anchor=\"middle\" class=\"chart-axis\">")
                    .append(escape(row.label())).append("</text>");
            svg.append("<text x=\"").append(fmt(x + barWidth / 2)).append("\" y=\"").append(height - 9)
                    .append("\" text-anchor=\"middle\" class=\"chart-sub\">заказов: ").append(row.orderCount()).append("</text>");
        }

        svg.append("</svg>");
        return svg.toString();
    }

    /** График 2: кольцевая диаграмма «Структура выручки по категориям». */
    public String categoryDonutChart(List<CategoryRow> rows) {
        int width = 780;
        int height = 320;
        double total = rows.stream().map(CategoryRow::revenue)
                .filter(r -> r.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
        if (total <= 0) {
            return emptyChart(width, height, "Нет данных о выручке по категориям");
        }

        int cx = 155, cy = 165, radius = 98, stroke = 34;
        double circumference = 2 * Math.PI * radius;

        StringBuilder svg = new StringBuilder();
        svg.append(svgOpen(width, height));
        svg.append("<text x=\"24\" y=\"20\" class=\"chart-title\">Структура выручки по категориям</text>");
        svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy).append("\" r=\"").append(radius)
                .append("\" fill=\"none\" stroke=\"#eef2f7\" stroke-width=\"").append(stroke).append("\"/>");

        double offset = 0;
        int idx = 0;
        for (CategoryRow row : rows) {
            double value = row.revenue().doubleValue();
            String color = COLORS[idx % COLORS.length];
            idx++;
            if (value <= 0) {
                continue;
            }
            double len = value / total * circumference;
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy).append("\" r=\"").append(radius)
                    .append("\" fill=\"none\" stroke=\"").append(color).append("\" stroke-width=\"").append(stroke)
                    .append("\" stroke-dasharray=\"").append(fmt(len)).append(' ').append(fmt(circumference - len))
                    .append("\" stroke-dashoffset=\"").append(fmt(-offset))
                    .append("\" transform=\"rotate(-90 ").append(cx).append(' ').append(cy).append(")\"/>");
            offset += len;
        }
        svg.append("<text x=\"").append(cx).append("\" y=\"").append(cy - 4)
                .append("\" text-anchor=\"middle\" class=\"chart-total\">")
                .append(shortMoney(total)).append("</text>");
        svg.append("<text x=\"").append(cx).append("\" y=\"").append(cy + 18)
                .append("\" text-anchor=\"middle\" class=\"chart-sub\">всего выручки</text>");

        // Легенда
        int legendX = 330;
        int legendY = 68;
        int legendIdx = 0;
        for (CategoryRow row : rows) {
            String color = COLORS[legendIdx++ % COLORS.length];
            svg.append("<rect x=\"").append(legendX).append("\" y=\"").append(legendY - 11)
                    .append("\" width=\"14\" height=\"14\" rx=\"3\" fill=\"").append(color).append("\"/>");
            svg.append("<text x=\"").append(legendX + 24).append("\" y=\"").append(legendY)
                    .append("\" class=\"chart-legend\">").append(escape(row.category())).append("</text>");
            svg.append("<text x=\"").append(width - 30).append("\" y=\"").append(legendY)
                    .append("\" text-anchor=\"end\" class=\"chart-legend\">")
                    .append(row.sharePercent()).append("% · ").append(shortMoney(row.revenue().doubleValue()))
                    .append("</text>");
            legendY += 36;
        }
        svg.append("</svg>");
        return svg.toString();
    }

    private String svgOpen(int width, int height) {
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 " + width + " " + height
                + "\" width=\"100%\" height=\"auto\" role=\"img\">"
                + "<defs><linearGradient id=\"barGradient\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">"
                + "<stop offset=\"0%\" stop-color=\"#3b82f6\"/><stop offset=\"100%\" stop-color=\"#1d4ed8\"/>"
                + "</linearGradient></defs>"
                + "<style>"
                + ".chart-title{font:600 14px 'Segoe UI',Arial,sans-serif;fill:#1e293b}"
                + ".chart-axis{font:12px 'Segoe UI',Arial,sans-serif;fill:#64748b}"
                + ".chart-sub{font:11px 'Segoe UI',Arial,sans-serif;fill:#94a3b8}"
                + ".chart-value{font:600 12px 'Segoe UI',Arial,sans-serif;fill:#1e40af}"
                + ".chart-total{font:700 20px 'Segoe UI',Arial,sans-serif;fill:#0f172a}"
                + ".chart-legend{font:13px 'Segoe UI',Arial,sans-serif;fill:#334155}"
                + ".chart-empty{font:14px 'Segoe UI',Arial,sans-serif;fill:#64748b}"
                + "</style>";
    }

    private String emptyChart(int width, int height, String message) {
        return svgOpen(width, height)
                + "<text x=\"" + width / 2 + "\" y=\"" + height / 2 + "\" text-anchor=\"middle\" class=\"chart-empty\">"
                + escape(message) + "</text></svg>";
    }

    private double niceCeiling(double value) {
        if (value <= 0) return 1000;
        double exp = Math.pow(10, Math.floor(Math.log10(value)));
        double frac = value / exp;
        double nice = frac <= 1 ? 1 : frac <= 2 ? 2 : frac <= 2.5 ? 2.5 : frac <= 5 ? 5 : 10;
        return nice * exp;
    }

    private String shortMoney(double value) {
        if (value >= 1_000_000) {
            return String.format(Locale.ROOT, "%.1f млн", value / 1_000_000);
        }
        if (value >= 10_000) {
            return String.format(Locale.ROOT, "%.0f тыс", value / 1_000);
        }
        return String.format(Locale.ROOT, "%.0f", value);
    }

    private String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private String escape(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }
}
