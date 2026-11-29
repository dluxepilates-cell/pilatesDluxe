import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { CalendarDays } from "lucide-react";
import { api } from "@/lib/api";
import { addDaysIso, cn, dayName, formatTime, todayIso } from "@/lib/format";
import { Badge, Button, Card, EmptyState, Input, PageSpinner } from "@/components/ui";
import { useAuth } from "@/features/auth/AuthContext";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { getApiErrorMessage } from "@/lib/api";
import { useToast } from "@/lib/toast";
import type { Booking, Schedule } from "@/types/api";

// CHANGE: schedule grid backed by GET /schedules?date=... with live seats left (demo had fixed slots + mock beds)
export function schedulesApi(date: string) {
  return api.get<Schedule[]>("/schedules", { params: { date } }).then((r) => r.data);
}

export function bookSlot(scheduleId: number, bookingDate: string) {
  return api.post<Booking>("/bookings", { scheduleId, bookingDate }).then((r) => r.data);
}

export function BookPage() {
  const { user } = useAuth();
  const { toast } = useToast();
  const queryClient = useQueryClient();
  // CHANGE: date navigation limited to the backend's 14-day advance-booking window
  const [date, setDate] = useState(todayIso());

  const { data: schedules, isLoading } = useQuery({
    queryKey: ["schedules", date],
    queryFn: () => schedulesApi(date),
  });

  const book = useMutation({
    mutationFn: (schedule: Schedule) => bookSlot(schedule.id, date),
    onSuccess: (booking) => {
      queryClient.invalidateQueries({ queryKey: ["schedules"] }); // CHANGE: refetch so seat counts update instantly
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      toast(`Booked ${booking.schedule.classType} on ${booking.bookingDate} - 1 session credit used.`);
    },
    onError: (error) => toast(getApiErrorMessage(error), "error"),
  });

  const handleBook = (schedule: Schedule) => {
    if (!user) {
      window.location.href = "/login"; // CHANGE: hard redirect keeps the selected date simple for guests
      return;
    }
    book.mutate(schedule);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-2xl font-bold">Class Schedule</h2>
          <p className="text-sm text-stone-500 dark:text-stone-400">
            Pick a date and reserve your reformer spot. Each booking uses 1 session credit.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <CalendarDays className="h-4 w-4 text-amber-500" />
          <Input
            type="date"
            value={date}
            min={todayIso()}
            max={addDaysIso(todayIso(), 14)}
            onChange={(e) => e.target.value && setDate(e.target.value)}
            className="w-44"
          />
        </div>
      </div>

      {isLoading ? (
        <PageSpinner />
      ) : !schedules?.length ? (
        <EmptyState
          title="No classes scheduled for this day"
          hint="The studio runs a weekly timetable - try another date."
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {schedules.map((s) => {
            const isFull = s.seatsLeft <= 0;
            return (
              <Card key={s.id} className={cn("flex flex-col justify-between p-5", isFull && "opacity-60")}>
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-semibold uppercase tracking-wider text-amber-500">
                      {dayName(s.dayOfWeek)} • {formatTime(s.startTime)}
                    </span>
                    <Badge tone={isFull ? "red" : s.seatsLeft <= 2 ? "amber" : "green"}>
                      {isFull ? "Full" : `${s.seatsLeft} left`}
                    </Badge>
                  </div>
                  <h4 className="mt-2 font-bold">{s.classType}</h4>
                  <p className="text-xs text-stone-500 dark:text-stone-400">
                    Trainer {s.trainerName} • {formatTime(s.startTime)}–{formatTime(s.endTime)}
                  </p>
                </div>
                <Button
                  className="mt-4"
                  disabled={isFull || book.isPending}
                  onClick={() => handleBook(s)}
                >
                  {isFull ? "Slot Full" : user ? "Book This Slot" : "Login to Book"}
                </Button>
              </Card>
            );
          })}
        </div>
      )}
    </div>
  );
}
