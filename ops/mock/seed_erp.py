"""Seeds the ERP business services (accounts, stock, trade, CRM, HR, office, support, billing).

Order matters and is encoded in `seed()`: stock needs products+warehouses, payments need
parties, invoice confirmation needs a fiscal year with the standard chart of accounts.
"""
from __future__ import annotations

from decimal import Decimal

from ops.mock import catalog
from ops.mock.client import Seed

VAT = Decimal("0.10")


def _inventory(seed: Seed) -> tuple[dict[str, str], list[str]]:
    warehouses = [seed.call(f"warehouse {code}", "inventory", "warehouses",
                            {"code": code, "name": name}).get("id")
                  for code, name in catalog.WAREHOUSES]
    products: dict[str, str] = {}
    for index, (sku, name, unit, price) in enumerate(catalog.PRODUCTS):
        created = seed.call(f"product {sku}", "inventory", "products",
                            {"sku": sku, "name": name, "barcode": f"62{index:011d}",
                             "unit": unit, "salePrice": price})
        if created.get("id"):
            products[sku] = created["id"]
    for index, (sku, product_id) in enumerate(products.items()):
        seed.call(f"stock in {sku}", "inventory", "stock/in",
                  {"productId": product_id, "warehouseId": warehouses[0],
                   "quantity": 20 + (index % 9) * 5, "referenceType": "MOCK_SEED"})
    for sku in list(products)[:4]:  # a little inter-warehouse movement
        seed.call(f"transfer {sku}", "inventory", "stock/transfer",
                  {"productId": products[sku], "fromWarehouseId": warehouses[0],
                   "toWarehouseId": warehouses[1], "quantity": 5})
    for sku in list(products)[4:8]:
        seed.call(f"stock out {sku}", "inventory", "stock/out",
                  {"productId": products[sku], "warehouseId": warehouses[0], "quantity": 3,
                   "referenceType": "MOCK_SALE"})
    for sku in list(products)[8:10]:
        seed.call(f"stocktaking {sku}", "inventory", "stock/stocktaking",
                  {"productId": products[sku], "warehouseId": warehouses[0], "counted": 42})
    return products, warehouses


def _parties(seed: Seed) -> tuple[dict[str, str], dict[str, str]]:
    customers = {name: seed.call(f"customer {name}", "trade", "customers",
                                 {"name": name, "phone": phone, "email": email,
                                  "nationalId": national_id, "address": address}).get("id")
                 for name, phone, email, national_id, address in catalog.CUSTOMERS}
    suppliers = {name: seed.call(f"supplier {name}", "trade", "suppliers",
                                 {"name": name, "phone": phone, "email": email,
                                  "nationalId": national_id, "address": address}).get("id")
                 for name, phone, email, national_id, address in catalog.SUPPLIERS}
    return customers, suppliers


def _accounting(seed: Seed, customers: dict[str, str]) -> str:
    title, start, end = catalog.FISCAL_YEAR
    fiscal_year = seed.call("fiscal year", "accounting", "accounting/fiscal-years",
                            {"title": title, "startDate": start, "endDate": end})
    fiscal_year_id = fiscal_year.get("id")
    accounts: dict[str, str] = {}
    for code, name, type_ in catalog.CHART_OF_ACCOUNTS:
        created = seed.call(f"account {code} {name}", "accounting", "accounting/accounts",
                            {"fiscalYearId": fiscal_year_id, "code": code, "name": name, "type": type_})
        if created.get("id"):
            accounts[code] = created["id"]
    banks = [seed.call(f"bank account {name}", "accounting", "accounting/bank-accounts",
                       {"fiscalYearId": fiscal_year_id, "name": name, "bankName": bank,
                        "accountNumber": number, "glAccountId": accounts.get(gl), "cash": cash}).get("id")
             for name, bank, number, gl, cash in catalog.BANK_ACCOUNTS]
    _journal(seed, fiscal_year_id, accounts)
    _payments(seed, fiscal_year_id, banks, customers)
    _cheques(seed, fiscal_year_id, banks, customers)
    return fiscal_year_id


