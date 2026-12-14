// Icons: a small inline stroke-icon set so the UI needs no icon dependency.
// Every icon inherits `currentColor` and sizes to the container (1em-ish via CSS).
import type { SVGProps } from "react";

type IconProps = SVGProps<SVGSVGElement>;

function Base({ children, ...props }: IconProps & { children: React.ReactNode }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.9}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
      {...props}
    >
      {children}
    </svg>
  );
}

export const IconHome = (p: IconProps) => (
  <Base {...p}><path d="M3 10.5 12 3l9 7.5" /><path d="M5.5 9.5V20h13V9.5" /><path d="M9.5 20v-5.5h5V20" /></Base>
);
export const IconLedger = (p: IconProps) => (
  <Base {...p}><rect x="4" y="3" width="16" height="18" rx="2.5" /><path d="M8 8h8M8 12h8M8 16h5" /></Base>
);
export const IconBox = (p: IconProps) => (
  <Base {...p}><path d="M12 3 20 7v10l-8 4-8-4V7l8-4Z" /><path d="M4 7l8 4 8-4" /><path d="M12 11v10" /></Base>
);
export const IconCart = (p: IconProps) => (
  <Base {...p}><path d="M3 4h2.2l2.3 11.2a2 2 0 0 0 2 1.6h8.2a2 2 0 0 0 2-1.55L21 7H6" /><circle cx="10" cy="20" r="1.3" /><circle cx="18" cy="20" r="1.3" /></Base>
);
export const IconUsers = (p: IconProps) => (
  <Base {...p}><circle cx="9" cy="8" r="3.2" /><path d="M3.5 20a5.5 5.5 0 0 1 11 0" /><path d="M16 5.5a3.2 3.2 0 0 1 0 6.2" /><path d="M17 14.6a5.5 5.5 0 0 1 3.5 5.1" /></Base>
);
export const IconOrg = (p: IconProps) => (
  <Base {...p}><rect x="8" y="3" width="8" height="5" rx="1.6" /><rect x="2.5" y="16" width="7" height="5" rx="1.6" /><rect x="14.5" y="16" width="7" height="5" rx="1.6" /><path d="M12 8v4M6 16v-4h12v4" /></Base>
);
export const IconDownload = (p: IconProps) => (
  <Base {...p}><path d="M12 3v12" /><path d="m7.5 10.5 4.5 4.5 4.5-4.5" /><path d="M4 20h16" /></Base>
);
export const IconBot = (p: IconProps) => (
  <Base {...p}><rect x="4" y="7" width="16" height="12" rx="3" /><path d="M12 3v4" /><circle cx="9" cy="13" r="1.2" /><circle cx="15" cy="13" r="1.2" /><path d="M9.5 16.5h5" /></Base>
);
export const IconShare = (p: IconProps) => (
  <Base {...p}><circle cx="6" cy="12" r="2.6" /><circle cx="18" cy="6" r="2.6" /><circle cx="18" cy="18" r="2.6" /><path d="M8.3 10.8 15.7 7M8.3 13.2l7.4 3.8" /></Base>
);
export const IconPulse = (p: IconProps) => (
  <Base {...p}><path d="M3 12h4l2.5-6 4 12L16 12h5" /></Base>
);
export const IconHeadset = (p: IconProps) => (
  <Base {...p}><path d="M4 13v-1a8 8 0 0 1 16 0v1" /><rect x="2.5" y="13" width="4.5" height="7" rx="2" /><rect x="17" y="13" width="4.5" height="7" rx="2" /><path d="M20 20a3 3 0 0 1-3 3h-3" /></Base>
);
export const IconCard = (p: IconProps) => (
  <Base {...p}><rect x="2.5" y="5" width="19" height="14" rx="3" /><path d="M2.5 10h19" /><path d="M6.5 15h3" /></Base>
);
export const IconPen = (p: IconProps) => (
  <Base {...p}><path d="M4 20h4l10-10-4-4L4 16v4Z" /><path d="m14.5 5.5 4 4" /></Base>
);
export const IconNews = (p: IconProps) => (
  <Base {...p}><rect x="3" y="4.5" width="18" height="15" rx="2.5" /><path d="M7 9h6M7 13h10M7 16h7" /></Base>
);
export const IconWarehouse = (p: IconProps) => (
  <Base {...p}><path d="M3 20V9.5L12 5l9 4.5V20" /><path d="M3 20h18" /><path d="M8 20v-6h8v6" /></Base>
);
export const IconReceipt = (p: IconProps) => (
  <Base {...p}><path d="M6 3h12v18l-3-2-3 2-3-2-3 2V3Z" /><path d="M9.5 8h5M9.5 12h5" /></Base>
);
export const IconChart = (p: IconProps) => (
  <Base {...p}><path d="M4 20V4" /><path d="M4 20h16" /><path d="m7.5 15 3.5-4 3 2.5L20 7" /></Base>
);
export const IconSun = (p: IconProps) => (
  <Base {...p}><circle cx="12" cy="12" r="4.2" /><path d="M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.2 5.2l1.4 1.4M17.4 17.4l1.4 1.4M18.8 5.2l-1.4 1.4M6.6 17.4l-1.4 1.4" /></Base>
);
export const IconMoon = (p: IconProps) => (
  <Base {...p}><path d="M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5Z" /></Base>
);
export const IconMenu = (p: IconProps) => (
  <Base {...p}><path d="M4 7h16M4 12h16M4 17h16" /></Base>
);
export const IconClose = (p: IconProps) => (
  <Base {...p}><path d="m6 6 12 12M18 6 6 18" /></Base>
);
export const IconArrowLeft = (p: IconProps) => (
  <Base {...p}><path d="M19 12H5" /><path d="m11 6-6 6 6 6" /></Base>
);
export const IconChevronLeft = (p: IconProps) => (
  <Base {...p}><path d="m14 6-6 6 6 6" /></Base>
);
export const IconChevronRight = (p: IconProps) => (
  <Base {...p}><path d="m10 6 6 6-6 6" /></Base>
);
export const IconMail = (p: IconProps) => (
  <Base {...p}><rect x="3" y="5" width="18" height="14" rx="2.5" /><path d="m4 7.5 8 5.5 8-5.5" /></Base>
);
