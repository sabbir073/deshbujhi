"use client";

import { useParams } from "next/navigation";
import { useState } from "react";

import { CommentsCard } from "@/components/levels/CommentsCard";
import { DetailsCard } from "@/components/levels/DetailsCard";
import { IllustrationCard } from "@/components/levels/IllustrationCard";
import { PreviewDialog } from "@/components/levels/PreviewDialog";
import { QuestionsCard } from "@/components/levels/QuestionsCard";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Button } from "@/components/ui/Button";
import { Dialog, DialogActions } from "@/components/ui/Dialog";
import { Notice } from "@/components/ui/Notice";
import { Tabs } from "@/components/ui/Tabs";
import { useLevel, usePublishLevel, useUpdateLevel } from "@/lib/api/content";
import type { Level, LevelInput } from "@/lib/api/content";
import { ApiError } from "@/lib/api/client";
import { useCan } from "@/lib/api/hooks";
import { ago } from "@/lib/format";
import { useLeaveGuard } from "@/lib/leaveGuard";
import { errorMessage } from "@/lib/messages";

type TabKey = "details" | "questions" | "comments" | "illustration";

function inputOf(level: Level): LevelInput {
  return {
    title_bn: level.title_bn,
    title_en: level.title_en,
    subtitle_bn: level.subtitle_bn,
    subtitle_en: level.subtitle_en,
    difficulty: level.difficulty,
    topic: level.topic,
  };
}

function sameInput(a: LevelInput, b: LevelInput): boolean {
  return (Object.keys(a) as (keyof LevelInput)[]).every((key) => a[key] === b[key]);
}

export default function LevelPage() {
  const levelId = Number(useParams<{ levelId: string }>().levelId);
  const level = useLevel(levelId);
  // The open tab lives here, so it stays open when a save starts the form again.
  const [tab, setTab] = useState<TabKey>("details");

  if (!Number.isInteger(levelId) || levelId <= 0) {
    return <PageError error={new ApiError(404, "level_not_found", "")} onRetry={() => level.refetch()} />;
  }
  if (level.isPending) return <PageLoading />;
  if (level.isError) return <PageError error={level.error} onRetry={() => level.refetch()} />;
  // The key starts the form again from what was saved, after every save. A change of the comments
  // is no reason to: what is typed in the form would be lost.
  return <LevelEditor key={JSON.stringify(inputOf(level.data))} level={level.data} tab={tab} onTab={setTab} />;
}

function LevelEditor({ level, tab, onTab }: { level: Level; tab: TabKey; onTab: (tab: TabKey) => void }) {
  const saved = inputOf(level);
  const [input, setInput] = useState(saved);
  const [previewing, setPreviewing] = useState(false);
  const [publishing, setPublishing] = useState(false);

  const canWrite = useCan("write_questions");
  const canPublish = useCan("publish_levels");
  const update = useUpdateLevel(level.id);
  const dirty = !sameInput(input, saved);
  const live = level.status === "live";
  useLeaveGuard(canWrite && dirty);

  return (
    <>
      <PageHeader
        title={`Level ${level.number} · ${level.title_bn}`}
        subtitle={`${live ? "Live" : "Draft"} · last edited ${ago(level.updated_at).toLowerCase()}`}
      >
        <Button variant="secondary" icon="visibility" onClick={() => setPreviewing(true)}>
          Preview in app
        </Button>
        {dirty && (
          <Button variant="secondary" icon="check" busy={update.isPending} onClick={() => update.mutate(input)}>
            Save changes
          </Button>
        )}
        {!live && canPublish && (
          <Button icon="check" disabled={dirty} onClick={() => setPublishing(true)}>
            Publish level
          </Button>
        )}
      </PageHeader>

      <Tabs
        label="Parts of the level"
        active={tab}
        onChange={onTab}
        tabs={[
          { key: "details", label: "Details" },
          { key: "questions", label: `Questions (${level.approved}/${level.min_to_publish})` },
          { key: "comments", label: `Comments (${level.comments.length})` },
          { key: "illustration", label: "Illustration" },
        ]}
      />

      {update.isError && <Notice tone="danger">{errorMessage(update.error)}</Notice>}

      {tab === "details" && (
        <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)] items-start gap-5">
          <DetailsCard level={level} value={input} onChange={setInput} readOnly={!canWrite} />
          <CommentsCard level={level} readOnly={!canWrite} />
        </div>
      )}
      {tab === "questions" && <QuestionsCard level={level} />}
      {tab === "comments" && (
        <div className="max-w-[520px]">
          <CommentsCard level={level} readOnly={!canWrite} />
        </div>
      )}
      {tab === "illustration" && <IllustrationCard topic={input.topic} />}

      {previewing && <PreviewDialog level={level} value={input} onClose={() => setPreviewing(false)} />}
      {publishing && <PublishDialog level={level} onClose={() => setPublishing(false)} />}
    </>
  );
}

function PublishDialog({ level, onClose }: { level: Level; onClose: () => void }) {
  const publish = usePublishLevel(level.id);

  return (
    <Dialog
      open
      onClose={onClose}
      title={`Publish level ${level.number}?`}
      description="Players who passed the level before it can start it at once, and they are told about it by a push. A published level cannot be taken back or hidden again."
    >
      {publish.isError && <Notice tone="danger">{errorMessage(publish.error)}</Notice>}
      <DialogActions>
        <Button variant="secondary" onClick={onClose}>
          Cancel
        </Button>
        <Button icon="check" busy={publish.isPending} onClick={() => publish.mutate(undefined, { onSuccess: onClose })}>
          Publish level
        </Button>
      </DialogActions>
    </Dialog>
  );
}