def _journal(seed: Seed, fiscal_year_id: str, accounts: dict[str, str]) -> None:
    entry = seed.call("journal entry: opening capital", "accounting", "accounting/journal-entries", {
        "fiscalYearId": fiscal_year_id,
        "date": "2025-04-05",
        "description": "ثبت سرمایه اولیه و موجودی نقد شرکت",
        "lines": [
            {"accountId": accounts.get("1001"), "debit": 750_000_000, "credit": 0,
             "description": "واریز به حساب بانکی شرکت"},
            {"accountId": accounts.get("1201"), "debit": 1_200_000_000, "credit": 0,
             "description": "موجودی اولیه کالا"},
            {"accountId": accounts.get("3001"), "debit": 0, "credit": 1_950_000_000,
             "description": "سرمایه اولیه سهامداران"},
        ],
    })
    if entry.get("id"):
        seed.call("journal entry: post", "accounting", f"accounting/journal-entries/{entry['id']}/post")


def _payments(seed: Seed, fiscal_year_id: str, banks: list[str], customers: dict[str, str]) -> None:
    party = next(iter(customers))
    seed.call("payment: receipt", "accounting", "accounting/payments",
              {"fiscalYearId": fiscal_year_id, "type": "RECEIPT", "date": "2025-05-11",
               "partyName": party, "amount": 120_000_000, "bankAccountId": banks[0],
               "description": "دریافت بخشی از مطالبات مشتری"})
    seed.call("payment: outgoing", "accounting", "accounting/payments",
              {"fiscalYearId": fiscal_year_id, "type": "PAYMENT", "date": "2025-05-13",
               "partyName": catalog.SUPPLIERS[0][0], "amount": 85_000_000, "bankAccountId": banks[0],
               "description": "پرداخت به تامین‌کننده تجهیزات"})


def _cheques(seed: Seed, fiscal_year_id: str, banks: list[str], customers: dict[str, str]) -> None:
    party = list(customers)[1]
    received = seed.call("cheque: received", "accounting", "accounting/cheques",
                         {"fiscalYearId": fiscal_year_id, "direction": "RECEIVED", "chequeNumber": "542311",
                          "bankName": "ملت", "dueDate": "2025-06-20", "amount": 260_000_000, "partyName": party})
    if received.get("id"):
        seed.call("cheque: deposit", "accounting", f"accounting/cheques/{received['id']}/deposit",
                  {"bankAccountId": banks[0]})
        seed.call("cheque: clear", "accounting", f"accounting/cheques/{received['id']}/clear",
                  {"fiscalYearId": fiscal_year_id, "clearedOn": "2025-06-21"})
    issued = seed.call("cheque: issued", "accounting", "accounting/cheques",
                       {"fiscalYearId": fiscal_year_id, "direction": "ISSUED", "chequeNumber": "318764",
                        "bankName": "صادرات", "dueDate": "2025-07-05", "amount": 150_000_000,
                        "partyName": catalog.SUPPLIERS[1][0]})
    if issued.get("id"):
        seed.call("cheque: bounce", "accounting", f"accounting/cheques/{issued['id']}/bounce")
    seed.call("cheque: in hand", "accounting", "accounting/cheques",
              {"fiscalYearId": fiscal_year_id, "direction": "RECEIVED", "chequeNumber": "771204",
               "bankName": "سامان", "dueDate": "2025-08-10", "amount": 190_000_000,
               "partyName": list(customers)[2]})


