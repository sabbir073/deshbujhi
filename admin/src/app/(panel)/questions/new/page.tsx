"use client";

import { useSearchParams } from "next/navigation";
import { Suspense } from "react";

import { QuestionEditor } from "@/components/questions/QuestionEditor";
import { PageLoading } from "@/components/shell/PageState";

function NewQuestion() {
  // "New question" on a level's page starts the question in that level.
  const level = Number(useSearchParams().get("level"));
  return <QuestionEditor question={null} levelNumber={Number.isInteger(level) && level > 0 ? level : 1} />;
}

export default function NewQuestionPage() {
  return (
    <Suspense fallback={<PageLoading />}>
      <NewQuestion />
    </Suspense>
  );
}
