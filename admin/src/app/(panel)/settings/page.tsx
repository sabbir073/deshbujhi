"use client";

import { useState } from "react";

import { SaveDialog } from "@/components/settings/SaveDialog";
import { SettingsForm } from "@/components/settings/SettingsForm";
import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import type { AppSettings } from "@/lib/api/client";
import { useCan, useSaveSettings, useSettings } from "@/lib/api/hooks";
import { useLeaveGuard } from "@/lib/leaveGuard";
import { checkSetting } from "@/lib/messages";
import { invalidSetting, saveWarnings } from "@/lib/settings";

export default function SettingsPage() {
  const settings = useSettings();
  const save = useSaveSettings();
  const canChange = useCan("team_settings");

  // What the member has typed. Null while nothing differs from the saved settings.
  const [draft, setDraft] = useState<AppSettings | null>(null);
  const [asking, setAsking] = useState(false);
  const [justSaved, setJustSaved] = useState(false);
  const changed = draft !== null && JSON.stringify(draft) !== JSON.stringify(settings.data);
  useLeaveGuard(changed);

  if (settings.isPending) return <PageLoading />;
  if (settings.isError) return <PageError error={settings.error} onRetry={() => settings.refetch()} />;

  const saved = settings.data;
  const shown = draft ?? saved;

  const problem = changed ? invalidSetting(shown) : undefined;

  function edit(next: AppSettings) {
    setDraft(next);
    setJustSaved(false);
  }

  function closeDialog() {
    setAsking(false);
    save.reset();
  }

  function saveWith(reason: string) {
    save.mutate(
      { ...shown, reason },
      {
        onSuccess: () => {
          setDraft(null);
          setJustSaved(true);
          closeDialog();
        },
      },
    );
  }

  return (
    <>
      <PageHeader title="App settings" subtitle="Changes reach players within a few minutes">
        {changed && (
          <Button variant="secondary" onClick={() => setDraft(null)}>
            Discard
          </Button>
        )}
        {canChange && (
          <Button icon="check" disabled={!changed || problem !== undefined} onClick={() => setAsking(true)}>
            Save changes
          </Button>
        )}
      </PageHeader>

      {!canChange && <Notice tone="info">Only owners can change app settings. You can look at them here.</Notice>}
      {justSaved && <Notice tone="success">Saved. The change is in the audit log.</Notice>}

      {problem && <Notice tone="danger">{checkSetting(problem)}</Notice>}

      <SettingsForm value={shown} onChange={edit} readOnly={!canChange} />

      {asking && (
        <SaveDialog
          onClose={closeDialog}
          onSave={saveWith}
          saving={save.isPending}
          error={save.error}
          warnings={saveWarnings(saved, shown)}
        />
      )}
    </>
  );
}