def _trade(seed: Seed, products: dict[str, str], warehouses: list[str], fiscal_year_id: str,
           customers: dict[str, str], suppliers: dict[str, str]) -> None:
    price_list = seed.call("price list", "trade", "price-lists", {"name": catalog.PRICE_LIST[0]})
    for sku, price in catalog.PRICE_LIST[1]:
        seed.call(f"price list: {sku}", "trade", f"price-lists/{price_list.get('id')}/prices",
                  {"sku": sku, "price": price})
    for index, (sku, price) in enumerate(catalog.PRICE_LIST[1][:3]):
        name = catalog.PRODUCTS[[p[0] for p in catalog.PRODUCTS].index(sku)][1]
        quotation = seed.call(f"quotation {sku}", "trade", "quotations", {
            "partyName": list(customers)[index % len(customers)], "date": "2025-05-06",
            "lines": [{"sku": sku, "name": name, "quantity": 2 + index, "unitPrice": price}]})
        action = ("send", "accept", "reject")[index]
        if quotation.get("id"):
            seed.call(f"quotation {sku}: {action}", "trade", f"quotations/{quotation['id']}/{action}")
    sales_statuses = []
    for index, (name, customer_id) in enumerate(list(customers.items())[:5]):
        skus = list(products)[index:index + 3] or list(products)[:2]
        lines = [{"productId": products[sku], "sku": sku,
                  "name": catalog.PRODUCTS[[p[0] for p in catalog.PRODUCTS].index(sku)][1],
                  "quantity": 1 + index, "unitPrice": catalog.PRODUCTS[[p[0] for p in catalog.PRODUCTS].index(sku)][3]}
                 for sku in skus]
        subtotal = sum(Decimal(line["unitPrice"]) * Decimal(line["quantity"]) for line in lines)
        invoice = seed.call(f"sales invoice {name}", "trade", "sales-invoices", {
            "customerId": customer_id, "date": "2025-05-1%d" % (index % 9 + 1),
            "tax": int(subtotal * VAT), "warehouseId": warehouses[0] if index < 3 else None, "lines": lines})
        if invoice.get("id"):
            sales_statuses.append(invoice["id"])
            seed.call(f"sales invoice {name}: confirm", "trade", f"sales-invoices/{invoice['id']}/confirm",
                      {"fiscalYearId": fiscal_year_id})
    for index, (name, supplier_id) in enumerate(list(suppliers.items())[:3]):
        skus = list(products)[index + 10:index + 12]
        lines = [{"productId": products[sku], "sku": sku,
                  "name": catalog.PRODUCTS[[p[0] for p in catalog.PRODUCTS].index(sku)][1],
                  "quantity": 4 + index, "unitPrice": int(catalog.PRODUCTS[[p[0] for p in catalog.PRODUCTS].index(sku)][3] * Decimal("0.7"))}
                 for sku in skus]
        purchase = seed.call(f"purchase invoice {name}", "trade", "purchase-invoices", {
            "supplierId": supplier_id, "date": "2025-05-08", "tax": 12_000_000,
            "warehouseId": warehouses[0], "lines": lines})
        if purchase.get("id"):
            seed.call(f"purchase invoice {name}: confirm", "trade",
                      f"purchase-invoices/{purchase['id']}/confirm", {"fiscalYearId": fiscal_year_id})
    seed.note(f"sales invoices created: {len(sales_statuses)}")


def _crm(seed: Seed) -> None:
    for full_name, company, phone, email in catalog.CRM_CONTACTS:
        seed.call(f"crm contact {full_name}", "crm", "crm/contacts",
                  {"fullName": full_name, "company": company, "phone": phone, "email": email})
    leads = []
    for index, (name, source, phone) in enumerate(catalog.CRM_LEADS):
        lead = seed.call(f"crm lead {name}", "crm", "crm/leads",
                         {"name": name, "source": source, "phone": phone})
        stage = ("CONTACTED", "QUALIFIED", "LOST")[index % 3]
        if lead.get("id"):
            leads.append(lead["id"])
            seed.call(f"crm lead {name}: {stage}", "crm", f"crm/leads/{lead['id']}/status", {"status": stage})
    for index, (name, amount) in enumerate(catalog.CRM_OPPORTUNITIES):
        opportunity = seed.call(f"crm opportunity {name}", "crm", "crm/opportunities",
                                {"name": name, "leadId": leads[index % len(leads)] if leads else None,
                                 "amount": amount})
        stage = ("PROPOSAL", "NEGOTIATION", "WON")[index % 3]
        if opportunity.get("id"):
            seed.call(f"crm opportunity {name}: {stage}", "crm",
                      f"crm/opportunities/{opportunity['id']}/stage", {"stage": stage})
    for index, (related_type, note) in enumerate(catalog.CRM_FOLLOW_UPS):
        follow_up = seed.call(f"crm follow-up {index + 1}", "crm", "crm/follow-ups",
                              {"relatedType": related_type, "relatedId": leads[index % len(leads)] if leads else None,
                               "note": note, "dueDate": "2025-06-2%d" % (index % 9 + 1)})
        if follow_up.get("id") and index == 0:
            seed.call("crm follow-up: done", "crm", f"crm/follow-ups/{follow_up['id']}/done")


