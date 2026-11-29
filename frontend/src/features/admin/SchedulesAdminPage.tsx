import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { CalendarDays, Pencil, Plus, Trash2 } from "lucide-react";
import { api, getApiErrorMessage } from "@/lib/api";
import { dayName, formatTime } from "@/lib/format";
import { useToast } from "@/lib/toast";
import { Badge, Button, Card, Field, Input, Modal, PageSpinner, Select } from "@/components/ui";
import { scheduleFormSchema, type ScheduleFormValues } from "./schemas";
import type { Schedule } from "@/types/api";

// CHANGE: admin CRUD for the weekly timetable - class type, trainer, day/time and capacity all DB-driven
function adminSchedulesApi() {
  return api.get<Schedule[]>("/admin/schedules").then((r) => r.data);
}

function createSchedule(payload: ScheduleFormValues) {
  return api.post<Schedule>("/admin/schedules", payload).then((r) => r.data);
}

function updateSchedule(id: number, payload: ScheduleFormValues) {
  return api.put<Schedule>(`/admin/schedules/${id}`, payload).then((r) => r.data);
}

function deleteSchedule(id: number) {
  return api.delete<void>(`/admin/schedules/${id}`).then((r) => r.data);
}

const emptySchedule: ScheduleFormValues = {
  classType: "",
  trainerName: "",
  dayOfWeek: 1,
  startTime: "07:00",
  durationMinutes: 60,
  capacity: 5,
  active: true,
};

