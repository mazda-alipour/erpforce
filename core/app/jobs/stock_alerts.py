"""StockAlertJob: finds low-stock products and raises automation events."""
from app.jobs.base import BaseJob
from app.jobs.context import JobContext
from app.jobs.urls import service_url_for

LOW_STOCK_THRESHOLD = 5


class StockAlertJob(BaseJob):
    name = "stock_alerts"

    def __init__(self, context: JobContext, fire_event=None):
        super().__init__()
        self.context = context
        self.fire_event = fire_event
        self.interval_seconds = context.settings.stock_alert_interval

    async def run_once(self) -> None:
        alerts = []
        async with await self.context.client() as client:
            response = await client.get(service_url_for(self.context, "inventory") + "/api/v1/products")
            if response.status_code != 200:
                self.log.warning("products unavailable: HTTP %d", response.status_code)
                return
            products = response.json() if isinstance(response.json(), list) else response.json().get("content", [])
            for product in products[:200]:
                balance_response = await client.get(
                    service_url_for(self.context, "inventory") + f"/api/v1/stock/levels?productId={product['id']}")
                if balance_response.status_code != 200:
                    continue
                balance = balance_response.json().get("balance", 0)
                if balance < LOW_STOCK_THRESHOLD:
                    alerts.append({"sku": product["sku"], "name": product["name"], "balance": balance})
        if alerts:
            self.context.record("stock_alerts", alerts)
            if self.fire_event:
                self.fire_event("stock.low", {"alerts": alerts})
            self.log.warning("low stock for %d products", len(alerts))
        else:
            self.log.info("no low stock alerts")