def _hr(seed: Seed) -> None:
    employees: list[str] = []
    for full_name, national_id, phone, hire_date, salary in catalog.EMPLOYEES:
        created = seed.call(f"employee {full_name}", "hr", "hr/employees",
                            {"fullName": full_name, "nationalId": national_id, "phone": phone,
                             "hireDate": hire_date, "baseSalary": salary})
        if created.get("id"):
            employees.append(created["id"])
    for index, employee_id in enumerate(employees):
        seed.call(f"attendance {index + 1}", "hr", "hr/attendance",
                  {"employeeId": employee_id, "date": "2025-05-12", "checkIn": "08:3%d:00" % index,
                   "checkOut": "17:0%d:00" % index})
    for index, employee_id in enumerate(employees[:4]):
        leave_type, days = catalog.LEAVES[index % len(catalog.LEAVES)]
        leave = seed.call(f"leave {index + 1}", "hr", "hr/leaves",
                          {"employeeId": employee_id, "from": "2025-06-0%d" % (index + 1),
                           "to": "2025-06-0%d" % (index + 1 + days), "type": leave_type})
        action = "approve" if index % 2 == 0 else "reject"
        if leave.get("id"):
            seed.call(f"leave {index + 1}: {action}", "hr", f"hr/leaves/{leave['id']}/{action}")
    for index, employee_id in enumerate(employees):
        seed.call(f"payslip {index + 1}", "hr", "hr/payslips",
                  {"employeeId": employee_id, "year": 2025, "month": 2,
                   "overtime": 1_500_000 + index * 250_000, "deductions": 2_100_000})


def _office(seed: Seed) -> None:
    letters: list[str] = []
    for index, (title, direction, body) in enumerate(catalog.LETTERS):
        letter = seed.call(f"letter {index + 1}", "office", "office/letters",
                           {"title": title, "body": body, "direction": direction,
                            "date": "2025-05-0%d" % (index + 1)})
        if letter.get("id"):
            letters.append(letter["id"])
            if index % 2 == 0:
                seed.call(f"letter {index + 1}: send", "office", f"office/letters/{letter['id']}/send")
    if letters:
        referral = seed.call("referral", "office", "office/referrals",
                             {"letterId": letters[0], "fromUserId": "mock-seeder",
                              "toUserId": "mock-manager", "note": "جهت بررسی و اقدام لازم"})
        if referral.get("id"):
            seed.call("referral: done", "office", f"office/referrals/{referral['id']}/done",
                      {"userId": "mock-manager"})
        workflow = seed.call("workflow definition", "office", "office/workflows",
                             {"name": catalog.WORKFLOW_DEFINITION[0],
                              "steps": catalog.WORKFLOW_DEFINITION[1]})
        instance = seed.call("workflow start", "office", "office/workflows/start",
                             {"definitionId": workflow.get("id"), "letterId": letters[0]})
        if instance.get("id"):
            seed.call("workflow advance", "office", f"office/workflows/{instance['id']}/advance")


def _support(seed: Seed) -> None:
    for index, (subject, priority, messages) in enumerate(catalog.SUPPORT_TICKETS):
        ticket = seed.call(f"ticket {subject}", "support", "support/tickets",
                           {"subject": subject, "priority": priority})
        if not ticket.get("id"):
            continue
        for body, author_type in messages:
            seed.call(f"ticket {subject}: message", "support",
                      f"support/tickets/{ticket['id']}/messages", {"body": body, "authorType": author_type})
        if index == len(catalog.SUPPORT_TICKETS) - 1:
            seed.call(f"ticket {subject}: close", "support", f"support/tickets/{ticket['id']}/close")


def _billing(seed: Seed) -> None:
    seed.call(f"subscribe {catalog.BILLING_PLAN}", "billing", "billing/subscribe",
              {"planCode": catalog.BILLING_PLAN})
    seed.call("billing invoice", "billing", "billing/invoices")


def _notifications(seed: Seed) -> None:
    for channel, recipient, subject, body in catalog.NOTIFICATIONS:
        seed.call(f"notification {channel} {recipient}", "notification", "notifications",
                  {"channel": channel, "recipient": recipient, "subject": subject, "body": body})


def seed(seed: Seed, dry_run: bool) -> None:
    products, warehouses = _inventory(seed)
    customers, suppliers = _parties(seed)
    fiscal_year_id = _accounting(seed, customers)
    _trade(seed, products, warehouses, fiscal_year_id, customers, suppliers)
    _crm(seed)
    _hr(seed)
    _office(seed)
    _support(seed)
    _billing(seed)
    _notifications(seed)
