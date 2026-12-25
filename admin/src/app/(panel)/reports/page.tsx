"use client";

import { useState } from "react";

import { ReportedPlayers } from "@/components/reports/ReportedPlayers";
import { ReportedQuestions } from "@/components/reports/ReportedQuestions";
import { PageHeader } from "@/components/shell/PageHeader";
import { Tabs } from "@/components/ui/Tabs";
import { useReportedPlayers } from "@/lib/api/players";

type About = "questions" | "players";

export default function ReportsPage() {
  const [about, setAbout] = useState<About>("questions");
  const players = useReportedPlayers();
  const waiting = players.data?.length ?? 0;

  return (
    <>
      <PageHeader title="Reports" subtitle="What players reported: questions with a mistake, and other players" />
      <Tabs
        label="What was reported"
        tabs={[
          { key: "questions", label: "Questions" },
          { key: "players", label: waiting > 0 ? `Players (${waiting})` : "Players" },
        ]}
        active={about}
        onChange={setAbout}
      />
      {about === "questions" ? <ReportedQuestions /> : <ReportedPlayers />}
    </>
  );
}
