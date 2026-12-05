import { Avatar } from "@/components/ui/Avatar";
import { Icon } from "@/components/ui/Icon";
import { Table, Td, Th } from "@/components/ui/Table";
import type { Member } from "@/lib/api/client";

import { RoleBadge, roleTones } from "./RoleBadge";

type Props = {
  members: Member[];
  /** Called when a member is chosen. Left out for people who may not change the team. */
  onOpen?: (member: Member) => void;
};

/** What a member does, or that the invitation is still waiting. */
function memberNote(member: Member): string {
  if (!member.joined) return "Invited, has not signed in yet";
  return member.note || member.email;
}

export function MembersTable({ members, onOpen }: Props) {
  return (
    <Table className="self-start">
      <thead>
        <tr>
          <Th>Member</Th>
          <Th className="w-[132px]">Role</Th>
          <Th className="w-[86px]">2-step</Th>
        </tr>
      </thead>
      <tbody>
        {members.map((member) => (
          <tr key={member.id} className={onOpen && "hover:bg-canvas"}>
            <Td className="py-[12.5px]">
              <div className="flex items-center gap-2.5">
                <Avatar name={member.name} tone={roleTones[member.role]} />
                <div className="min-w-0">
                  {onOpen ? (
                    <button
                      type="button"
                      onClick={() => onOpen(member)}
                      className="block text-left text-sm leading-5 font-semibold text-ink hover:text-brand"
                    >
                      {member.name}
                    </button>
                  ) : (
                    <p className="text-sm leading-5 font-semibold text-ink">{member.name}</p>
                  )}
                  <p className="truncate text-xs leading-[17px] text-ink-3">{memberNote(member)}</p>
                </div>
              </div>
            </Td>
            <Td>
              <RoleBadge role={member.role} />
            </Td>
            <Td>
              {member.two_step ? (
                <span title="Two-step verification is on" className="text-success">
                  <Icon name="check_circle_f" />
                  <span className="sr-only">On</span>
                </span>
              ) : (
                <span title="Two-step verification is not set up yet" className="text-gold-strong">
                  <Icon name="error" />
                  <span className="sr-only">Not set up</span>
                </span>
              )}
            </Td>
          </tr>
        ))}
      </tbody>
    </Table>
  );
}
