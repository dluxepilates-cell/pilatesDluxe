import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Activity, CalendarCheck2, History, Wallet } from "lucide-react";
import { api, getApiErrorMessage } from "@/lib/api";
import { formatInr, formatDate, formatTime, daysUntil } from "@/lib/format";
import { useToast } from "@/lib/toast";
import { Badge, Button, Card, EmptyState, PageSpinner } from "@/components/ui";
import { useAuth } from "@/features/auth/AuthContext";
import type { Booking, Credit, Dashboard } from "@/types/api";

// CHANGE: one dashboard call (/dashboard/me) powers credits + upcoming + history (demo had no dashboard at all)
export function dashboardApi() {
  return api.get<Dashboard>("/dashboard/me").then((r) => r.data);
}

export function cancelBooking(bookingId: number) {
  return api.post<Booking>(`/bookings/${bookingId}/cancel`).then((r) => r.data);
}

function CreditProgress({ credit }: { credit: Credit }) {
  const pct = Math.round((credit.remainingSessions / credit.totalSessions) * 100);
  const daysLeft = daysUntil(credit.expiresAt);
  const expired = credit.status === "EXPIRED" || daysLeft < 0;
  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <p className="font-semibold">{credit.planName}</p>
          <p className="text-xs text-stone-500 dark:text-stone-400">
            {credit.totalSessions} sessions • {formatInr(credit.pricePaid)} • valid till {formatDate(credit.expiresAt)}
          </p>
        </div>
        <Badge tone={expired ? "grey" : credit.status === "ACTIVE" ? "green" : "amber"}>
          {expired ? "Expired" : credit.status === "EXHAUSTED" ? "Used up" : `${daysLeft}d left`}
        </Badge>
      </div>
      <div className="mt-3 h-2 overflow-hidden rounded-full bg-stone-200 dark:bg-stone-800">
        {/* CHANGE: remaining-credit progress bar - the "track remaining credits" requirement */}
        <div
          className="h-full rounded-full bg-gradient-to-r from-amber-500 to-amber-600 transition-all"
          style={{ width: `${pct}%` }}
        />
      </div>
      <p className="mt-1.5 text-xs text-stone-500 dark:text-stone-400">
        {credit.remainingSessions} of {credit.totalSessions} sessions remaining
      </p>
    </div>
  );
}

export function DashboardPage() {
  const { user } = useAuth();
  const { toast } = useToast();
  const queryClient = useQueryClient();

  const { data, isLoading } = useQuery({ queryKey: ["dashboard"], queryFn: dashboardApi });

  const cancel = useMutation({
    mutationFn: cancelBooking,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      queryClient.invalidateQueries({ queryKey: ["schedules"] });
      toast("Booking cancelled - the session credit is back on your account.");
    },
    onError: (error) => toast(getApiErrorMessage(error), "error"),
  });

  if (isLoading) return <PageSpinner />;
  if (!data) return <EmptyState title="Could not load your dashboard" />;

  const usable = data.credits.filter((c) => c.status === "ACTIVE" && daysUntil(c.expiresAt) >= 0);

  return (
    <div className="space-y-8">
      <section className="rounded-2xl border border-amber-500/40 bg-amber-500/10 p-6 sm:p-8">
        <h2 className="text-2xl font-bold">Welcome back, {user?.name}</h2>
        <p className="mt-1 text-sm text-stone-600 dark:text-stone-300">
          {usable.length
            ? `You have ${data.stats.sessionsRemaining} sessions ready to book.`
            : "You have no active credits - buy a plan to start booking."}
        </p>
        <div className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-3">
          {/* CHANGE: KPI cards now render real server data instead of the demo's mock member stats */}
          <Card className="p-4">
            <p className="text-xs uppercase tracking-wider text-stone-400">
              <Wallet className="mr-1 inline h-3.5 w-3.5" /> Sessions Left
            </p>
            <p className="mt-1 text-3xl font-bold">{data.stats.sessionsRemaining}</p>
          </Card>
          <Card className="p-4">
            <p className="text-xs uppercase tracking-wider text-stone-400">
              <CalendarCheck2 className="mr-1 inline h-3.5 w-3.5" /> Upcoming
            </p>
            <p className="mt-1 text-3xl font-bold">{data.stats.upcomingCount}</p>
          </Card>
          <Card className="p-4">
            <p className="text-xs uppercase tracking-wider text-stone-400">
              <Activity className="mr-1 inline h-3.5 w-3.5" /> Sessions Used
            </p>
            <p className="mt-1 text-3xl font-bold">{data.stats.sessionsUsed}</p>
          </Card>
        </div>
      </section>

      <section>
        <h3 className="mb-4 text-lg font-bold">My Plans &amp; Credits</h3>
        {!data.credits.length ? (
          <EmptyState title="No plans purchased yet" hint="Browse studio memberships to activate your first plan." />
        ) : (
          <div className="space-y-4">
            {data.credits.map((c) => (
              <Card key={c.id} className="p-5">
                <CreditProgress credit={c} />
              </Card>
            ))}
          </div>
        )}
      </section>

      <section>
        <h3 className="mb-4 flex items-center gap-2 text-lg font-bold">
          <CalendarCheck2 className="h-5 w-5 text-amber-500" /> Upcoming Bookings
        </h3>
        {!data.upcomingBookings.length ? (
          <EmptyState title="Nothing booked yet" hint="Head to the Book page to reserve your next class." />
        ) : (
          <div className="space-y-3">
            {data.upcomingBookings.map((b) => (
              <Card key={b.id} className="flex items-center justify-between p-4">
                <div>
                  <p className="font-semibold">
                    {b.schedule.classType} <span className="text-stone-400">•</span> {b.schedule.trainerName}
                  </p>
                  <p className="text-xs text-stone-500 dark:text-stone-400">
                    {/* CHANGE: formatDate already renders the weekday - no duplicate dayName prefix */}
                    {formatDate(b.bookingDate)} • {formatTime(b.schedule.startTime)}–
                    {formatTime(b.schedule.endTime)}
                  </p>
                </div>
                <Button
                  variant="danger"
                  onClick={() => cancel.mutate(b.id)}
                  disabled={cancel.isPending}
                >
                  Cancel
                </Button>
              </Card>
            ))}
          </div>
        )}
      </section>

      <section>
        <h3 className="mb-4 flex items-center gap-2 text-lg font-bold">
          <History className="h-5 w-5 text-amber-500" /> Booking History
        </h3>
        {!data.history.length ? (
          <EmptyState title="No past bookings yet" />
        ) : (
          <Card className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr className="border-b border-stone-200 text-xs uppercase text-stone-400 dark:border-stone-800">
                  <th className="px-4 py-3">Class</th>
                  <th className="px-4 py-3">Trainer</th>
                  <th className="px-4 py-3">Date</th>
                  <th className="px-4 py-3">Time</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody>
                {data.history.map((b) => (
                  <tr key={b.id} className="border-b border-stone-100 last:border-0 dark:border-stone-800/60">
                    <td className="px-4 py-3 font-medium">{b.schedule.classType}</td>
                    <td className="px-4 py-3 text-stone-500 dark:text-stone-400">{b.schedule.trainerName}</td>
                    <td className="px-4 py-3">{formatDate(b.bookingDate)}</td>
                    <td className="px-4 py-3">{formatTime(b.schedule.startTime)}</td>
                    <td className="px-4 py-3">
                      <Badge tone={b.status === "CANCELLED" ? "red" : "green"}>
                        {b.status === "CANCELLED" ? "Cancelled" : "Completed"}
                      </Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </Card>
        )}
      </section>
    </div>
  );
}
