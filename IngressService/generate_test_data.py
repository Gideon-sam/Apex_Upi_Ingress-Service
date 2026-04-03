import csv
import random
import uuid
import string
from datetime import datetime

# Indian bank IFSC prefixes
BANKS = ["AXIS", "SBIN", "HDFC", "ICIC", "UTIB", "KKBK", "IDFB", "PUNB", "BARB", "CNRB"]
# UPI handles
UPI_HANDLES = ["okaxis", "oksbi", "okhdfcbank", "okicici", "paytm", "ybl", "ibl", "axl"]
# Indian first names
NAMES = ["rahul", "priya", "amit", "neha", "vijay", "anita", "arjun", "kavita", "rohit", "meera",
         "suresh", "deepa", "kiran", "pooja", "raj", "sonia", "nikhil", "ritu", "sanjay", "gita",
         "arun", "swati", "manish", "divya", "ajay", "nisha", "vivek", "rekha", "ashok", "sunita"]
# Remarks
REMARKS = ["Dinner payment", "Rent", "Movie tickets", "Groceries", "Electricity bill",
           "Mobile recharge", "Loan EMI", "Shopping", "Medicine", "Travel booking",
           "Salary split", "Gift", "Tuition fee", "Insurance premium", "Gym membership"]

def generate_txn_id(index):
    """Generate UPI-standard transaction ID: TXN + 8 digits + 4 uppercase + 6 digits"""
    date_part = datetime.now().strftime("%Y%m%d")
    bank = random.choice(BANKS)[:4].ljust(4, 'X')
    seq = str(index).zfill(6)
    return f"TXN{date_part}{bank}{seq}"

def generate_vpa(index):
    name = random.choice(NAMES)
    handle = random.choice(UPI_HANDLES)
    return f"{name}{index}@{handle}"

def main():
    rows = []
    for i in range(1, 5001):
        sender_vpa = generate_vpa(i)
        # Make sure receiver is different from sender
        receiver_vpa = generate_vpa(i + 5000)
        
        row = {
            "txn_id": generate_txn_id(i),
            "amount": round(random.uniform(1, 100000), 2),
            "currency": "INR",
            "payer_vpa": sender_vpa,
            "payee_vpa": receiver_vpa,
            "payer_bank": random.choice(BANKS),
            "payee_bank": random.choice(BANKS),
            "purpose_code": str(random.randint(0, 99)).zfill(2),
            "remarks": random.choice(REMARKS),
            "webhook_url": "http://localhost:9090/mock/gpay/webhook",
            "client_ref": f"JMETER_REF_{i}",
            "timestamp": datetime.now().strftime("%Y-%m-%dT%H:%M:%SZ")
        }
        rows.append(row)

    # Write CSV
    fieldnames = ["txn_id", "amount", "currency", "payer_vpa", "payee_vpa",
                  "payer_bank", "payee_bank", "purpose_code", "remarks",
                  "webhook_url", "client_ref", "timestamp"]

    with open("test_data_5000.csv", "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)

    print(f"Generated test_data_5000.csv with {len(rows)} rows")
    print(f"Sample: {rows[0]}")

if __name__ == "__main__":
    main()
