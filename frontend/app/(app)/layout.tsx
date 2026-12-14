// (app): the signed-in product surface — dashboard, modules, billing, support.
// Its own layout keeps the application chrome off the public blog.
import Topbar from "@/components/Topbar";

export default function AppLayout({ children }: { children: React.ReactNode }) {
  return (
    <>
      <a className="skip-link" href="#content">رفت‌ن به محتوا</a>
      <Topbar />
      <main id="content" className="container sg-main">{children}</main>
      <footer className="site">سامانه یکپارچه مدیریت کسب‌وکار ایرانی — ERPForce</footer>
    </>
  );
}
