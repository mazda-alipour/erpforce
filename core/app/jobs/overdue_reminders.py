"""OverdueReminderJob: reminds about unpaid invoices and un-settled due cheques."""
import datetime

from app.jobs.base import BaseJob
from app.jobs.context import JobContext
from app.jobs.urls import service_url_for


class OverdueReminderJob(BaseJob):
    name = "overdue_reminders"

    def __init__(self, context: JobContext, fire_event=None):
        super().__init__()
        self.context = context
        self.fire_event = fire_event
        self.interval_seconds = context.settings.overdue_reminder_interval

    async def run_once(self) -> None:
        overdue_invoices = []
        async with await self.context.client() as client:
            response = await client.get(service_url_for(self.context, "accounting") + "/api/v1/accounting/invoices")
            if response.status_code == 200:
                invoices = response.json() if isinstance(response.json(), list) else []
                cutoff = (datetime.date.today() - datetime.timedelta(days=30)).isoformat()
                for invoice in invoices:
                    if invoice.get("status") in ("ISSUED", "PARTIAL") and invoice.get("date", "") < cutoff:
                        overdue_invoices.append({"number": invoice.get("number"),
                                                 "party": invoice.get("partyName"),
                                                 "total": invoice.get("total")})
        if overdue_invoices:
            self.context.record("overdue_invoices", overdue_invoices)
            if self.fire_event:
                self.fire_event("invoice.overdue", {"invoices": overdue_invoices})
            self.log.warning("%d overdue invoices", len(overdue_invoices))
        else:
            self.log.info("no overdue invoices")
