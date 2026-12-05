import { notFound } from "next/navigation";

import { PageHeader } from "@/components/shell/PageHeader";
import { navItems } from "@/components/shell/nav";
import { Card } from "@/components/ui/Card";

/** Stands in for the pages of the side bar that are still being built. */
export default async function SectionPage({ params }: { params: Promise<{ section: string[] }> }) {
  const { section } = await params;
  const item = navItems.find((nav) => nav.href === `/${section.join("/")}`);
  if (!item) notFound();

  return (
    <>
      <PageHeader title={item.label} />
      <Card className="text-sm text-ink-2">This page is being built.</Card>
    </>
  );
}
