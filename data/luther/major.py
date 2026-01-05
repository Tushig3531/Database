import os
import re
import csv
from typing import List, Dict, Tuple
from PyPDF2 import PdfReader


def extract_text_from_pdf(pdf_path: str) -> str:
    reader = PdfReader(pdf_path)
    chunks = []
    for page in reader.pages:
        text = page.extract_text() or ""
        chunks.append(text)
    return "\n".join(chunks)


def normalize_text(raw: str) -> str:
    lines = raw.replace("\r", "\n").split("\n")
    clean_lines = [re.sub(r"\s+", " ", ln).strip() for ln in lines]
    clean_lines = [ln for ln in clean_lines if ln]
    return "\n".join(clean_lines)


def split_program_blocks(normalized_text: str) -> List[str]:
    heading_pattern = re.compile(
        r'^[A-Z]{2}\.[A-Z0-9]+ \- .+$',
        re.MULTILINE
    )

    matches = list(heading_pattern.finditer(normalized_text))
    blocks = []

    for i, m in enumerate(matches):
        start = m.start()
        end = matches[i + 1].start() if i + 1 < len(matches) else len(normalized_text)
        block = normalized_text[start:end].strip()
        if block:
            blocks.append(block)

    return blocks


def parse_departments_file(dept_txt_path: str) -> Dict[str, str]:
    if not os.path.isfile(dept_txt_path):
        print(f'WARNING: departments.txt not found at: {dept_txt_path}')
        return {}

    with open(dept_txt_path, encoding="utf-8") as f:
        content = f.read()

    raw_blocks = re.split(r"\n\s*\n+", content.strip())
    head_to_dept: Dict[str, str] = {}
    last_dept_name = None

    for block in raw_blocks:
        lines = [ln.strip() for ln in block.splitlines() if ln.strip()]
        if not lines:
            continue
        if lines[0].lower() == "departments":
            continue

        first = lines[0]
        is_dept_name_line = (
            "," not in first
            and "@" not in first
            and not any(ch.isdigit() for ch in first)
        )

        if is_dept_name_line:
            dept_name = first
            last_dept_name = dept_name

            if len(lines) < 2:
                continue
            person_line = lines[1]
            person_name = person_line.split(",", 1)[0].strip()
            head_to_dept[person_name] = dept_name

        else:
            if last_dept_name is None:
                continue
            dept_name = last_dept_name
            person_line = first
            person_name = person_line.split(",", 1)[0].strip()
            head_to_dept[person_name] = dept_name

    return head_to_dept


def classify_from_keyword_windows(block: str) -> Tuple[bool, bool]:
    words = re.findall(r"\b\w+\b", block)
    words_lower = [w.lower() for w in words]

    offers_major = False
    offers_minor = False

    for i, w in enumerate(words_lower):
        if w in ("required", "applied"):
            window = words_lower[i:i + 16]
            if "major" in window:
                offers_major = True
            if "minor" in window:
                offers_minor = True

    return offers_major, offers_minor


def parse_program_block(block: str) -> Dict:
    lines = [ln.strip() for ln in block.split("\n") if ln.strip()]
    if not lines:
        return {}

    first_line = lines[0]
    if " - " in first_line:
        code, prog_name = first_line.split(" - ", 1)
    else:
        code, prog_name = first_line, ""
    program_code = code.strip()
    program_name = prog_name.strip()

    if "." in program_code:
        department_code = program_code.split(".", 1)[0]
    else:
        department_code = program_code

    offers_major, offers_minor = classify_from_keyword_windows(block)

    department_head = ""
    for ln in lines[:10]:
        lclean = ln.replace(" ", "").lower()
        if (
            "departmenthead" in lclean
            or "department head" in lclean
            or "programdirector" in lclean
            or "program director" in lclean
        ):
            department_head = ln.split("(", 1)[0].strip()
            break

    return {
        "department_code": department_code,
        "program_name": program_name,
        "program_code": program_code,
        "offers_major": offers_major,
        "offers_minor": offers_minor,
        "department_head": department_head,
    }


def main():
    base_dir = os.path.dirname(os.path.abspath(__file__))

    major_folder = os.path.join(base_dir, "major")
    dept_txt_path = os.path.join(base_dir, "departments.txt")

    head_to_dept = parse_departments_file(dept_txt_path)
    print(f"Loaded {len(head_to_dept)} head/director entries from departments.txt")

    if not os.path.isdir(major_folder):
        print(f'Folder "major" not found next to major.py: {major_folder}')
        return

    pdf_files: List[str] = []
    for root, dirs, files in os.walk(major_folder):
        for fname in files:
            if fname.lower().endswith(".pdf"):
                pdf_files.append(os.path.join(root, fname))

    if not pdf_files:
        print(f"No PDF files found inside folder: {major_folder}")
        return

    pdf_files.sort()

    rows_for_csv: List[Dict] = []
    next_id = 1

    for pdf_path in pdf_files:
        print(f"Processing {pdf_path} ...")
        try:
            raw_text = extract_text_from_pdf(pdf_path)
        except Exception as e:
            print(f"  ERROR reading {pdf_path}: {e}")
            continue

        normalized = normalize_text(raw_text)
        blocks = split_program_blocks(normalized)

        if not blocks:
            print(f"  No program blocks found in {pdf_path}.")
            continue

        for block in blocks:
            rec = parse_program_block(block)
            if not rec:
                continue

            if not (rec["offers_major"] or rec["offers_minor"]):
                continue

            head_name = rec["department_head"]
            full_dept_name = head_to_dept.get(head_name, "").strip()

            if full_dept_name:
                department_for_csv = full_dept_name
            else:
                department_for_csv = rec["department_code"]

            rows_for_csv.append({
                "id": next_id,
                "department": department_for_csv,
                "name": rec["program_name"],
                "program_code": rec["program_code"],
                "offers_major": rec["offers_major"],
                "offers_minor": rec["offers_minor"],
                "source_file": os.path.basename(pdf_path),
            })
            next_id += 1

    if not rows_for_csv:
        print("No programs with 'Required/Applied' windows referring to major/minor found in any PDF.")
        return

    output_csv = os.path.join(base_dir, "major.csv")
    with open(output_csv, "w", newline="", encoding="utf-8") as f:
        fieldnames = [
            "id",
            "department",
            "name",
            "program_code",
            "offers_major",
            "offers_minor",
            "source_file",
        ]
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        for row in rows_for_csv:
            writer.writerow(row)

    print(f"Parsed {len(rows_for_csv)} program(s) from {len(pdf_files)} PDF(s).")
    print(f"Wrote {output_csv}")


if __name__ == "__main__":
    main()
