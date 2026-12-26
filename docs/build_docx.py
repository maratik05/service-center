"""Конвертация пояснительной записки (Markdown) в DOCX для сдачи курсовой работы."""

import re
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

BASE = Path(__file__).resolve().parent
MD_FILE = BASE / "Отчёт_по_курсовой_работе.md"
DOCX_FILE = BASE / "Отчёт_по_курсовой_работе.docx"


def shade_cell(cell, fill="E8EEF7"):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:fill"), fill)
    tc_pr.append(shd)


def set_cell_borders(cell, color="B8C4D4"):
    tc_pr = cell._tc.get_or_add_tcPr()
    borders = OxmlElement("w:tcBorders")
    for side in ("top", "left", "bottom", "right"):
        el = OxmlElement(f"w:{side}")
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), "4")
        el.set(qn("w:color"), color)
        borders.append(el)
    tc_pr.append(borders)


def add_rich_text(paragraph, text, font_size=14, base_bold=False):
    """Разбор **жирный**, `код`, [ссылка](url)."""
    tokens = re.split(r"(\*\*[^*]+\*\*|`[^`]+`|\[[^\]]+\]\([^)]+\))", text)
    for token in tokens:
        if not token:
            continue
        if token.startswith("**") and token.endswith("**"):
            run = paragraph.add_run(token[2:-2])
            run.bold = True
        elif token.startswith("`") and token.endswith("`"):
            run = paragraph.add_run(token[1:-1])
            run.font.name = "Consolas"
            run.font.size = Pt(font_size - 2)
            run.font.color.rgb = RGBColor(0x1E, 0x40, 0xAF)
        elif token.startswith("["):
            m = re.match(r"\[([^\]]+)\]\(([^)]+)\)", token)
            if m:
                run = paragraph.add_run(f"{m.group(1)} ({m.group(2)})")
                run.font.size = Pt(font_size - 1)
                run.font.color.rgb = RGBColor(0x1D, 0x4E, 0xD8)
            else:
                paragraph.add_run(token)
        else:
            run = paragraph.add_run(token)
            run.bold = base_bold
        if run.font.name is None:
            run.font.name = "Times New Roman"
        if run.font.size is None:
            run.font.size = Pt(font_size)


def add_code_block(doc, lines):
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Cm(0.5)
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(8)
    p.paragraph_format.line_spacing = 1.0
    run = p.add_run("\n".join(lines))
    run.font.name = "Consolas"
    run.font.size = Pt(9.5)
    p_pr = p._p.get_or_add_pPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), "F4F6FA")
    p_pr.append(shd)


def add_table(doc, rows):
    cleaned = [[c.strip() for c in r.strip().strip("|").split("|")] for r in rows]
    cleaned = [r for r in cleaned if not all(re.fullmatch(r":?-{2,}:?", c or "") for c in r)]
    if not cleaned:
        return
    ncols = max(len(r) for r in cleaned)
    table = doc.add_table(rows=len(cleaned), cols=ncols)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = True
    for i, row in enumerate(cleaned):
        for j in range(ncols):
            cell = table.cell(i, j)
            cell.text = ""
            p = cell.paragraphs[0]
            p.paragraph_format.space_before = Pt(2)
            p.paragraph_format.space_after = Pt(2)
            p.paragraph_format.line_spacing = 1.1
            add_rich_text(p, row[j] if j < len(row) else "", font_size=10.5, base_bold=(i == 0))
            set_cell_borders(cell)
            if i == 0:
                shade_cell(cell)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def add_page_number(paragraph):
    run = paragraph.add_run("Стр. ")
    run.font.size = Pt(9)
    fld = OxmlElement("w:fldSimple")
    fld.set(qn("w:instr"), "PAGE")
    paragraph._p.append(fld)


