"use client";

import { useState } from "react";

import { PageHeader } from "@/components/shell/PageHeader";
import { PageError, PageLoading } from "@/components/shell/PageState";
import { AuditLog } from "@/components/team/AuditLog";
import { InviteDialog } from "@/components/team/InviteDialog";
import { MemberDialog } from "@/components/team/MemberDialog";
import { MembersTable } from "@/components/team/MembersTable";
import { RoleMatrix } from "@/components/team/RoleMatrix";
import { Button } from "@/components/ui/Button";
import type { Member } from "@/lib/api/client";
import { useCan, useSession, useTeam } from "@/lib/api/hooks";

export default function TeamPage() {
  const team = useTeam();
  const session = useSession();
  const canManage = useCan("team_settings");
  const [inviting, setInviting] = useState(false);
  const [opened, setOpened] = useState<Member | null>(null);

  return (
    <>
      <PageHeader title="Team, roles and audit log" subtitle="Who can do what, and a record of every change">
        {canManage && (
          <Button icon="person_add" onClick={() => setInviting(true)}>
            Invite member
          </Button>
        )}
      </PageHeader>

      {team.isPending && <PageLoading />}
      {team.isError && <PageError error={team.error} onRetry={() => team.refetch()} />}
      {team.isSuccess && (
        <div className="grid grid-cols-1 xl:grid-cols-[520px_minmax(0,1fr)] gap-4">
          <MembersTable members={team.data} onOpen={canManage ? setOpened : undefined} />
          <RoleMatrix />
        </div>
      )}

      <AuditLog />

      <InviteDialog open={inviting} onClose={() => setInviting(false)} />
      {opened && (
        <MemberDialog
          key={opened.id}
          member={opened}
          isSelf={opened.id === session.data?.member.id}
          onClose={() => setOpened(null)}
        />
      )}
    </>
  );
}
