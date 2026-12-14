// Brand: the ERPForce mark + wordmark, shared by the app topbar and the blog bar.
import Link from "next/link";

export default function Brand({ href = "/", name = "ERPForce" }: { href?: string; name?: string }) {
  return (
    <Link href={href} className="brand" aria-label={name}>
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src="/erpforce-icon.png" alt="" width={34} height={34} />
      <span className="brand-name">
        ERP<b>Force</b>
      </span>
    </Link>
  );
}
