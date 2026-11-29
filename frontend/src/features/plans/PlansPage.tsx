import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useNavigate } from "react-router-dom";
import { CheckCircle2, Sparkles } from "lucide-react";
import { api, getApiErrorMessage } from "@/lib/api";
import { useToast } from "@/lib/toast";
import { formatInr } from "@/lib/format";
import { Badge, Card, EmptyState, PageSpinner } from "@/components/ui";
import { useAuth } from "@/features/auth/AuthContext";
import type { Credit, Plan } from "@/types/api";

// CHANGE: plans fetched from the Spring Boot API via React Query (demo used a hardcoded INITIAL_PLANS array)
export function plansApi() {
  return api.get<Plan[]>("/plans").then((r) => r.data);
}

export function purchasePlan(planId: number) {
  return api.post<Credit>("/credits/purchase", { planId }).then((r) => r.data);
}

export function PlansPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const { toast } = useToast();
  const queryClient = useQueryClient();

  const { data: plans, isLoading } = useQuery({ queryKey: ["plans"], queryFn: plansApi });

  // CHANGE: mutation pattern gives loading state + error toasts automatically
  const purchase = useMutation({
    mutationFn: purchasePlan,
    onSuccess: (credit) => {
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      queryClient.invalidateQueries({ queryKey: ["credits"] });
      toast(`${credit.planName} activated! ${credit.totalSessions} sessions added to your account.`);
      navigate("/dashboard");
    },
    onError: (error) => toast(getApiErrorMessage(error), "error"),
  });

  const handlePurchase = (plan: Plan) => {
    if (!user) {
      // CHANGE: unauthenticated visitors are routed to login with a return path
      navigate("/login", { state: { from: "/plans" } });
      return;
    }
    purchase.mutate(plan.id); // CHANGE: only plan.id is sent - the server sets the price (never trusts client)
  };

  if (isLoading) return <PageSpinner />;

  return (
    <div className="space-y-8">
      <section>
        <span className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-widest text-amber-500">
          <Sparkles className="h-3.5 w-3.5" /> Boutique Reformer Sanctuary
        </span>
        <h2 className="mt-1 text-2xl font-bold sm:text-3xl">Studio Memberships</h2>
        <p className="mt-1 text-sm text-stone-500 dark:text-stone-400">
          Transparent packages • Instant digital pass activation • Live pricing from the studio console
        </p>
      </section>

      {!plans?.length ? (
        <EmptyState title="No plans are available right now" hint="The studio is updating its memberships - check back soon." />
      ) : (
        <div className="grid grid-cols-1 gap-6 md:grid-cols-3">
          {plans.map((plan) => (
            <Card key={plan.id} className="flex flex-col justify-between p-6">
              <div>
                {plan.badge && <Badge>{plan.badge}</Badge>}
                <h4 className="mt-3 text-xl font-bold">{plan.name}</h4>
                {plan.description && (
                  <p className="mt-1 text-xs text-stone-500 dark:text-stone-400">{plan.description}</p>
                )}
                <div className="mt-3 flex items-baseline gap-1">
                  {/* CHANGE: INR formatting via shared en-IN formatter */}
                  <span className="text-3xl font-extrabold">{formatInr(plan.priceInr)}</span>
                  <span className="text-xs text-stone-400">/ {plan.validityDays} days</span>
                </div>
                <ul className="mt-5 space-y-2 text-xs text-stone-500 dark:text-stone-400">
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="h-4 w-4 text-amber-500" /> {plan.sessionCount} Reformer Group Sessions
                  </li>
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="h-4 w-4 text-amber-500" /> Valid for {plan.validityDays} days from purchase
                  </li>
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="h-4 w-4 text-amber-500" /> Priority booking on the D&apos;Luxe app
                  </li>
                </ul>
              </div>

              <button
                onClick={() => handlePurchase(plan)}
                disabled={purchase.isPending}
                className="mt-6 w-full rounded-xl bg-amber-600 py-2.5 text-sm font-medium text-white transition hover:bg-amber-500 disabled:opacity-50"
              >
                {user ? (purchase.isPending ? "Activating..." : "Activate Membership") : "Login to Activate"}
              </button>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
