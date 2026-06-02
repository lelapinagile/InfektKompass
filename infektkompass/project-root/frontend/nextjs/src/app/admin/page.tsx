import Link from "next/link";
import AdminNav from "@/app/_components/AdminNav";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.dashboard.module.css";

export default function AdminDashboard() {
  const sections = [
    {
      title: "Data Management",
      description: "Manage core system configurations and restrictions.",
      links: [
        { href: "/admin/systems", label: "Systems" },
        { href: "/admin/routes", label: "Routes" },
        { href: "/admin/category_restrictors", label: "Category Restrictors" },
        { href: "/admin/report-templates", label: "Report Templates" },
      ],
    },
    {
      title: "Org & Access Management",
      description: "Manage users, roles, and organizational structure.",
      links: [
        { href: "/admin/users", label: "User Management" },
        { href: "/admin/departments", label: "Departments" },
        { href: "/admin/roles", label: "Roles Assignment" },
        { href: "/admin/role_definitions", label: "Role Definitions" },
      ],
    },
    {
      title: "Backup & Maintenance",
      description: "Database backups and audit log housekeeping.",
      links: [
        { href: "/admin/backup", label: "Backup" },
        { href: "/admin/audit", label: "Audit Logs" },
      ],
    },
  ];

  return (
    <div className={shared.body}>
      <header>
        <h1>Administration Dashboard</h1>
      </header>
      
      <AdminNav />

      <div className={styles.dashboardGrid}>
        {sections.map((section) => (
          <div key={section.title} className={shared.card}>
            <div className={styles.cardContent}>
              <h2 className={styles.sectionTitle}>{section.title}</h2>
              <p className={styles.sectionDescription}>
                {section.description}
              </p>
              
              <div className={styles.linkGrid}>
                {section.links.map((link) => (
                  <Link key={link.href} href={link.href} className={styles.dashboardLink}>
                    <span>{link.label}</span>
                    <span className={styles.arrow}>&rarr;</span>
                  </Link>
                ))}
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}