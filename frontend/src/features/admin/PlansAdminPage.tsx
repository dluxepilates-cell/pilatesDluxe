import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { CreditCard, Pencil, Plus, Trash2 } from "lucide-react";
import { api, getApiErrorMessage } from "@/lib/api";
import { formatInr } from "@/lib/format";
import { useToast } from "@/lib/toast";
import { Badge, Button, Card, Field, Input, Modal, PageSpinner } from "@/components/ui";
import { planFormSchema, type PlanFormValues } from "./schemas";
import type { Plan } from "@/types/api";

// CHANGE: full admin CRUD for plans - every edit is persisted server-side instantly (no redeploy)
function adminPlansApi() {
  return api.get<Plan[]>("/admin/plans").then((r) => r.data);
}

function createPlan(payload: PlanFormValues) {
  return api.post<Plan>("/admin/plans", payload).then((r) => r.data);
}

function updatePlan(id: number, payload: PlanFormValues) {
  return api.put<Plan>(`/admin/plans/${id}`, payload).then((r) => r.data);
}

function deletePlan(id: number) {
  return api.delete<void>(`/admin/plans/${id}`).then((r) => r.data);
}

const emptyPlan: PlanFormValues = {
  name: "",
  description: "",
  sessionCount: 8,
  validityDays: 30,
  priceInr: 6500,
  badge: "",
  active: true,
};

export function PlansAdminPage() {
  const { toast } = useToast();
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState<Plan | "new" | null>(null);
  const [confirmDelete, setConfirmDelete] = useState<Plan | null>(null);

  const { data: plans, isLoading } = useQuery({ queryKey: ["admin", "plans"], queryFn: adminPlansApi });

  const form = useForm<PlanFormValues>({
    resolver: zodResolver(planFormSchema),
    defaultValues: emptyPlan,
  });

  const invalidate = () => {
    // CHANGE: both admin + public caches are invalidated so members see new pricing immediately
    queryClient.invalidateQueries({ queryKey: ["admin", "plans"] });
    queryClient.invalidateQueries({ queryKey: ["plans"] });
  };

  const save = useMutation({
    mutationFn: (values: PlanFormValues) =>
      editing === "new" ? createPlan(values) : updatePlan((editing as Plan).id, values),
    onSuccess: (plan) => {
      invalidate();
      setEditing(null);
      toast(`${plan.name} saved - live for all members now.`);
    },
    onError: (error) => toast(getApiErrorMessage(error), "error"),
  });

  const remove = useMutation({
    mutationFn: (id: number) => deletePlan(id),
    onSuccess: () => {
      invalidate();
      setConfirmDelete(null);
      toast("Plan deleted.");
    },
    onError: (error) => {
      // CHANGE: backend refuses deleting plans with purchase history - surfaced as a helpful error
      setConfirmDelete(null);
      toast(getApiErrorMessage(error), "error");
    },
  });

  const openForm = (target: Plan | "new") => {
    setEditing(target);
    const values = target === "new" ? emptyPlan : { ...target, description: target.description ?? "", badge: target.badge ?? "" };
    form.reset(values);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <span className="text-xs font-semibold uppercase tracking-widest text-amber-500">Admin Control Center</span>
          <h2 className="flex items-center gap-2 text-2xl font-bold">
            <CreditCard className="h-5 w-5 text-amber-500" /> Membership Plans
          </h2>
          <p className="text-sm text-stone-500 dark:text-stone-400">
            Changes go live instantly for every member - no redeploy.
          </p>
        </div>
        <Button onClick={() => openForm("new")}>
          <Plus className="h-4 w-4" /> New Plan
        </Button>
      </div>

      {isLoading ? (
        <PageSpinner />
      ) : (
        <Card className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-stone-200 text-xs uppercase text-stone-400 dark:border-stone-800">
                <th className="px-4 py-3">Plan</th>
                <th className="px-4 py-3">Sessions</th>
                <th className="px-4 py-3">Validity</th>
                <th className="px-4 py-3">Price (INR)</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody>
              {plans?.map((p) => (
                <tr key={p.id} className="border-b border-stone-100 last:border-0 dark:border-stone-800/60">
                  <td className="px-4 py-3">
                    <p className="font-medium">{p.name}</p>
                    {p.badge && <Badge>{p.badge}</Badge>}
                  </td>
                  <td className="px-4 py-3">{p.sessionCount}</td>
                  <td className="px-4 py-3">{p.validityDays} days</td>
                  <td className="px-4 py-3 font-semibold">{formatInr(p.priceInr)}</td>
                  <td className="px-4 py-3">
                    {/* CHANGE: active toggle is a real DB column, editable from this screen */}
                    <Badge tone={p.active ? "green" : "grey"}>{p.active ? "Active" : "Inactive"}</Badge>
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex justify-end gap-2">
                      <Button variant="outline" className="px-3 py-1.5" onClick={() => openForm(p)}>
                        <Pencil className="h-3.5 w-3.5" /> Edit
                      </Button>
                      <Button variant="danger" className="px-3 py-1.5" onClick={() => setConfirmDelete(p)}>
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

      <Modal open={editing !== null} title={editing === "new" ? "Create Plan" : "Edit Plan"} onClose={() => setEditing(null)}>
        <form onSubmit={form.handleSubmit((values) => save.mutate(values))} className="space-y-4" noValidate>
          <Field label="Plan Name" error={form.formState.errors.name?.message}>
            <Input {...form.register("name")} invalid={!!form.formState.errors.name} />
          </Field>
          <Field label="Description" error={form.formState.errors.description?.message}>
            <Input {...form.register("description")} placeholder="Shown on the pricing card" />
          </Field>
          <div className="grid grid-cols-2 gap-4">
            <Field label="Sessions" error={form.formState.errors.sessionCount?.message}>
              <Input type="number" min={1} {...form.register("sessionCount")} />
            </Field>
            <Field label="Validity (days)" error={form.formState.errors.validityDays?.message}>
              <Input type="number" min={1} {...form.register("validityDays")} />
            </Field>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <Field label="Price (INR)" error={form.formState.errors.priceInr?.message}>
              <Input type="number" step={100} min={100} {...form.register("priceInr")} />
            </Field>
            <Field label="Badge (optional)" error={form.formState.errors.badge?.message}>
              <Input {...form.register("badge")} placeholder="Most Popular" />
            </Field>
          </div>
          <label className="flex items-center gap-2 text-sm">
            {/* CHANGE: active toggle in the form maps directly to plans.active column */}
            <input type="checkbox" className="h-4 w-4 accent-amber-600" {...form.register("active")} />
            Active (visible to members)
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setEditing(null)}>
              Cancel
            </Button>
            <Button type="submit" disabled={save.isPending}>
              {save.isPending ? "Saving..." : "Save Plan"}
            </Button>
          </div>
        </form>
      </Modal>

      <Modal open={confirmDelete !== null} title="Delete plan?" onClose={() => setConfirmDelete(null)}>
        <p className="text-sm text-stone-500 dark:text-stone-400">
          Delete <span className="font-semibold text-stone-900 dark:text-stone-100">{confirmDelete?.name}</span>? Plans
          with purchase history cannot be deleted - you will be asked to deactivate them instead.
        </p>
        <div className="mt-4 flex justify-end gap-2">
          <Button variant="outline" onClick={() => setConfirmDelete(null)}>
            Cancel
          </Button>
          <Button variant="danger" onClick={() => confirmDelete && remove.mutate(confirmDelete.id)} disabled={remove.isPending}>
            {remove.isPending ? "Deleting..." : "Delete Plan"}
          </Button>
        </div>
      </Modal>
    </div>
  );
}
