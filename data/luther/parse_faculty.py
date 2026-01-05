import csv

INPUT_FILE = "data/luther/faculty.csv"
OUTPUT_FILE = "data/luther/faculty_clean.csv"
LUTHER_DOMAIN = "@luther.edu"

def normalize_email(username: str) -> str | None:
    if not username:
        return None
    username = username.strip()
    if "@" in username:
        return username
    return username + LUTHER_DOMAIN

def main():
    current_department = None
    rows_out = []

    with open(INPUT_FILE, newline="", encoding="utf-8-sig") as f:
        reader = csv.reader(f)

        for row in reader:
            row += [""] * (5 - len(row))

            name, title, email_user, phone_ext, office = row

            if not any(cell.strip() for cell in row):
                continue

            if name.startswith("Luther College Faculty and Staff Listing"):
                continue

            if name == "Name" and title == "Title":
                continue

            if name.strip() and not any(c.strip() for c in row[1:]):
                current_department = name.strip()
                continue

            if current_department is None:
                continue

            full_email = normalize_email(email_user)

            rows_out.append({
                "department": current_department,
                "name": name.strip(),
                "title": title.strip(),
                "email_username": email_user.strip(),
                "full_email": full_email or "",
                "phone_ext": phone_ext.strip(),
                "office": office.strip(),
            })

    fieldnames = [
        "department",
        "name",
        "title",
        "email_username",
        "full_email",
        "phone_ext",
        "office",
    ]

    with open(OUTPUT_FILE, "w", newline="", encoding="utf-8") as f_out:
        writer = csv.DictWriter(f_out, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows_out)

    print(f"Wrote {len(rows_out)} faculty/staff rows to {OUTPUT_FILE}")

if __name__ == "__main__":
    main()
