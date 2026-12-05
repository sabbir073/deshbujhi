"use client";

import { useParams } from "next/navigation";

import { QuestionEditor } from "@/components/questions/QuestionEditor";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { useQuestion } from "@/lib/api/questions";

export default function QuestionPage() {
  const { questionId } = useParams<{ questionId: string }>();
  const question = useQuestion(questionId);

  if (question.isPending) return <PageLoading />;
  if (question.isError) return <PageError error={question.error} onRetry={() => question.refetch()} />;
  // The key starts the form again from what was saved, after every save and every step.
  const { id, version, status } = question.data;
  return <QuestionEditor key={`${id}:${version}:${status}`} question={question.data} />;
}