def build():
    doc = Document()
    section = doc.sections[0]
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.5)
    section.bottom_margin = Cm(2.0)
    section.left_margin = Cm(2.5)
    section.right_margin = Cm(2.0)

    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(14)
    normal.paragraph_format.line_spacing = 1.5
    normal.paragraph_format.space_after = Pt(6)

    footer = section.footer.paragraphs[0]
    footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    add_page_number(footer)

    lines = MD_FILE.read_text(encoding="utf-8").splitlines()
    i = 0
    title_done = False
    while i < len(lines):
        line = lines[i].rstrip()
        if not line.strip():
            i += 1
            continue

        if line.startswith("# ") and not title_done:
            title_done = True
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_before = Pt(72)
            p.paragraph_format.space_after = Pt(14)
            r = p.add_run("КУРСОВАЯ РАБОТА")
            r.bold = True
            r.font.size = Pt(20)
            p2 = doc.add_paragraph()
            p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p2.paragraph_format.space_after = Pt(36)
            add_rich_text(p2, line[2:].strip(), font_size=16, base_bold=True)
            i += 1
            continue

        if line.startswith("---"):
            i += 1
            # Разрыв страницы после титульного блока
            if title_done and len(doc.paragraphs) < 12:
                doc.add_page_break()
            continue

        if line.startswith("## "):
            text = line[3:].strip()
            p = doc.add_paragraph()
            p.paragraph_format.space_before = Pt(14)
            p.paragraph_format.space_after = Pt(8)
            p.paragraph_format.keep_with_next = True
            r = p.add_run(text)
            r.bold = True
            r.font.size = Pt(16)
            r.font.name = "Times New Roman"
            i += 1
            continue

        if line.startswith("### "):
            text = line[4:].strip()
            p = doc.add_paragraph()
            p.paragraph_format.space_before = Pt(10)
            p.paragraph_format.space_after = Pt(6)
            p.paragraph_format.keep_with_next = True
            r = p.add_run(text)
            r.bold = True
            r.font.size = Pt(14)
            r.font.name = "Times New Roman"
            i += 1
            continue

        if line.startswith("```"):
            lang = line[3:].strip()
            i += 1
            block = []
            while i < len(lines) and not lines[i].startswith("```"):
                block.append(lines[i])
                i += 1
            i += 1
            if lang == "mermaid":
                # ER-диаграмму выводим в виде читаемого описания связей
                add_code_block(doc, [
                    "Схема связей (ER):",
                    "  CLIENTS (1) ───< (N) REPAIR_ORDERS",
                    "  CLIENTS: id (PK), full_name, phone",
                    "  REPAIR_ORDERS: id (PK), order_number (UNIQUE), client_id (FK),",
                    "    device, category, status, master, description,",
                    "    received_at, completed_at, total_cost",
                ])
            else:
                add_code_block(doc, block)
            continue

        if line.startswith("|") and i + 1 < len(lines) and lines[i + 1].startswith("|"):
            rows = []
            while i < len(lines) and lines[i].startswith("|"):
                rows.append(lines[i])
                i += 1
            add_table(doc, rows)
            continue

        if line.startswith("> "):
            p = doc.add_paragraph()
            p.paragraph_format.left_indent = Cm(0.8)
            p.paragraph_format.space_after = Pt(6)
            add_rich_text(p, line[2:].strip(), font_size=12)
            for r in p.runs:
                r.italic = True
            i += 1
            continue

        m = re.match(r"^(\s*)([-*]|\d+\.)\s+(.*)$", line)
        if m:
            indent, marker, text = m.groups()
            p = doc.add_paragraph(style="List Number" if marker[0].isdigit() else "List Bullet")
            p.paragraph_format.left_indent = Cm(0.9 if not indent else 1.5)
            p.paragraph_format.space_after = Pt(3)
            p.paragraph_format.line_spacing = 1.35
            add_rich_text(p, text, font_size=13)
            i += 1
            continue

        p = doc.add_paragraph()
        p.paragraph_format.first_line_indent = Cm(1.0)
        add_rich_text(p, line.strip(), font_size=14)
        i += 1

    # Вставка скриншотов в Приложение А
    shots = [
        ("Рис. 1. Главная страница (дашборд): KPI, график 1 и график 2", "01-dashboard.png"),
        ("Рис. 2. Страница «Заказы»: таблица и форма добавления", "02-orders.png"),
        ("Рис. 3. Страница «Отчёты»: три отчёта и фильтр периода", "03-reports.png"),
    ]
    doc.add_page_break()
    for caption, filename in shots:
        path = BASE / "screenshots" / filename
        if path.exists():
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.add_run().add_picture(str(path), width=Cm(16.0))
            cap = doc.add_paragraph()
            cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
            cap.paragraph_format.space_after = Pt(14)
            r = cap.add_run(caption)
            r.font.size = Pt(11)
            r.italic = True

    doc.save(DOCX_FILE)
    print(f"Создан: {DOCX_FILE} ({DOCX_FILE.stat().st_size} bytes)")


if __name__ == "__main__":
    build()
