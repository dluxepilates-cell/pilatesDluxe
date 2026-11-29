import { useState, type ReactNode } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { CalendarDays, CreditCard, LayoutDashboard, LogOut, Moon, Settings2, ShieldCheck, Sun, Sparkles, Users } from "lucide-react";
import { useAuth } from "@/features/auth/AuthContext";
import { cn } from "@/lib/format";
import { initialTheme, saveTheme } from "@/lib/theme";
import { Badge } from "@/components/ui";

// CHANGE: navbar rebuilt with router links + role-aware menu (replaces demo's portal switcher state)
export function AppLayout({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  // CHANGE: 4 PM auto-dark default carried over from the demo, toggle now persisted
  const [isDark, setIsDark] = useState(() => initialTheme() === "dark");

  const toggleTheme = () => {
    const next = isDark ? "light" : "dark";
    setIsDark(next === "dark");
    saveTheme(next);
  };

  const handleLogout = async () => {
    await logout();
    navigate("/login");
  };

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    cn(
      "rounded-lg px-3 py-1.5 text-sm font-medium transition",
      isActive ? "bg-amber-600 text-white" : "text-stone-600 hover:bg-stone-100 dark:text-stone-300 dark:hover:bg-stone-800"
    );

  return (
    <div className="min-h-screen bg-stone-50 text-stone-900 transition-colors dark:bg-stone-950 dark:text-stone-100">
      <header className="sticky top-0 z-40 border-b border-stone-200 bg-white/85 backdrop-blur-md dark:border-stone-800 dark:bg-stone-950/85">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <Link to="/" className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-amber-500 to-amber-700 font-bold tracking-wider text-white">
              PD
            </div>
            <div>
              <h1 className="text-base font-bold uppercase tracking-widest">PILATES D&apos;LUXE</h1>
              <p className="text-xs text-stone-500 dark:text-stone-400">Noida Extension • Sec 16B</p>
            </div>
          </Link>

          <nav className="flex items-center gap-1">
            {user?.role === "ADMIN" ? (
              <>
                <NavLink to="/admin/plans" className={linkClass} end>
                  <Settings2 className="mr-1 inline h-4 w-4" /> Plans
                </NavLink>
                <NavLink to="/admin/schedules" className={linkClass} end>
                  <CalendarDays className="mr-1 inline h-4 w-4" /> Schedules
                </NavLink>
                {/* CHANGE: staff member roster - customer info + bookings (admin-only) */}
                <NavLink to="/admin/members" className={linkClass} end>
                  <Users className="mr-1 inline h-4 w-4" /> Members
                </NavLink>
              </>
            ) : user ? (
              <>
                <NavLink to="/book" className={linkClass} end>
                  <CalendarDays className="mr-1 inline h-4 w-4" /> Book
                </NavLink>
                <NavLink to="/plans" className={linkClass} end>
                  <CreditCard className="mr-1 inline h-4 w-4" /> Plans
                </NavLink>
                <NavLink to="/dashboard" className={linkClass} end>
                  <LayoutDashboard className="mr-1 inline h-4 w-4" /> Dashboard
                </NavLink>
              </>
            ) : (
              <>
                <NavLink to="/plans" className={linkClass} end>
                  <CreditCard className="mr-1 inline h-4 w-4" /> Plans
                </NavLink>
                <NavLink to="/login" className={linkClass} end>
                  Login
                </NavLink>
              </>
            )}

            <button
              onClick={toggleTheme}
              title="Auto-switches to dark after 4:00 PM IST"
              className="rounded-lg border border-stone-200 bg-stone-100 p-2 text-stone-700 transition hover:bg-stone-200 dark:border-stone-800 dark:bg-stone-900 dark:text-amber-400 dark:hover:bg-stone-800"
            >
              {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </button>

            {user && (
              <div className="flex items-center gap-2">
                <Badge tone="grey">{user.role}</Badge>
                <button
                  onClick={handleLogout}
                  className="flex items-center gap-1.5 rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-xs font-medium text-red-500 hover:bg-red-500/20 dark:text-red-400"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  <span className="hidden sm:inline">Logout</span>
                </button>
              </div>
            )}
          </nav>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-8">{children}</main>

      <footer className="border-t border-stone-200 py-6 text-center text-xs text-stone-400 dark:border-stone-800">
        <span className="inline-flex items-center gap-1.5">
          <Sparkles className="h-3 w-3 text-amber-500" />
          Boutique Reformer Studio • Powered by <ShieldCheck className="h-3 w-3" /> Spring Boot + React
        </span>
      </footer>
    </div>
  );
}