export function SchedulesAdminPage() {
  const { toast } = useToast();
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState<Schedule | "new" | null>(null);
  const [confirmDelete, setConfirmDelete] = useState<Schedule | null>(null);

  const { data: schedules, isLoading } = useQuery({ queryKey: ["admin", "schedules"], queryFn: adminSchedulesApi });

  const form = useForm<ScheduleFormValues>({
    resolver: zodResolver(scheduleFormSchema),
    defaultValues: emptySchedule,
  });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ["admin", "schedules"] });
    queryClient.invalidateQueries({ queryKey: ["schedules"] });
  };

  const save = useMutation({
    mutationFn: (values: ScheduleFormValues) =>
      editing === "new" ? createSchedule(values) : updateSchedule((editing as Schedule).id, values),
    onSuccess: (s) => {
      invalidate();
      setEditing(null);
      toast(`${s.classType} on ${dayName(s.dayOfWeek)} saved.`);
    },
    onError: (error) => toast(getApiErrorMessage(error), "error"),
  });

  const remove = useMutation({
    mutationFn: (id: number) => deleteSchedule(id),
    onSuccess: () => {
      invalidate();
      setConfirmDelete(null);
      toast("Class slot deleted.");
    },
    onError: (error) => {
      setConfirmDelete(null);
      toast(getApiErrorMessage(error), "error");
    },
  });

  const openForm = (target: Schedule | "new") => {
    setEditing(target);
    form.reset(target === "new" ? emptySchedule : { ...target });
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <span className="text-xs font-semibold uppercase tracking-widest text-amber-500">Admin Control Center</span>
          <h2 className="flex items-center gap-2 text-2xl font-bold">
            <CalendarDays className="h-5 w-5 text-amber-500" /> Class Schedule
          </h2>
          <p className="text-sm text-stone-500 dark:text-stone-400">
            Weekly timetable with trainer, timing and capacity - members see changes immediately.
          </p>
        </div>
        <Button onClick={() => openForm("new")}>
          <Plus className="h-4 w-4" /> New Class Slot
        </Button>
      </div>

      {isLoading ? (
        <PageSpinner />
      ) : (
        <Card className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-stone-200 text-xs uppercase text-stone-400 dark:border-stone-800">
                <th className="px-4 py-3">Class</th>
                <th className="px-4 py-3">Trainer</th>
                <th className="px-4 py-3">Day</th>
                <th className="px-4 py-3">Time</th>
                <th className="px-4 py-3">Capacity</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody>
              {schedules?.map((s) => (
                <tr key={s.id} className="border-b border-stone-100 last:border-0 dark:border-stone-800/60">
                  <td className="px-4 py-3 font-medium">{s.classType}</td>
                  <td className="px-4 py-3">{s.trainerName}</td>
                  <td className="px-4 py-3">{dayName(s.dayOfWeek)}</td>
                  <td className="px-4 py-3">
                    {formatTime(s.startTime)}–{formatTime(s.endTime)}
                  </td>
                  <td className="px-4 py-3">{s.capacity} reformers</td>
                  <td className="px-4 py-3">
                    <Badge tone={s.active ? "green" : "grey"}>{s.active ? "Active" : "Inactive"}</Badge>
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex justify-end gap-2">
                      <Button variant="outline" className="px-3 py-1.5" onClick={() => openForm(s)}>
                        <Pencil className="h-3.5 w-3.5" /> Edit
                      </Button>
                      <Button variant="danger" className="px-3 py-1.5" onClick={() => setConfirmDelete(s)}>
                        <Trash2 className="h-3.5 w-3.5" /> Delete
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}

      <Modal open={editing !== null} title={editing === "new" ? "Create Class Slot" : "Edit Class Slot"} onClose={() => setEditing(null)}>
        <form onSubmit={form.handleSubmit((values) => save.mutate(values))} className="space-y-4" noValidate>
          <div className="grid grid-cols-2 gap-4">
            <Field label="Class Type" error={form.formState.errors.classType?.message}>
              <Input {...form.register("classType")} placeholder="Reformer Basics" />
            </Field>
            <Field label="Trainer Name" error={form.formState.errors.trainerName?.message}>
              <Input {...form.register("trainerName")} placeholder="Ananya Sharma" />
            </Field>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <Field label="Day of Week" error={form.formState.errors.dayOfWeek?.message}>
              <Select {...form.register("dayOfWeek")}>
                {/* CHANGE: ISO day mapping 1=Mon..7=Sun shown in plain language for the admin */}
                <option value={1}>Monday</option>
                <option value={2}>Tuesday</option>
                <option value={3}>Wednesday</option>
                <option value={4}>Thursday</option>
                <option value={5}>Friday</option>
                <option value={6}>Saturday</option>
                <option value={7}>Sunday</option>
              </Select>
            </Field>
            <Field label="Start Time" error={form.formState.errors.startTime?.message}>
              <Input type="time" {...form.register("startTime")} />
            </Field>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <Field label="Duration (minutes)" error={form.formState.errors.durationMinutes?.message}>
              <Input type="number" min={30} step={15} {...form.register("durationMinutes")} />
            </Field>
            <Field label="Capacity (reformers)" error={form.formState.errors.capacity?.message}>
              <Input type="number" min={1} {...form.register("capacity")} />
            </Field>
          </div>
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" className="h-4 w-4 accent-amber-600" {...form.register("active")} />
            Active (bookable by members)
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setEditing(null)}>
              Cancel
            </Button>
            <Button type="submit" disabled={save.isPending}>
              {save.isPending ? "Saving..." : "Save Slot"}
            </Button>
          </div>
        </form>
      </Modal>

      <Modal open={confirmDelete !== null} title="Delete class slot?" onClose={() => setConfirmDelete(null)}>
        <p className="text-sm text-stone-500 dark:text-stone-400">
          Delete <span className="font-semibold text-stone-900 dark:text-stone-100">{confirmDelete?.classType}</span> on{" "}
          {confirmDelete && dayName(confirmDelete.dayOfWeek)}? Slots with booking history cannot be deleted - deactivate
          them instead.
        </p>
        <div className="mt-4 flex justify-end gap-2">
          <Button variant="outline" onClick={() => setConfirmDelete(null)}>
            Cancel
          </Button>
          <Button variant="danger" onClick={() => confirmDelete && remove.mutate(confirmDelete.id)} disabled={remove.isPending}>
            {remove.isPending ? "Deleting..." : "Delete Slot"}
          </Button>
        </div>
      </Modal>
    </div>
  );
}
