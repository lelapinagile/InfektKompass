"use client";
import Link from "next/link";
import { usePathname } from "next/navigation";
import shared from "@/styles/admin.shared.module.css";

export default function AdminNav() {
  const pathname = usePathname();

  const groups = [
    {
      title: "Overview",
      links: [
        { href: "/admin", label: "Dashboard" },
      ],
    },
    {
      title: "Data Management",
      links: [
        { href: "/admin/systems", label: "Systems" },
        { href: "/admin/routes", label: "Routes" },
        { href: "/admin/category_restrictors", label: "Restrictors" },
      ],
    },
    {
      title: "Org & Access Management",
      links: [
        { href: "/admin/users", label: "Users" },
        { href: "/admin/departments", label: "Departments" },
        { href: "/admin/roles", label: "Roles" },
        { href: "/admin/role_definitions", label: "Role Definitions" },
      ],
    },
    {
      title: "Reports",
      links: [
        { href: "/admin/report-templates", label: "Report Templates" },
      ],
    },
    {
      title: "Audit & Monitoring",
      links: [
        { href: "/admin/audit", label: "Audit Trail" },
        { href: "/admin/backup", label: "Backup" },
      ],
    },
  ];

  return (
    <nav className={shared.navContainer}>
      {groups.map((group) => (
        <div key={group.title} className={shared.navGroup}>
          <span className={shared.navGroupTitle}>
            {group.title}
          </span>
          <div className={shared.navLinksWrapper}>
            {group.links.map((link) => {
              // Prevent "Dashboard" (/admin) from being active on all sub-routes
              const isActive = link.href === "/admin" 
                ? pathname === link.href 
                : pathname.startsWith(link.href);

              return (
                <Link
                  key={link.href}
                  href={link.href}
                  className={`${shared.navLink} ${
                    isActive ? shared.navLinkActive : ""
                  }`}
                >
                  {link.label}
                </Link>
              );
            })}
          </div>
        </div>
      ))}
    </nav>
  );
}