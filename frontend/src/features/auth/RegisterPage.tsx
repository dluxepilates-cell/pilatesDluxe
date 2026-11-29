import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Link, useNavigate } from "react-router-dom";
import { AlertTriangle, Phone } from "lucide-react";
import { Button, Card, Field, Input } from "@/components/ui";
import { useAuth } from "./AuthContext";
import { registerSchema, type RegisterFormValues } from "./schemas";
import { getApiErrorMessage } from "@/lib/api";

// CHANGE: full registration flow added (demo only pretended to authenticate)
export function RegisterPage() {
  const { register: registerUser } = useAuth();
  const navigate = useNavigate();
  const [authError, setAuthError] = useState("");

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { name: "", email: "", phone: "", password: "" },
  });

  const onSubmit = async (values: RegisterFormValues) => {
    setAuthError("");
    try {
      await registerUser({
        name: values.name,
        email: values.email,
        phone: values.phone || undefined, // CHANGE: empty optional phone is normalised to undefined for the API
        password: values.password,
      });
      navigate("/dashboard");
    } catch (error) {
      setAuthError(getApiErrorMessage(error));
    }
  };

  return (
    <div className="mx-auto flex max-w-md flex-col justify-center py-10">
      <Card className="p-6 sm:p-8">
        <h2 className="text-2xl font-bold tracking-tight">Join Pilates D&apos;Luxe</h2>
        <p className="mt-1 text-sm text-stone-500 dark:text-stone-400">
          Create your member account to buy session plans and book classes.
        </p>

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4" noValidate>
          <Field label="Full Name" error={errors.name?.message}>
            <Input type="text" maxLength={100} placeholder="e.g. Ananya Sharma" invalid={!!errors.name} {...register("name")} />
          </Field>

          <Field label="Email ID" error={errors.email?.message}>
            <Input type="email" maxLength={150} placeholder="name@email.com" invalid={!!errors.email} {...register("email")} />
          </Field>

          <Field label="Mobile Number (optional)" error={errors.phone?.message}>
            <div className="relative">
              <Phone className="absolute left-3 top-3 h-4 w-4 text-stone-400" />
              <Input type="tel" maxLength={13} placeholder="+91 98112 44019" className="pl-9" invalid={!!errors.phone} {...register("phone")} />
            </div>
          </Field>

          <Field label="Password" error={errors.password?.message}>
            <Input
              type="password"
              autoComplete="new-password"
              maxLength={72}
              placeholder="8+ chars with a letter and number"
              invalid={!!errors.password}
              {...register("password")}
            />
          </Field>

          {authError && (
            <div className="flex items-center gap-2 rounded-lg border border-red-500/30 bg-red-500/10 p-2.5 text-xs text-red-500">
              <AlertTriangle className="h-4 w-4 shrink-0" />
              <span>{authError}</span>
            </div>
          )}

          <Button type="submit" className="w-full" disabled={isSubmitting}>
            {isSubmitting ? "Creating account..." : "Create Account"}
          </Button>
        </form>

        <p className="mt-5 text-center text-sm text-stone-500 dark:text-stone-400">
          Already a member?{" "}
          <Link to="/login" className="font-semibold text-amber-600 hover:underline dark:text-amber-400">
            Sign in
          </Link>
        </p>
      </Card>
    </div>
  );
}
