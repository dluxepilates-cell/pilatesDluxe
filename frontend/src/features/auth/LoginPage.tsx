import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { AlertTriangle, Eye, EyeOff, Lock, ShieldCheck, User } from "lucide-react";
import { Button, Card, Field, Input } from "@/components/ui";
import { useAuth } from "./AuthContext";
import { loginSchema, type LoginFormValues } from "./schemas";
import { getApiErrorMessage } from "@/lib/api";

// CHANGE: single email+password login for members AND admins (demo's fake OTP flow removed entirely)
export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [authError, setAuthError] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({ resolver: zodResolver(loginSchema) });

  const onSubmit = async (values: LoginFormValues) => {
    setAuthError("");
    try {
      const user = await login(values.email, values.password);
      // CHANGE: role decides the landing route - admins go straight to the console
      const from = (location.state as { from?: string } | null)?.from;
      navigate(user.role === "ADMIN" ? "/admin/plans" : from ?? "/dashboard");
    } catch (error) {
      setAuthError(getApiErrorMessage(error));
    }
  };

  return (
    <div className="mx-auto flex max-w-md flex-col justify-center py-10">
      <Card className="p-6 sm:p-8">
        <div className="mb-6 flex items-center justify-between">
          <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-500/20 bg-emerald-500/10 px-3 py-1 text-xs font-medium text-emerald-500">
            <ShieldCheck className="h-3.5 w-3.5" /> Zero-Trust Protected
          </span>
          <span className="text-xs text-stone-400">5-Reformer Boutique</span>
        </div>

        <h2 className="text-2xl font-bold tracking-tight">Member Access</h2>
        <p className="mt-1 text-sm text-stone-500 dark:text-stone-400">
          Studio members and admins sign in with email &amp; password.
        </p>

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4" noValidate>
          <Field label="Email ID" error={errors.email?.message}>
            <div className="relative">
              <User className="absolute left-3 top-3 h-4 w-4 text-stone-400" />
              <Input
                type="email"
                autoComplete="email"
                maxLength={150}
                placeholder="name@email.com"
                invalid={!!errors.email}
                className="pl-9"
                {...register("email")}
              />
            </div>
          </Field>

          <Field label="Password" error={errors.password?.message}>
            <div className="relative">
              <Lock className="absolute left-3 top-3 h-4 w-4 text-stone-400" />
              <Input
                type={showPassword ? "text" : "password"}
                autoComplete="current-password"
                maxLength={72}
                placeholder="Your password"
                invalid={!!errors.password}
                className="pl-9 pr-10"
                {...register("password")}
              />
              <button
                type="button"
                onClick={() => setShowPassword((v) => !v)}
                className="absolute right-3 top-2.5 text-stone-400"
                aria-label={showPassword ? "Hide password" : "Show password"}
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </Field>

          {authError && (
            <div className="flex items-center gap-2 rounded-lg border border-red-500/30 bg-red-500/10 p-2.5 text-xs text-red-500">
              <AlertTriangle className="h-4 w-4 shrink-0" />
              <span>{authError}</span>
            </div>
          )}

          <Button type="submit" className="w-full" disabled={isSubmitting}>
            {isSubmitting ? "Signing in..." : "Sign In"}
          </Button>
        </form>

        <p className="mt-5 text-center text-sm text-stone-500 dark:text-stone-400">
          New to the studio?{" "}
          <Link to="/register" className="font-semibold text-amber-600 hover:underline dark:text-amber-400">
            Create an account
          </Link>
        </p>
      </Card>
    </div>
  );
}
