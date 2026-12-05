import { Card, CardTitle } from "@/components/ui/Card";
import { Icon } from "@/components/ui/Icon";
import { Table, Td, Th } from "@/components/ui/Table";
import { permissionRows, roleLabels, rolePermissions, roles } from "@/lib/roles";

/** Which role may do what, as a table of ticks. */
export function RoleMatrix() {
  return (
    <Card className="flex flex-col gap-3.5 self-start">
      <CardTitle>What each role can do</CardTitle>
      <Table className="rounded-xl">
        <thead>
          <tr>
            <Th>Permission</Th>
            {roles.map((role) => (
              <Th key={role} className="w-[14.5%]">
                {roleLabels[role]}
              </Th>
            ))}
          </tr>
        </thead>
        <tbody>
          {permissionRows.map((row) => (
            <tr key={row.permission}>
              <Td className="py-[11px] font-semibold text-ink">{row.label}</Td>
              {roles.map((role) => {
                const allowed = rolePermissions[role].includes(row.permission);
                return (
                  <Td key={role} className="py-[11px]">
                    {allowed ? <Icon name="check" className="align-middle text-ink" /> : <span aria-hidden>—</span>}
                    <span className="sr-only">{allowed ? "Yes" : "No"}</span>
                  </Td>
                );
              })}
            </tr>
          ))}
        </tbody>
      </Table>
    </Card>
  );
}
