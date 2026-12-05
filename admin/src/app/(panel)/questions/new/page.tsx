"use client";

import { useSearchParams } from "next/navigation";
import { Suspense } from "react";

import { QuestionEditor } from "@/components/questions/QuestionEditor";
import { PageLoading } from "@/components/shell/PageState";

function NewQuestion() {
  // "New question" on a level's page starts the question in that level.
  // "Write a question" on a special day starts it in the quiz of that day.
  const params = useSearchParams();
  const level = Number(params.get("level"));
  const event = params.get("event");
  const place = event ? { level_number: 0, event_key: event } : { level_number: Number.isInteger(level) && level > 0 ? level : 1 };
  return <QuestionEditor question={null} place={place} />;
}

export default function NewQuestionPage() {
  return (
    <Suspense fallback={<PageLoading />}>
      <NewQuestion />
    </Suspense>
  );
}
