import { forwardRef, type ReactNode } from "react";
import { cn } from "@/lib/format";

// CHANGE: small reusable UI kit - the demo had one giant JSX file with no componentisation
interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: "primary" | "outline" | "danger" | "ghost";
}

export function Button({ variant = "primary", className, ...props }: ButtonProps) {
  return (
    <button
      {...props}
      className={cn(
        "inline-flex items-center justify-center gap-1.5 rounded-xl px-4 py-2.5 text-sm font-medium transition disabled:cursor-not-allowed disabled:opacity-50",
        variant === "primary" && "bg-amber-600 text-white hover:bg-amber-500",
        variant === "outline" &&
          "border border-stone-300 text-stone-700 hover:bg-stone-100 dark:border-stone-700 dark:text-stone-200 dark:hover:bg-stone-800",
        variant === "danger" && "border border-red-500/30 bg-red-500/10 text-red-500 hover:bg-red-500/20",
        variant === "ghost" &&
          "text-stone-600 hover:bg-stone-100 dark:text-stone-300 dark:hover:bg-stone-800",
        className
      )}
    />
  );
}

interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  invalid?: boolean;
}

// CHANGE: forwardRef required so React Hook Form's register() can attach refs (fields were otherwise unregistered)
export const Input = forwardRef<HTMLInputElement, InputProps>(function Input({ invalid, className, ...props }, ref) {
  return (
    <input
      ref={ref}
      {...props}
      className={cn(
        "w-full rounded-xl border bg-white px-3.5 py-2.5 text-sm text-stone-900 outline-none transition placeholder:text-stone-400 focus:border-amber-500 dark:bg-stone-950 dark:text-stone-100",
        invalid ? "border-red-500" : "border-stone-300 dark:border-stone-700",
        className
      )}
    />
  );
});

// CHANGE: forwardRef so RHF register() works with selects (admin forms)
export const Select = forwardRef<HTMLSelectElement, React.SelectHTMLAttributes<HTMLSelectElement>>(
  function Select({ className, ...props }, ref) {
    return (
      <select
        ref={ref}
        {...props}
        className={cn(
          "w-full rounded-xl border border-stone-300 bg-white px-3.5 py-2.5 text-sm text-stone-900 outline-none focus:border-amber-500 dark:border-stone-700 dark:bg-stone-950 dark:text-stone-100",
          className
        )}
      />
    );
  }
);

export function Field({ label, error, children }: { label: string; error?: string; children: ReactNode }) {
  return (
    <div>
      <label className="mb-1.5 block text-xs font-medium uppercase tracking-wider text-stone-500 dark:text-stone-400">
        {label}
      </label>
      {children}
      {error && <p className="mt-1 text-xs text-red-500">{error}</p>}
    </div>
  );
}

export function Card({ className, children }: { className?: string; children: ReactNode }) {
  return (
    <div
      className={cn(
        "rounded-2xl border border-stone-200 bg-white shadow-sm dark:border-stone-800 dark:bg-stone-900/90",
        className
      )}
    >
      {children}
    </div>
  );
}

export function Badge({
  tone = "amber",
  children,
}: {
  tone?: "amber" | "green" | "red" | "grey";
  children: ReactNode;
}) {
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-medium",
        tone === "amber" && "bg-amber-500/15 text-amber-600 dark:text-amber-400",
        tone === "green" && "bg-emerald-500/15 text-emerald-600 dark:text-emerald-400",
        tone === "red" && "bg-red-500/15 text-red-500 dark:text-red-400",
        tone === "grey" && "bg-stone-500/15 text-stone-500 dark:text-stone-400"
      )}
    >
      {children}
    </span>
  );
}

export function Spinner({ className }: { className?: string }) {
  return (
    <div
      className={cn(
        "h-6 w-6 animate-spin rounded-full border-2 border-amber-500 border-t-transparent",
        className
      )}
    />
  );
}

export function PageSpinner() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <Spinner />
    </div>
  );
}

export function EmptyState({ icon, title, hint }: { icon?: ReactNode; title: string; hint?: string }) {
  return (
    <div className="flex flex-col items-center justify-center gap-2 py-12 text-center">
      {icon && <div className="text-stone-400">{icon}</div>}
      <p className="font-medium text-stone-600 dark:text-stone-300">{title}</p>
      {hint && <p className="text-xs text-stone-400">{hint}</p>}
    </div>
  );
}

export function Modal({
  open,
  title,
  onClose,
  children,
}: {
  open: boolean;
  title: string;
  onClose: () => void;
  children: ReactNode;
}) {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4" onClick={onClose}>
      <div
        className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl border border-stone-200 bg-white p-6 shadow-2xl dark:border-stone-800 dark:bg-stone-900"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold">{title}</h3>
          <button onClick={onClose} className="text-stone-400 hover:text-stone-600 dark:hover:text-stone-200">
            ✕
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}
