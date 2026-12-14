"""Central configuration of the core service, loaded exclusively from environment variables."""
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=None, extra="ignore")

    service_name: str = "core"
    core_port: int = 8080
    log_level: str = "INFO"
    loki_url: str | None = None

    jwt_secret: str = "change-me-jwt-secret-at-least-32-bytes-long"
    jwt_issuer: str = "erp-auth"
    jwt_algorithm: str = "HS256"

    redis_url: str = "redis://redis:6379"
    mongo_url: str = "mongodb://mongo:27017"
    mongo_db_core: str = "erp_core"

    ai_base_url: str | None = None
    ai_api_key: str | None = None
    ai_model: str | None = None
    agent_max_steps: int = 12
    agent_max_cost_usd: float = 0.50
    agent_timeout_seconds: int = 120
    agent_rate_limit_per_hour: int = 30

    auth_service_url: str = "http://localhost:8101"
    file_service_url: str = "http://localhost:8102"
    notification_service_url: str = "http://localhost:8103"
    accounting_service_url: str = "http://localhost:8104"
    inventory_service_url: str = "http://localhost:8105"
    trade_service_url: str = "http://localhost:8106"
    crm_service_url: str = "http://localhost:8107"
    hr_service_url: str = "http://localhost:8108"
    office_service_url: str = "http://localhost:8109"
    integration_service_url: str = "http://localhost:8110"
    billing_service_url: str = "http://localhost:8111"
    reporting_service_url: str = "http://localhost:8112"
    support_service_url: str = "http://localhost:8113"
    blog_service_url: str = "http://localhost:8114"

    # Comma separated "<service>:<path-prefix>" pairs that may be read without a token,
    # e.g. "blog:public" makes GET /api/v1/blog/public/** public (blog landing pages).
    public_read_routes: str = "blog:public"

    health_check_interval: int = 60
    statistics_interval: int = 300
    stock_alert_interval: int = 600
    overdue_reminder_interval: int = 1800
    cache_warm_interval: int = 900
    import_profile_sync_interval: int = 300
    rate_limit_per_minute: int = 120

    def public_route_map(self) -> dict[str, tuple[str, ...]]:
        """Parses `public_read_routes` into {service: (path prefixes)}."""
        routes: dict[str, list[str]] = {}
        for entry in self.public_read_routes.split(","):
            entry = entry.strip()
            if not entry or ":" not in entry:
                continue
            service, prefix = entry.split(":", 1)
            routes.setdefault(service.strip(), []).append(prefix.strip())
        return {service: tuple(prefixes) for service, prefixes in routes.items()}


def load_settings() -> Settings:
    return Settings()
