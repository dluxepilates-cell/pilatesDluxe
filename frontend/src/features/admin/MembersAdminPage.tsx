import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { CalendarCheck2, Search, Users } from "lucide-react";
import { api, getApiErrorMessage } from "@/lib/api";
import { daysUntil, formatDate, formatTime } from "@/lib/format";
import { Badge, Card, EmptyState, Input, Modal, PageSpinner, Spinner } from "@/components/ui";
import type { AdminMember, AdminMemberDetail } from "@/types/api";

// CHANGE: staff console for customer info + bookings (rebuilds the demo's Member Roster on live DB data)
function membersApi(q: string) {
  return api
    .get<AdminMember[]>("/admin/members", { params: q ? { q } : undefined })
    .then((r) => r.data);
}

function memberDetailApi(id: number) {
  return api.get<AdminMemberDetail>(`/admin/members/${id}`).then((r) => r.data);
}

function statusBadge(status: AdminMember["status"]) {
  if (status === "ACTIVE") return <Badge tone="green">Active</Badge>;
  if (status === "EXPIRING_SOON") return <Badge tone="amber">Expiring soon</Badge>;
  return <Badge tone="grey">No active plan</Badge>;
}

export function MembersAdminPage() {
  const [search, setSearch] = useState("");
  const [selectedId, setSelectedId] = useState<number | null>(null);

  const { data: members, isLoading, error } = useQuery({
    queryKey: ["admin", "members", search],
    queryFn: () => membersApi(search.trim()),
  });

  const detail = useQuery({
    queryKey: ["admin", "members", "detail", selectedId],
    queryFn: () => memberDetailApi(selectedId!),
    enabled: selectedId !== null,
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <span className="text-xs font-semibold uppercase tracking-widest text-amber-500">Admin Control Center</span>
          <h2 className="flex items-center gap-2 text-2xl font-bold">
            <Users className="h-5 w-5 text-amber-500" /> Member Roster
          </h2>
          <p className="text-sm text-stone-500 dark:text-stone-400">
            Customer info, plan status, expiry alerts and their bookings - click a row for details.
          </p>
        </div>
        <div className="relative w-full sm:w-72">
          <Search className="absolute left-3 top-3 h-4 w-4 text-stone-400" />
          <Input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search name, email or phone..."
            className="pl-9"
          />
        </div>
      </div>

      {error && <p className="text-sm text-red-500">{getApiErrorMessage(error)}</p>}

      {isLoading ? (
        <PageSpinner />
      ) : !members?.length ? (
        <EmptyState
          title={search ? `No members match "${search}"` : "No members have registered yet"}
          hint={search ? "Try a different search term." : "Members appear here as soon as they sign up."}
        />
      ) : (
        <Card className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-stone-200 text-xs uppercase text-stone-400 dark:border-stone-800">
                <th className="px-4 py-3">Member</th>
                <th className="px-4 py-3">Contact</th>
                <th className="px-4 py-3">Active Plan</th>
                <th className="px-4 py-3">Sessions Left</th>
                <th className="px-4 py-3">Expiry</th>
                <th className="px-4 py-3">Upcoming</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody>
              {members.map((m) => (
                <tr
                  key={m.id}
                  // CHANGE: row click opens the drill-down with credits + bookings
                  onClick={() => setSelectedId(m.id)}
                  className="cursor-pointer border-b border-stone-100 transition last:border-0 hover:bg-stone-50 dark:border-stone-800/60 dark:hover:bg-stone-800/50"
                >
                  <td className="px-4 py-3 font-medium">{m.name}</td>
                  <td className="px-4 py-3 text-xs text-stone-500 dark:text-stone-400">
                    {m.email}
                    {m.phone && <span className="block">{m.phone}</span>}
                  </td>
                  <td className="px-4 py-3">{m.planName ?? "-"}</td>
                  <td className="px-4 py-3 font-semibold">{m.remainingSessions}</td>
                  <td className="px-4 py-3">
                    {m.expiresAt ? (
                      <span className={daysUntil(m.expiresAt) <= 7 ? "font-medium text-amber-600 dark:text-amber-400" : ""}>
                        {formatDate(m.expiresAt)}
                      </span>
                    ) : (
                      "-"
                    )}
                  </td>
                  <td className="px-4 py-3">{m.upcomingCount}</td>
                  <td className="px-4 py-3">{statusBadge(m.status)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      <Modal
        open={selectedId !== null}
        title={detail.data ? `${detail.data.name} - Details` : "Member details"}
        onClose={() => setSelectedId(null)}
      >
        {detail.isLoading || !detail.data ? (
          <div className="flex justify-center py-6">
            <Spinner />
          </div>
        ) : (
          <div className="space-y-5 text-sm">
            <div className="rounded-xl bg-stone-50 p-4 dark:bg-stone-950">
              <p className="font-medium">{detail.data.email}</p>
              {detail.data.phone && <p className="text-xs text-stone-500 dark:text-stone-400">{detail.data.phone}</p>}
              <p className="mt-1 text-xs text-stone-500 dark:text-stone-400">
                Member since {formatDate(detail.data.joinedAt.slice(0, 10))}
              </p>
            </div>

            <div>
              <h4 className="mb-2 font-semibold">Plans &amp; Credits</h4>
              {!detail.data.credits.length ? (
                <p className="text-xs text-stone-500 dark:text-stone-400">No plans purchased yet.</p>
              ) : (
                <div className="space-y-2">
                  {detail.data.credits.map((c) => (
                    <div
                      key={c.id}
                      className="flex items-center justify-between rounded-lg border border-stone-200 px-3 py-2 dark:border-stone-700"
                    >
                      <div>
                        <p className="font-medium">{c.planName}</p>
                        <p className="text-xs text-stone-500 dark:text-stone-400">
                          {c.remainingSessions}/{c.totalSessions} left • valid till {formatDate(c.expiresAt)}
                        </p>
                      </div>
                      <Badge tone={c.status === "ACTIVE" ? "green" : c.status === "EXHAUSTED" ? "amber" : "grey"}>
                        {c.status}
                      </Badge>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div>
              <h4 className="mb-2 flex items-center gap-1.5 font-semibold">
                <CalendarCheck2 className="h-4 w-4 text-amber-500" /> Upcoming bookings
              </h4>
              {!detail.data.upcomingBookings.length ? (
                <p className="text-xs text-stone-500 dark:text-stone-400">No upcoming bookings.</p>
              ) : (
                <ul className="space-y-1.5">
                  {detail.data.upcomingBookings.map((b) => (
                    <li key={b.id} className="rounded-lg bg-stone-50 px-3 py-2 dark:bg-stone-950">
                      <span className="font-medium">{b.schedule.classType}</span> with {b.schedule.trainerName}
                      <span className="block text-xs text-stone-500 dark:text-stone-400">
                        {formatDate(b.bookingDate)} • {formatTime(b.schedule.startTime)}–{formatTime(b.schedule.endTime)}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            <div>
              <h4 className="mb-2 font-semibold">Booking history</h4>
              {!detail.data.history.length ? (
                <p className="text-xs text-stone-500 dark:text-stone-400">No past bookings yet.</p>
              ) : (
                <ul className="space-y-1.5">
                  {detail.data.history.map((b) => (
                    <li key={b.id} className="flex items-center justify-between rounded-lg px-3 py-2">
                      <span>
                        {b.schedule.classType} • {formatDate(b.bookingDate)}
                      </span>
                      <Badge tone={b.status === "CANCELLED" ? "red" : "green"}>
                        {b.status === "CANCELLED" ? "Cancelled" : "Completed"}
                      </Badge>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
